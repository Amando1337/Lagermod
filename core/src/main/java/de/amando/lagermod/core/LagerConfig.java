package de.amando.lagermod.core;

import net.labymod.api.addon.AddonConfig;
import net.labymod.api.client.gui.screen.key.Key;
import net.labymod.api.client.gui.screen.widget.widgets.input.KeybindWidget.KeyBindSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.SwitchWidget.SwitchSetting;
import net.labymod.api.configuration.loader.annotation.ConfigName;
import net.labymod.api.configuration.loader.property.ConfigProperty;

@ConfigName("settings")
public class LagerConfig extends AddonConfig {

  @SwitchSetting
  private final ConfigProperty<Boolean> enabled = new ConfigProperty<>(true);

  @KeyBindSetting
  private final ConfigProperty<Key> openKey = new ConfigProperty<>(Key.F8);

  /** Öffnet den eigenen HUD-Editor des Kistenlagers. */
  @KeyBindSetting
  private final ConfigProperty<Key> hudEditorKey = new ConfigProperty<>(Key.F9);

  /** Leiste "Ins Lager übernehmen" über offenen Kisten. */
  @SwitchSetting
  private final ConfigProperty<Boolean> scanBar = new ConfigProperty<>(true);

  /** Wegweiser zur gesuchten Kiste (Aktionsleiste + farbiger Rahmen beim Anschauen). */
  @SwitchSetting
  private final ConfigProperty<Boolean> marker = new ConfigProperty<>(true);

  // ----- Kistenlager-HUD (wird im eigenen HUD-Editor eingestellt, nicht in der Liste) -----

  private final ConfigProperty<Boolean> hudVisible = new ConfigProperty<>(true);
  /** Position als Anteil des freien Platzes: 0 = links/oben, 1 = rechts/unten. */
  private final ConfigProperty<Float> hudX = new ConfigProperty<>(0.99F);
  private final ConfigProperty<Float> hudY = new ConfigProperty<>(0.3F);
  private final ConfigProperty<Integer> hudScale = new ConfigProperty<>(100);
  private final ConfigProperty<Integer> hudOpacity = new ConfigProperty<>(70);
  private final ConfigProperty<Boolean> hudRounded = new ConfigProperty<>(true);
  private final ConfigProperty<Integer> hudRadius = new ConfigProperty<>(4);
  private final ConfigProperty<Boolean> hudShowTitle = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> hudIcons = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> hudOnlyPinned = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> hudShowStacks = new ConfigProperty<>(false);
  private final ConfigProperty<Integer> hudMaxLines = new ConfigProperty<>(10);
  private final ConfigProperty<Boolean> markerActionBar = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> markerFrame = new ConfigProperty<>(true);
  /** Wegweiser: Kiste leuchtet auf dem Bildschirm (auch hinter Wänden), Pfeil oben, Farbe. */
  private final ConfigProperty<Boolean> markerGlow = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> markerTopBox = new ConfigProperty<>(true);
  private final ConfigProperty<Integer> markerColor = new ConfigProperty<>(0xA855F7);
  private final ConfigProperty<Boolean> hudShowLow = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> hudLowColors = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> hudShowStorageName = new ConfigProperty<>(false);
  /** Lager-Info ("Im Lager: …") im Item-Tooltip. */
  private final ConfigProperty<Boolean> tooltipInfo = new ConfigProperty<>(true);
  /** Kategorien für Kisten (Feld, Filter) anzeigen. */
  private final ConfigProperty<Boolean> categories = new ConfigProperty<>(true);
  /** Kategorien in ihrer Farbe zeigen. */
  private final ConfigProperty<Boolean> categoryColors = new ConfigProperty<>(true);
  /** Reiter "Karte" mit allen Kisten als Kästchen. */
  private final ConfigProperty<Boolean> chestMap = new ConfigProperty<>(true);
  /** Reiter "Projekte": was man für einen Bau braucht. */
  private final ConfigProperty<Boolean> projects = new ConfigProperty<>(true);
  /** Kategorien im Reiter "Lager" mit eigener Seite zum Einlagern. */
  private final ConfigProperty<Boolean> categoryPages = new ConfigProperty<>(true);
  /** Reiter "Kisten" oben zeigen (aus: Kisten über Karte und Kategorien). */
  private final ConfigProperty<Boolean> chestsTab = new ConfigProperty<>(false);
  /** Reiter "Werkzeuge". */
  private final ConfigProperty<Boolean> tools = new ConfigProperty<>(true);
  /** Reiter "Bestand": jedes Item mit allen Kisten. */
  private final ConfigProperty<Boolean> stockTab = new ConfigProperty<>(true);
  /** Reiter "Schilder" und was auf dem Schild steht. */
  private final ConfigProperty<Boolean> signsTab = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> signBlock = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> signCategory = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> signItems = new ConfigProperty<>(true);
  /** Reiter "Schematics" und ob die Bilder geladen werden. */
  private final ConfigProperty<Boolean> schematicsTab = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> schematicImages = new ConfigProperty<>(true);
  /** Fehlt das Bild, macht LagerMod selbst ein 3D-Bild und legt es neben die Datei. */
  private final ConfigProperty<Boolean> schematicAutoImage = new ConfigProperty<>(true);
  /** Kleiner Hinweis hinter dem Namen, woher das Bild kommt. */
  private final ConfigProperty<Boolean> schematicImageTag = new ConfigProperty<>(true);
  /** Kurze Hilfe beim ersten Öffnen und der "?"-Knopf oben. */
  private final ConfigProperty<Boolean> firstStartHelp = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> helpButton = new ConfigProperty<>(true);
  /** Merkt sich, dass die Hilfe schon einmal gezeigt wurde (kein Schalter). */
  private final ConfigProperty<Boolean> helpSeen = new ConfigProperty<>(false);
  /** Orangenes Schild im Lager, wenn eine neuere Version da ist. */
  private final ConfigProperty<Boolean> updateHint = new ConfigProperty<>(true);
  /** Leuchtender Rand um den Update-Knopf. */
  private final ConfigProperty<Boolean> updateGlow = new ConfigProperty<>(true);
  /** Farbe vom Update-Knopf und seinem Leuchten (eine der Farben aus HudPanel.TITLE_COLORS). */
  private final ConfigProperty<Integer> updateColor = new ConfigProperty<>(0xF97316);
  /** Uhrzeit und Datum im HUD: was angezeigt wird. */
  private final ConfigProperty<Boolean> clockTime = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> clockDate = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> clockWeekday = new ConfigProperty<>(true);
  private final ConfigProperty<Boolean> clockYear = new ConfigProperty<>(false);
  private final ConfigProperty<Boolean> clockSeconds = new ConfigProperty<>(false);
  /** "Passt in: …" beim gewählten Item. */
  private final ConfigProperty<Boolean> placeHint = new ConfigProperty<>(true);
  /** Endertruhe beim Scannen in ein eigenes Lager. */
  private final ConfigProperty<Boolean> enderStorage = new ConfigProperty<>(true);
  /** Beim Scannen den Inhalt von Shulkerboxen mitzählen. */
  private final ConfigProperty<Boolean> countShulkers = new ConfigProperty<>(true);
  /** Hinweis im Chat, wenn Kisten lange nicht gescannt wurden. */
  /** CB (CityBuild) bei Kisten und Items zeigen, beim Scannen merken, Farben. */
  private final ConfigProperty<Boolean> cbTag = new ConfigProperty<>(true);
  private final ConfigProperty<Integer> cbOwnColor = new ConfigProperty<>(0xA855F7);
  private final ConfigProperty<Integer> cbOtherColor = new ConfigProperty<>(0x22C55E);
  private final ConfigProperty<Boolean> staleReminder = new ConfigProperty<>(true);
  private final ConfigProperty<Integer> staleDays = new ConfigProperty<>(7);
  /** Links-Position der Editor-Tafel, -1 = automatisch (weicht dem HUD aus). */
  private final ConfigProperty<Float> hudEditorPanelX = new ConfigProperty<>(-1.0F);

  @Override
  public ConfigProperty<Boolean> enabled() {
    return this.enabled;
  }

  public ConfigProperty<Key> openKey() {
    return this.openKey;
  }

  public ConfigProperty<Key> hudEditorKey() {
    return this.hudEditorKey;
  }

  public ConfigProperty<Boolean> scanBar() {
    return this.scanBar;
  }

  public ConfigProperty<Boolean> marker() {
    return this.marker;
  }

  public ConfigProperty<Boolean> hudVisible() {
    return this.hudVisible;
  }

  public ConfigProperty<Float> hudX() {
    return this.hudX;
  }

  public ConfigProperty<Float> hudY() {
    return this.hudY;
  }

  public ConfigProperty<Integer> hudScale() {
    return this.hudScale;
  }

  public ConfigProperty<Integer> hudOpacity() {
    return this.hudOpacity;
  }

  public ConfigProperty<Boolean> hudRounded() {
    return this.hudRounded;
  }

  public ConfigProperty<Integer> hudRadius() {
    return this.hudRadius;
  }

  public ConfigProperty<Boolean> hudShowTitle() {
    return this.hudShowTitle;
  }

  public ConfigProperty<Boolean> hudIcons() {
    return this.hudIcons;
  }

  public ConfigProperty<Boolean> hudOnlyPinned() {
    return this.hudOnlyPinned;
  }

  public ConfigProperty<Boolean> hudShowStacks() {
    return this.hudShowStacks;
  }

  public ConfigProperty<Boolean> markerActionBar() {
    return this.markerActionBar;
  }

  public ConfigProperty<Boolean> markerFrame() {
    return this.markerFrame;
  }

  public ConfigProperty<Boolean> markerGlow() {
    return this.markerGlow;
  }

  public ConfigProperty<Boolean> markerTopBox() {
    return this.markerTopBox;
  }

  public ConfigProperty<Integer> markerColor() {
    return this.markerColor;
  }

  public ConfigProperty<Boolean> hudShowLow() {
    return this.hudShowLow;
  }

  public ConfigProperty<Boolean> hudLowColors() {
    return this.hudLowColors;
  }

  public ConfigProperty<Boolean> hudShowStorageName() {
    return this.hudShowStorageName;
  }

  public ConfigProperty<Float> hudEditorPanelX() {
    return this.hudEditorPanelX;
  }

  public ConfigProperty<Boolean> tooltipInfo() {
    return this.tooltipInfo;
  }

  public ConfigProperty<Boolean> categories() {
    return this.categories;
  }

  public ConfigProperty<Boolean> categoryColors() {
    return this.categoryColors;
  }

  public ConfigProperty<Boolean> chestMap() {
    return this.chestMap;
  }

  public ConfigProperty<Boolean> stockTab() {
    return this.stockTab;
  }

  public ConfigProperty<Boolean> signsTab() {
    return this.signsTab;
  }

  public ConfigProperty<Boolean> signBlock() {
    return this.signBlock;
  }

  public ConfigProperty<Boolean> signCategory() {
    return this.signCategory;
  }

  public ConfigProperty<Boolean> signItems() {
    return this.signItems;
  }

  public ConfigProperty<Boolean> schematicsTab() {
    return this.schematicsTab;
  }

  public ConfigProperty<Boolean> schematicImages() {
    return this.schematicImages;
  }

  public ConfigProperty<Boolean> schematicAutoImage() {
    return this.schematicAutoImage;
  }

  public ConfigProperty<Boolean> schematicImageTag() {
    return this.schematicImageTag;
  }

  public ConfigProperty<Boolean> cbTag() {
    return this.cbTag;
  }

  public ConfigProperty<Integer> cbOwnColor() {
    return this.cbOwnColor;
  }

  public ConfigProperty<Integer> cbOtherColor() {
    return this.cbOtherColor;
  }

  public ConfigProperty<Boolean> firstStartHelp() {
    return this.firstStartHelp;
  }

  public ConfigProperty<Boolean> helpButton() {
    return this.helpButton;
  }

  public ConfigProperty<Integer> updateColor() {
    return this.updateColor;
  }

  public ConfigProperty<Boolean> updateGlow() {
    return this.updateGlow;
  }

  public ConfigProperty<Boolean> updateHint() {
    return this.updateHint;
  }

  public ConfigProperty<Boolean> helpSeen() {
    return this.helpSeen;
  }

  public ConfigProperty<Boolean> clockTime() {
    return this.clockTime;
  }

  public ConfigProperty<Boolean> clockDate() {
    return this.clockDate;
  }

  public ConfigProperty<Boolean> clockWeekday() {
    return this.clockWeekday;
  }

  public ConfigProperty<Boolean> clockYear() {
    return this.clockYear;
  }

  public ConfigProperty<Boolean> clockSeconds() {
    return this.clockSeconds;
  }

  public ConfigProperty<Boolean> tools() {
    return this.tools;
  }

  public ConfigProperty<Boolean> chestsTab() {
    return this.chestsTab;
  }

  public ConfigProperty<Boolean> categoryPages() {
    return this.categoryPages;
  }

  public ConfigProperty<Boolean> projects() {
    return this.projects;
  }

  public ConfigProperty<Boolean> placeHint() {
    return this.placeHint;
  }

  public ConfigProperty<Boolean> enderStorage() {
    return this.enderStorage;
  }

  public ConfigProperty<Boolean> countShulkers() {
    return this.countShulkers;
  }

  public ConfigProperty<Boolean> staleReminder() {
    return this.staleReminder;
  }

  public ConfigProperty<Integer> staleDays() {
    return this.staleDays;
  }

  public ConfigProperty<Integer> hudMaxLines() {
    return this.hudMaxLines;
  }
}
