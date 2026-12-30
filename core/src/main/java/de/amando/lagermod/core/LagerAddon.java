package de.amando.lagermod.core;

import de.amando.lagermod.core.command.LagerCommand;
import de.amando.lagermod.core.data.LagerRepository;
import de.amando.lagermod.core.data.LagerService;
import de.amando.lagermod.core.hud.HudEditorActivity;
import de.amando.lagermod.core.hud.LagerHud;
import de.amando.lagermod.core.item.ItemNames;
import de.amando.lagermod.core.listener.LagerChatListener;
import de.amando.lagermod.core.listener.LagerEscapeListener;
import de.amando.lagermod.core.listener.LagerReminderListener;
import de.amando.lagermod.core.listener.LagerTooltipListener;
import de.amando.lagermod.core.data.HudPanel;
import de.amando.lagermod.core.marker.MarkerController;
import de.amando.lagermod.core.scan.ScanController;
import de.amando.lagermod.core.ui.LagerScreen;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.labymod.api.Laby;
import net.labymod.api.addon.LabyAddon;
import net.labymod.api.client.gui.screen.LabyScreen;
import net.labymod.api.client.gui.screen.key.HotkeyService;
import net.labymod.api.models.addon.annotation.AddonMain;

@AddonMain
public class LagerAddon extends LabyAddon<LagerConfig> {

  /** Eigener Ordner neben den LabyMod-Einstellungen des Addons. */
  private static final Path DATA_DIRECTORY = Paths.get("labymod-neo", "configs", "kistenlagermod");
  /** Speicherort von Version 1.0.0, wird beim ersten Start übernommen. */
  private static final Path LEGACY_FILE = Paths.get("config", "labymod", "kistenlager.json");


  private LagerService lagerService;
  private MarkerController markerController;
  private LagerHud hud;
  private boolean hudEditorOpen;
  private long suppressEscapeUntilMs;

  @Override
  protected void enable() {
    de.amando.lagermod.core.server.CityBuild.init(this.configuration());
    if (this.configuration().updateHint().get()) {
      de.amando.lagermod.core.update.UpdateCheck.start(this.addonInfo().getVersion());
    }
    // Jeder Server hat sein eigenes Lager (2.18.0). Ohne Welt (Hauptmenü) gilt der letzte Server.
    de.amando.lagermod.core.data.LagerStore.setServerSupplier(() -> {
      if (net.labymod.api.Laby.labyAPI().minecraft().clientWorld() == null) {
        return null;
      }
      String server = de.amando.lagermod.core.scan.ScanController.currentServer();
      return "unknown".equals(server) ? null
          : de.amando.lagermod.core.data.LagerStore.normalizeServer(server);
    });
    LagerRepository repository = new LagerRepository(this.logger(), DATA_DIRECTORY, LEGACY_FILE);
    this.lagerService = new LagerService(repository, ItemNames::resolveExactId);
    // Synchron laden: Fenster und HUD sehen nie ein halb geladenes Lager
    this.lagerService.load();
    // Ab 2.4: HUD-Tafeln. Die erste Tafel übernimmt die bisherigen HUD-Einstellungen.
    this.lagerService.ensureMainPanel(this::panelFromOldSettings);

    // LabyMod ruft beim Beenden keine Addon-Methode auf, daher ein Shutdown-Hook
    Runtime.getRuntime().addShutdownHook(
        new Thread(this.lagerService::flush, "LagerMod-Shutdown"));

    this.registerSettingCategory();
    this.registerCommand(new LagerCommand(this));
    this.registerListener(new LagerChatListener(this));
    this.registerListener(new LagerEscapeListener(this));
    this.registerListener(new LagerTooltipListener(this));
    this.registerListener(new LagerReminderListener(this));
    this.markerController = new MarkerController(this);
    this.registerListener(this.markerController);
    this.registerListener(new ScanController(this));
    this.hud = new LagerHud(this);
    this.registerListener(this.hud);

    Laby.references().hotkeyService().register(
        "lagermod-open",
        () -> this.configuration().enabled().get(),
        () -> this.configuration().openKey().get(),
        () -> HotkeyService.Type.TOGGLE,
        ignored -> {
          if (this.labyAPI().minecraft().isIngame()) {
            this.toggleLagerScreen();
          }
        }
    );

    Laby.references().hotkeyService().register(
        "lagermod-hud-editor",
        // Immer aktiv, damit man das Addon im Editor auch wieder einschalten kann
        () -> true,
        () -> this.configuration().hudEditorKey().get(),
        () -> HotkeyService.Type.TOGGLE,
        ignored -> {
          if (this.labyAPI().minecraft().isIngame()) {
            this.openHudEditor();
          }
        }
    );

    this.logger().info("LagerMod geladen");
  }

  private HudPanel panelFromOldSettings() {
    LagerConfig config = this.configuration();
    HudPanel panel = new HudPanel(HudPanel.MAIN_ID, "Kistenlager");
    panel.setVisible(config.hudVisible().get());
    panel.setX(config.hudX().get());
    panel.setY(config.hudY().get());
    panel.setScale(config.hudScale().get());
    panel.setOpacity(config.hudOpacity().get());
    panel.setRounded(config.hudRounded().get());
    panel.setRadius(config.hudRadius().get());
    panel.setShowTitle(config.hudShowTitle().get());
    panel.setIcons(config.hudIcons().get());
    panel.setOnlyPinned(config.hudOnlyPinned().get());
    panel.setShowStacks(config.hudShowStacks().get());
    panel.setMaxLines(config.hudMaxLines().get());
    panel.setShowLow(config.hudShowLow().get());
    panel.setLowColors(config.hudLowColors().get());
    panel.setShowStorageName(config.hudShowStorageName().get());
    return panel;
  }

  /** Öffnet den eigenen HUD-Editor (oder schließt ihn, wenn er schon offen ist). */
  public void openHudEditor() {
    this.labyAPI().minecraft().executeOnRenderThread(() -> {
      if (this.hudEditorOpen) {
        this.labyAPI().minecraft().minecraftWindow().displayScreenRaw(null);
        return;
      }
      this.labyAPI().minecraft().minecraftWindow().displayScreen(new HudEditorActivity(this));
    });
  }

  public LagerHud hud() {
    return this.hud;
  }

  public boolean isHudEditorOpen() {
    return this.hudEditorOpen;
  }

  public void setHudEditorOpen(boolean open) {
    this.hudEditorOpen = open;
  }

  public LagerService lager() {
    return this.lagerService;
  }

  public MarkerController marker() {
    return this.markerController;
  }

  public void openLagerScreen() {
    this.labyAPI().minecraft().executeOnRenderThread(() -> {
      if (this.isLagerScreenOpen()) {
        return;
      }
      this.labyAPI().minecraft().minecraftWindow().displayScreen(new LagerScreen(this));
    });
  }

  public void toggleLagerScreen() {
    this.labyAPI().minecraft().executeOnRenderThread(() -> {
      if (this.isLagerScreenOpen()) {
        this.suppressEscapeBriefly();
        this.labyAPI().minecraft().minecraftWindow().displayScreenRaw(null);
        return;
      }
      this.labyAPI().minecraft().minecraftWindow().displayScreen(new LagerScreen(this));
    });
  }

  public boolean isLagerScreenOpen() {
    LabyScreen current = this.labyAPI().minecraft().minecraftWindow().currentLabyScreen();
    return current instanceof LagerScreen;
  }

  public void suppressEscapeBriefly() {
    this.suppressEscapeUntilMs = System.currentTimeMillis() + 300L;
  }

  public boolean shouldSuppressEscape() {
    return System.currentTimeMillis() < this.suppressEscapeUntilMs;
  }

  @Override
  protected Class<LagerConfig> configurationClass() {
    return LagerConfig.class;
  }
}
