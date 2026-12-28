package de.amando.lagermod.core.data;

import java.util.UUID;

/**
 * Eine HUD-Tafel, zum Beispiel "Erze" oder "Farm". Jede Tafel hat einen eigenen Namen, einen
 * eigenen Platz, ein eigenes Aussehen und eigene markierte Items (pro Lager, siehe
 * {@link Storage#pinsFor(String)}).
 */
public class HudPanel {

  /** Die erste Tafel. Ihre Items stehen in {@link Storage#getPinned()} (wie vor Version 2.4). */
  public static final String MAIN_ID = "main";
  public static final int MAX_PANELS = 6;
  /** Farben zur Auswahl für die Überschrift (RGB). */
  public static final int[] TITLE_COLORS = {
      0xA855F7, 0x22D3EE, 0x22C55E, 0xEAB308, 0xF97316, 0xE11D48, 0xEC4899, 0x3B82F6, 0xFFFFFF
  };

  private String id;
  private String name;
  private boolean visible = true;
  /** Position als Anteil des freien Platzes: 0 = links/oben, 1 = rechts/unten. */
  private float x = 0.99F;
  private float y = 0.3F;
  private int scale = 100;
  private int opacity = 70;
  private boolean rounded = true;
  private int radius = 4;
  private boolean showTitle = true;
  private boolean icons = true;
  private boolean onlyPinned = true;
  private boolean showStacks;
  private int maxLines = 10;
  private boolean showLow = true;
  private boolean lowColors = true;
  private boolean showStorageName;
  /** Überschrift farbig (sonst weiß, Linie grau). */
  private boolean titleColored = true;
  private int titleColor = 0xA855F7;
  /** Fortschritt eines Bauprojekts unter den Items zeigen. */
  private boolean showProject;
  /** Welches Projekt (ID), null = das erste. */
  private String projectId;
  /** Uhrzeit/Datum als erste Zeile. */
  private boolean showClock;
  /** Nur die Uhr zeigen, keine Items (eigenes kleines Feld). */
  private boolean clockOnly;

  public HudPanel() {
  }

  public HudPanel(String id, String name) {
    this.id = id;
    this.name = name;
  }

  /** Neue, weitere Tafel: steht links, zeigt knappe Items nicht doppelt. */
  public static HudPanel extra(String name) {
    HudPanel panel = new HudPanel(UUID.randomUUID().toString(), name);
    panel.x = 0.01F;
    panel.showLow = false;
    return panel;
  }

  void repair() {
    if (this.id == null || this.id.isBlank()) {
      this.id = UUID.randomUUID().toString();
    }
    if (this.name == null || this.name.isBlank()) {
      this.name = "Kistenlager";
    }
    this.x = clamp01(this.x);
    this.y = clamp01(this.y);
    this.scale = Math.max(50, Math.min(200, this.scale == 0 ? 100 : this.scale));
    this.opacity = Math.max(0, Math.min(100, this.opacity));
    this.radius = Math.max(1, Math.min(10, this.radius));
    this.maxLines = Math.max(1, Math.min(30, this.maxLines == 0 ? 10 : this.maxLines));
  }

  /** Setzt Aussehen und Platz zurück, Name und Items bleiben. */
  public void resetLook() {
    HudPanel defaults = MAIN_ID.equals(this.id) ? new HudPanel(this.id, this.name)
        : extra(this.name);
    this.visible = true;
    this.x = defaults.x;
    this.y = defaults.y;
    this.scale = defaults.scale;
    this.opacity = defaults.opacity;
    this.rounded = defaults.rounded;
    this.radius = defaults.radius;
    this.showTitle = defaults.showTitle;
    this.icons = defaults.icons;
    this.onlyPinned = defaults.onlyPinned;
    this.showStacks = defaults.showStacks;
    this.maxLines = defaults.maxLines;
    this.showLow = defaults.showLow;
    this.lowColors = defaults.lowColors;
    this.showStorageName = defaults.showStorageName;
    this.titleColored = defaults.titleColored;
    this.titleColor = defaults.titleColor;
  }

  private static float clamp01(float value) {
    return Float.isNaN(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
  }

  public boolean isMain() {
    return MAIN_ID.equals(this.id);
  }

  public String getId() {
    return this.id;
  }

  public String getName() {
    return this.name;
  }

  public void setName(String name) {
    if (name != null && !name.isBlank()) {
      this.name = name.trim();
    }
  }

  public boolean isVisible() {
    return this.visible;
  }

  public void setVisible(boolean visible) {
    this.visible = visible;
  }

  public float getX() {
    return this.x;
  }

  public void setX(float x) {
    this.x = clamp01(x);
  }

  public float getY() {
    return this.y;
  }

  public void setY(float y) {
    this.y = clamp01(y);
  }

  public int getScale() {
    return this.scale;
  }

  public void setScale(int scale) {
    this.scale = scale;
  }

  public int getOpacity() {
    return this.opacity;
  }

  public void setOpacity(int opacity) {
    this.opacity = opacity;
  }

  public boolean isRounded() {
    return this.rounded;
  }

  public void setRounded(boolean rounded) {
    this.rounded = rounded;
  }

  public int getRadius() {
    return this.radius;
  }

  public void setRadius(int radius) {
    this.radius = radius;
  }

  public boolean isShowTitle() {
    return this.showTitle;
  }

  public void setShowTitle(boolean showTitle) {
    this.showTitle = showTitle;
  }

  public boolean isIcons() {
    return this.icons;
  }

  public void setIcons(boolean icons) {
    this.icons = icons;
  }

  public boolean isOnlyPinned() {
    return this.onlyPinned;
  }

  public void setOnlyPinned(boolean onlyPinned) {
    this.onlyPinned = onlyPinned;
  }

  public boolean isShowStacks() {
    return this.showStacks;
  }

  public void setShowStacks(boolean showStacks) {
    this.showStacks = showStacks;
  }

  public int getMaxLines() {
    return this.maxLines;
  }

  public void setMaxLines(int maxLines) {
    this.maxLines = maxLines;
  }

  public boolean isShowLow() {
    return this.showLow;
  }

  public void setShowLow(boolean showLow) {
    this.showLow = showLow;
  }

  public boolean isLowColors() {
    return this.lowColors;
  }

  public void setLowColors(boolean lowColors) {
    this.lowColors = lowColors;
  }

  public boolean isTitleColored() {
    return this.titleColored;
  }

  public void setTitleColored(boolean titleColored) {
    this.titleColored = titleColored;
  }

  /** Farbe der Überschrift als RGB, ohne Alpha. */
  public int getTitleColor() {
    return this.titleColor & 0xFFFFFF;
  }

  public void setTitleColor(int titleColor) {
    this.titleColor = titleColor & 0xFFFFFF;
  }

  public boolean isShowProject() {
    return this.showProject;
  }

  public void setShowProject(boolean showProject) {
    this.showProject = showProject;
  }

  public boolean isShowClock() {
    return this.showClock;
  }

  public void setShowClock(boolean showClock) {
    this.showClock = showClock;
  }

  public boolean isClockOnly() {
    return this.clockOnly;
  }

  public void setClockOnly(boolean clockOnly) {
    this.clockOnly = clockOnly;
  }

  public String getProjectId() {
    return this.projectId;
  }

  public void setProjectId(String projectId) {
    this.projectId = projectId;
  }

  public boolean isShowStorageName() {
    return this.showStorageName;
  }

  public void setShowStorageName(boolean showStorageName) {
    this.showStorageName = showStorageName;
  }
}
