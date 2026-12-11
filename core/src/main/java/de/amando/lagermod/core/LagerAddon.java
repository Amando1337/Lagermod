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
import net.labymod.api.client.gui.screen.ScreenWrapper;
import net.labymod.api.client.gui.screen.activity.types.TabbedActivity;
import net.labymod.api.client.gui.screen.widget.widgets.navigation.tab.Tab;
import net.labymod.api.client.gui.screen.key.HotkeyService;
import net.labymod.api.util.KeyValue;
import net.labymod.api.models.addon.annotation.AddonMain;

@AddonMain
public class LagerAddon extends LabyAddon<LagerConfig> {

  /** Eigener Ordner neben den LabyMod-Einstellungen des Addons. */
  private static final Path DATA_DIRECTORY = Paths.get("labymod-neo", "configs", "kistenlagermod");
  /** Speicherort von Version 1.0.0, wird beim ersten Start übernommen. */
  private static final Path LEGACY_FILE = Paths.get("config", "labymod", "kistenlager.json");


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

  /**
   * Öffnet den HUD-Editor ("Widgets") von LabyMod. Er ist ein Reiter im LabyMod-Menü: erst das
   * Menü öffnen, dann auf den Widgets-Reiter wechseln.
   */
  public void openHudEditor() {
    this.labyAPI().minecraft().executeOnRenderThread(() -> {
      NavigationRegistry navigation = this.labyAPI().navigationService();
      List<String> menuIds = new ArrayList<>();
      ScreenBaseNavigationElement<?> widgets = null;
      ScreenBaseNavigationElement<?> labyMenu = null;
      for (KeyValue<NavigationElement<?>> entry : navigation.getElements()) {
        String id = entry.getKey().toLowerCase(Locale.ROOT);
        menuIds.add(id);
        if (!(entry.getValue() instanceof ScreenBaseNavigationElement<?> element)) {
          continue;
        }
        if (widgets == null && (id.contains("widget") || id.contains("hud"))) {
          widgets = element;
        }
        if (labyMenu == null && id.contains("labymod")) {
          labyMenu = element;
        }
      }
      ScreenBaseNavigationElement<?> target = widgets != null ? widgets : labyMenu;
      if (target == null) {
        this.logger().warn("HUD-Editor nicht gefunden, Menüpunkte: " + menuIds);
        this.displayMessage(Component.translatable("lagermod.hud_editor.not_found"));
        return;
      }
      ScreenInstance screen = navigation.createNavigation(target);
      this.labyAPI().minecraft().minecraftWindow().displayScreen(screen);
      if (widgets == null && !this.switchToWidgetTab(screen)) {
        this.displayMessage(Component.translatable("lagermod.hud_editor.not_found"));
      }
    });
  }

  /** Sucht im geöffneten LabyMod-Menü den Reiter für Widgets und wechselt dorthin. */
  private boolean switchToWidgetTab(ScreenInstance screen) {
    TabbedActivity tabbed = null;
    if (screen instanceof TabbedActivity activity) {
      tabbed = activity;
    } else if (screen instanceof ScreenWrapper wrapper && wrapper.isActivity()
        && wrapper.asActivity() instanceof TabbedActivity activity) {
      tabbed = activity;
    }
    if (tabbed == null) {
      this.logger().warn("HUD-Editor: LabyMod-Menü hat keine Reiter ("
          + (screen == null ? "null" : screen.getClass().getName()) + ")");
      return false;
    }
    List<String> tabIds = new ArrayList<>();
    for (KeyValue<Tab> entry : tabbed.getElements()) {
      String id = entry.getKey();
      tabIds.add(id);
      String lower = id.toLowerCase(Locale.ROOT);
      if (lower.contains("widget") || lower.contains("hud")) {
        tabbed.switchTab(id);
        return true;
      }
    }
    this.logger().warn("HUD-Editor: kein Widgets-Reiter gefunden, Reiter: " + tabIds);
    return false;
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
