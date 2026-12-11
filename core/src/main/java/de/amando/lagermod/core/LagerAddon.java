package de.amando.lagermod.core;

import de.amando.lagermod.core.command.LagerCommand;
import de.amando.lagermod.core.data.LagerRepository;
import de.amando.lagermod.core.data.LagerService;
import de.amando.lagermod.core.hud.HudEditorActivity;
import de.amando.lagermod.core.hud.LagerHud;
import de.amando.lagermod.core.item.ItemNames;
import de.amando.lagermod.core.listener.LagerChatListener;
import de.amando.lagermod.core.listener.LagerEscapeListener;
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
    LagerRepository repository = new LagerRepository(this.logger(), DATA_DIRECTORY, LEGACY_FILE);
    this.lagerService = new LagerService(repository, ItemNames::resolveExactId);
    // Synchron laden: Fenster und HUD sehen nie ein halb geladenes Lager
    this.lagerService.load();

    // LabyMod ruft beim Beenden keine Addon-Methode auf, daher ein Shutdown-Hook
    Runtime.getRuntime().addShutdownHook(
        new Thread(this.lagerService::flush, "LagerMod-Shutdown"));

    this.registerSettingCategory();
    this.registerCommand(new LagerCommand(this));
    this.registerListener(new LagerChatListener(this));
    this.registerListener(new LagerEscapeListener(this));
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
