package de.amando.lagermod.core;

import de.amando.lagermod.core.command.LagerCommand;
import de.amando.lagermod.core.data.LagerRepository;
import de.amando.lagermod.core.data.LagerService;
import de.amando.lagermod.core.hud.LagerHudWidget;
import de.amando.lagermod.core.item.ItemNames;
import de.amando.lagermod.core.listener.LagerChatListener;
import de.amando.lagermod.core.listener.LagerEscapeListener;
import de.amando.lagermod.core.marker.MarkerController;
import de.amando.lagermod.core.scan.ScanController;
import de.amando.lagermod.core.ui.LagerScreen;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.labymod.api.Laby;
import net.labymod.api.addon.LabyAddon;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.gui.navigation.NavigationElement;
import net.labymod.api.client.gui.navigation.NavigationRegistry;
import net.labymod.api.client.gui.navigation.elements.ScreenBaseNavigationElement;
import net.labymod.api.client.gui.screen.LabyScreen;
import net.labymod.api.client.gui.screen.ScreenInstance;
import net.labymod.api.client.gui.screen.key.HotkeyService;
import net.labymod.api.util.KeyValue;
import net.labymod.api.models.addon.annotation.AddonMain;

@AddonMain
public class LagerAddon extends LabyAddon<LagerConfig> {

  /** Eigener Ordner neben den LabyMod-Einstellungen des Addons. */
  private static final Path DATA_DIRECTORY = Paths.get("labymod-neo", "configs", "kistenlagermod");
  /** Speicherort von Version 1.0.0, wird beim ersten Start übernommen. */
  private static final Path LEGACY_FILE = Paths.get("config", "labymod", "kistenlager.json");

  /** Mögliche IDs des HUD-Editors im LabyMod-Menü. */
  private static final String[] HUD_EDITOR_IDS = {"widgets", "hudwidgets", "hud_widgets", "hud"};

  private LagerService lagerService;
  private MarkerController markerController;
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
    this.labyAPI().hudWidgetRegistry().register(new LagerHudWidget(this));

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
        () -> this.configuration().enabled().get(),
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

  /** Öffnet den HUD-Editor ("Widgets") aus dem LabyMod-Menü. */
  public void openHudEditor() {
    this.labyAPI().minecraft().executeOnRenderThread(() -> {
      NavigationRegistry navigation = this.labyAPI().navigationService();
      ScreenBaseNavigationElement<?> target = null;
      for (String id : HUD_EDITOR_IDS) {
        if (navigation.getById(id) instanceof ScreenBaseNavigationElement<?> element) {
          target = element;
          break;
        }
      }
      if (target == null) {
        for (KeyValue<NavigationElement<?>> entry : navigation.getElements()) {
          String id = entry.getKey().toLowerCase(Locale.ROOT);
          if ((id.contains("widget") || id.contains("hud"))
              && entry.getValue() instanceof ScreenBaseNavigationElement<?> element) {
            target = element;
            break;
          }
        }
      }
      if (target == null) {
        List<String> ids = new ArrayList<>();
        navigation.getElements().forEach(entry -> ids.add(entry.getKey()));
        this.logger().warn("HUD-Editor nicht gefunden, Menüpunkte: " + ids);
        this.displayMessage(Component.translatable("lagermod.hud_editor.not_found"));
        return;
      }
      ScreenInstance screen = navigation.createNavigation(target);
      this.labyAPI().minecraft().minecraftWindow().displayScreen(screen);
    });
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
