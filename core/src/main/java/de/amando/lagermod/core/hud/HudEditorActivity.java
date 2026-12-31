package de.amando.lagermod.core.hud;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.LagerConfig;
import de.amando.lagermod.core.data.HudPanel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.labymod.api.Laby;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextDecoration;
import net.labymod.api.client.gfx.pipeline.renderer.text.TextRenderingOptions;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.client.gui.icon.catalog.IconsCommon;
import net.labymod.api.client.gui.icon.catalog.IconsMods;
import net.labymod.api.client.gui.mouse.MutableMouse;
import net.labymod.api.client.gui.screen.Parent;
import net.labymod.api.client.gui.screen.ScreenContext;
import net.labymod.api.client.gui.screen.activity.Activity;
import net.labymod.api.client.gui.screen.activity.AutoActivity;
import net.labymod.api.client.gui.screen.key.InputType;
import net.labymod.api.client.gui.screen.key.Key;
import net.labymod.api.client.gui.screen.key.MouseButton;
import net.labymod.api.client.gui.screen.state.ClipShape;
import net.labymod.api.client.gui.screen.state.RoundedData;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.gui.window.Window;
import net.labymod.api.configuration.exception.ConfigurationSaveException;
import net.labymod.api.configuration.loader.property.ConfigProperty;
import net.labymod.api.util.I18n;

/**
 * Eigener HUD-Editor für das Kistenlager-HUD, aufgebaut wie der HUD-Editor von OPSUCHT Chat:
 * rechts eine dunkle Tafel mit Reglern und Schaltern, links das HUD als Vorschau. Das HUD kann
 * mit der Maus verschoben werden. Jede Änderung ist sofort zu sehen.
 */
@AutoActivity
public class HudEditorActivity extends Activity {

  private static final float PANEL_WIDTH = 230.0F;
  private static final float PANEL_MARGIN = 8.0F;
  private static final float PADDING = 6.0F;
  private static final float HEADER_HEIGHT = 36.0F;
  private static final float FOOTER_HEIGHT = 30.0F;
  /** Gap above a section box plus its title line. */
  private static final float SECTION_GAP = 8.0F;
  private static final float SECTION_TITLE_HEIGHT = 16.0F;
  private static final float SECTION_BOTTOM = 4.0F;
  private static final float SECTION_ICON_SIZE = 12.0F;
  private static final float ROW_INDENT = 22.0F;
  private static final float ROW_RIGHT = 6.0F;
  private static final float SWITCH_ROW_HEIGHT = 12.0F;
  private static final float SLIDER_ROW_HEIGHT = 12.0F;
  private static final float BUTTON_PAIR_HEIGHT = 14.0F;
  private static final float SWITCH_WIDTH = 16.0F;
  private static final float SWITCH_HEIGHT = 8.0F;
  private static final float BUTTON_HEIGHT = 18.0F;
  private static final float CLOSE_SIZE = 14.0F;
  private static final float TITLE_ICON_SIZE = 20.0F;
  private static final long RESET_CONFIRM_MILLIS = 3000L;

  private static final int PANEL_BACKGROUND = 0xEB120E1C;
  private static final int PANEL_BORDER = 0xFFA855F7;
  private static final int SECTION_BACKGROUND = 0x8C221C30;
  private static final int SECTION_BORDER = 0x30FFFFFF;
  private static final int TEXT_COLOR = 0xFFFFFFFF;
  private static final int SUBTITLE_COLOR = 0xFFB4B4C4;
  private static final int VALUE_COLOR = 0xFFE0E0EA;
  private static final int TRACK_COLOR = 0xFF3A3A48;
  private static final int SLIDER_COLOR = 0xFFA855F7;
  private static final int SWITCH_ON_COLOR = 0xFF22D3EE;
  private static final int SWITCH_OFF_COLOR = 0xFF4A4A58;
  private static final int CLOSE_BACKGROUND = 0xFF1E1A28;
  private static final int CLOSE_BORDER = 0xFF6B6B7B;
  private static final int RESET_BACKGROUND = 0xFF2A2835;
  private static final int BUTTON_OUTLINE = 0xFF6B6B7B;
  private static final int WARNING_COLOR = 0xFFE11D48;

  private static final int COLOR_POSITION = 0xFFA855F7;
  private static final int COLOR_APPEARANCE = 0xFF22D3EE;
  private static final int COLOR_CONTENT = 0xFF22C55E;
  private static final int COLOR_FEATURES = 0xFFEAB308;
  private static final int COLOR_OTHER_PANEL = 0xFF6B6B7B;

  private static final RoundedData PANEL_SHAPE = RoundedData.builder()
      .setRadius(6.0F).setBorderThickness(1.5F).setBorderColor(PANEL_BORDER).build();
  private static final RoundedData SECTION_SHAPE = RoundedData.builder()
      .setRadius(4.0F).setBorderThickness(1.0F).setBorderColor(SECTION_BORDER).build();
  private static final RoundedData BUTTON_SHAPE = RoundedData.builder().setRadius(4.0F).build();
  private static final RoundedData RESET_SHAPE = RoundedData.builder()
      .setRadius(4.0F).setBorderThickness(1.0F).setBorderColor(BUTTON_OUTLINE).build();
  private static final RoundedData RESET_ARMED_SHAPE = RoundedData.builder()
      .setRadius(4.0F).setBorderThickness(1.0F).setBorderColor(WARNING_COLOR).build();
  private static final RoundedData CLOSE_SHAPE = RoundedData.builder()
      .setRadius(3.0F).setBorderThickness(1.0F).setBorderColor(CLOSE_BORDER).build();
  private static final RoundedData SWITCH_SHAPE = RoundedData.builder()
      .setRadius(SWITCH_HEIGHT / 2.0F).build();
  private static final RoundedData TRACK_SHAPE = RoundedData.builder().setRadius(1.0F).build();

  private static final Component TITLE = Component.translatable("lagermod.editor.title")
      .decorate(TextDecoration.BOLD);
  private static final Component SUBTITLE = Component.translatable("lagermod.editor.subtitle");
  private static final Component CLOSE = Component.text("\u00D7");
  private static final Component SAVE = Component.translatable("lagermod.editor.save");
  private static final Component RESET = Component.translatable("lagermod.editor.reset");
  private static final Component RESET_CONFIRM =
      Component.translatable("lagermod.editor.resetConfirm");


  private final LagerAddon addon;
  private final List<Row> rows = new ArrayList<>();
  /** Die Tafel, die gerade eingestellt wird. */
  private HudPanel panel;
  /** Name der Tafel wird gerade getippt. */
  private boolean editingName;
  private long deleteArmedMillis;

  // Lage im letzten Bild, in skalierten Bildschirm-Pixeln
  private float panelX;
  private float panelY;
  private float panelHeight;
  private float contentTop;
  private float contentBottom;
  private float scroll;
  private float contentHeight;

  private SliderRow draggedSlider;
  private boolean draggingHud;
  private boolean panelLeft;
  private boolean draggingPanel;
  private float panelDragOffset;
  private float dragOffsetX;
  private float dragOffsetY;
  private long resetArmedMillis;

  public HudEditorActivity(LagerAddon addon) {
    super(false);
    this.addon = addon;
    List<HudPanel> panels = addon.lager().hudPanels();
    this.panel = panels.isEmpty() ? new HudPanel(HudPanel.MAIN_ID, "Kistenlager") : panels.get(0);
  }

  private HudPanel panel() {
    // Falls die Tafel gelöscht wurde: zurück zur ersten
    if (!this.addon.lager().hudPanels().contains(this.panel)
        && !this.addon.lager().hudPanels().isEmpty()) {
      this.panel = this.addon.lager().hudPanels().get(0);
    }
    return this.panel;
  }

  private void selectPanel(int direction) {
    List<HudPanel> panels = this.addon.lager().hudPanels();
    if (panels.isEmpty()) {
      return;
    }
    int index = Math.max(0, panels.indexOf(this.panel()));
    this.finishEditing();
    this.panel = panels.get(Math.floorMod(index + direction, panels.size()));
  }

  private boolean isDeleteArmed() {
    return System.currentTimeMillis() - this.deleteArmedMillis < RESET_CONFIRM_MILLIS;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void initialize(Parent parent) {
    try {
      super.initialize(parent);
    } catch (RuntimeException exception) {
      this.addon.logger().warn("Could not open the LagerMod HUD editor", exception);
      Laby.labyAPI().minecraft().executeNextTick(this::close);
    }
  }

  @Override
  public void onOpenScreen() {
    super.onOpenScreen();
    this.addon.setHudEditorOpen(true);
  }

  @Override
  public void onCloseScreen() {
    super.onCloseScreen();
    this.finishEditing();
    this.addon.setHudEditorOpen(false);
    // Schließen mit X oder ESC behält die Änderungen, wie "Speichern"
    this.save();
  }

  // ---------------------------------------------------------------------------------------------
  // Zeilen
  // ---------------------------------------------------------------------------------------------

  private void buildRows() {
    if (!this.rows.isEmpty()) {
      return;
    }
    LagerConfig config = this.addon.configuration();
    LagerHud hud = this.addon.hud();

    this.rows.add(new SectionRow("panels", IconsCommon.EYE, COLOR_POSITION));
    this.rows.add(new PanelRow());
    this.rows.add(new NameRow());
    this.rows.add(new PresetRow(JOB_NAMES_TOP));
    this.rows.add(new PresetRow(JOB_NAMES_BOTTOM));
    this.rows.add(new ButtonPairRow(
        () -> Component.translatable("lagermod.editor.panelAdd"),
        () -> Component.translatable(this.panel().isMain() ? "lagermod.editor.panelMain"
            : this.isDeleteArmed() ? "lagermod.editor.resetConfirm"
                : "lagermod.editor.panelDelete"),
        () -> {
          HudPanel added = this.addon.lager().addPanel();
          if (added != null) {
            this.finishEditing();
            this.panel = added;
            this.startEditing();
          }
        },
        () -> {
          if (this.panel().isMain()) {
            return;
          }
          if (this.isDeleteArmed()) {
            this.deleteArmedMillis = 0L;
            this.addon.lager().removePanel(this.panel());
            this.panel = this.addon.lager().hudPanels().get(0);
          } else {
            this.deleteArmedMillis = System.currentTimeMillis();
          }
        }));
    this.rows.add(new HintRow("panelsHint"));

    this.rows.add(new SectionRow("position", IconsMods.MOVE_WIDGET, COLOR_POSITION));
    this.rows.add(new SliderRow("positionX", 0, 100, "%",
        () -> Math.round(this.panel().getX() * 100.0F),
        value -> this.panel().setX(value / 100.0F)));
    this.rows.add(new SliderRow("positionY", 0, 100, "%",
        () -> Math.round(this.panel().getY() * 100.0F),
        value -> this.panel().setY(value / 100.0F)));
    this.rows.add(new ButtonPairRow("cornerTopLeft", "cornerTopRight",
        () -> hud.moveToCorner(this.panel(), false, false),
        () -> hud.moveToCorner(this.panel(), true, false)));
    this.rows.add(new ButtonPairRow("cornerBottomLeft", "cornerBottomRight",
        () -> hud.moveToCorner(this.panel(), false, true),
        () -> hud.moveToCorner(this.panel(), true, true)));
    this.rows.add(new HintRow("dragHint"));

    this.rows.add(new SectionRow("appearance", IconsCommon.EYE, COLOR_APPEARANCE));
    this.rows.add(new SliderRow("size", 50, 200, "%",
        () -> this.panel().getScale(), value -> this.panel().setScale(value)));
    this.rows.add(new SliderRow("opacity", 0, 100, "%",
        () -> this.panel().getOpacity(), value -> this.panel().setOpacity(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.roundedCorners"),
        () -> this.panel().isRounded(), value -> this.panel().setRounded(value)));
    this.rows.add(new SliderRow("cornerRadius", 1, 10, "",
        () -> this.panel().getRadius(), value -> this.panel().setRadius(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showTitle"),
        () -> this.panel().isShowTitle(), value -> this.panel().setShowTitle(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.titleColored"),
        () -> this.panel().isTitleColored(), value -> this.panel().setTitleColored(value)));
    this.rows.add(new ColorRow());
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showIcons"),
        () -> this.panel().isIcons(), value -> this.panel().setIcons(value)));

    this.rows.add(new SectionRow("content", IconsCommon.CHAT_BUBBLE, COLOR_CONTENT));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.onlyPinned"),
        () -> this.panel().isOnlyPinned(), value -> this.panel().setOnlyPinned(value)));
    this.rows.add(new HintRow("pinHint"));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showLow"),
        () -> this.panel().isShowLow(), value -> this.panel().setShowLow(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.lowColors"),
        () -> this.panel().isLowColors(), value -> this.panel().setLowColors(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showStorageName"),
        () -> this.panel().isShowStorageName(),
        value -> this.panel().setShowStorageName(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showStacks"),
        () -> this.panel().isShowStacks(), value -> this.panel().setShowStacks(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showProject"),
        () -> this.panel().isShowProject(), value -> this.panel().setShowProject(value)));
    this.rows.add(new ProjectRow());
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showClock"),
        () -> this.panel().isShowClock(), value -> this.panel().setShowClock(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.clockOnly"),
        () -> this.panel().isClockOnly(), value -> this.panel().setClockOnly(value)));
    this.rows.add(new SliderRow("maxLines", 1, 30, "",
        () -> this.panel().getMaxLines(), value -> this.panel().setMaxLines(value)));

    this.rows.add(new SectionRow("features", IconsCommon.GEAR, COLOR_FEATURES));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.addonEnabled"),
        config.enabled()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.scanBar"),
        config.scanBar()));
    this.rows.add(new HintRow("scanBarHint"));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.marker"),
        config.marker()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.markerActionBar"),
        config.markerActionBar()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.markerFrame"),
        config.markerFrame()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.markerGlow"),
        config.markerGlow()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.markerTopBox"),
        config.markerTopBox()));
    this.rows.add(new HintRow("markerColor"));
    this.rows.add(new ColorRow(() -> config.markerColor().get(),
        value -> config.markerColor().set(value & 0xFFFFFF)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.tooltipInfo"),
        config.tooltipInfo()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.categories"),
        config.categories()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.categoryColors"),
        config.categoryColors()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.categoryPages"),
        config.categoryPages()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.chestMap"),
        config.chestMap()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.projects"),
        config.projects()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.tools"),
        config.tools()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.stockTab"),
        config.stockTab()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.signsTab"),
        config.signsTab()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.signBlock"),
        config.signBlock()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.signCategory"),
        config.signCategory()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.signItems"),
        config.signItems()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.schematicsTab"),
        config.schematicsTab()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.schematicImages"),
        config.schematicImages()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.schematicAutoImage"),
        config.schematicAutoImage()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.schematicImageTag"),
        config.schematicImageTag()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.cbTag"),
        config.cbTag()));
    this.rows.add(new HintRow("cbOwnColor"));
    this.rows.add(new ColorRow(() -> config.cbOwnColor().get(),
        value -> config.cbOwnColor().set(value & 0xFFFFFF)));
    this.rows.add(new HintRow("cbOtherColor"));
    this.rows.add(new ColorRow(() -> config.cbOtherColor().get(),
        value -> config.cbOtherColor().set(value & 0xFFFFFF)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.firstStartHelp"),
        config.firstStartHelp()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.helpButton"),
        config.helpButton()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.updateHint"),
        config.updateHint()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.updateGlow"),
        config.updateGlow()));
    this.rows.add(new HintRow("updateColor"));
    this.rows.add(new ColorRow(() -> config.updateColor().get(),
        value -> config.updateColor().set(value & 0xFFFFFF)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.clockTime"),
        config.clockTime()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.clockSeconds"),
        config.clockSeconds()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.clockDate"),
        config.clockDate()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.clockWeekday"),
        config.clockWeekday()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.clockYear"),
        config.clockYear()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.placeHint"),
        config.placeHint()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.enderStorage"),
        config.enderStorage()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.countShulkers"),
        config.countShulkers()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.staleReminder"),
        config.staleReminder()));
    this.rows.add(new SliderRow("staleDays", 1, 30, "",
        () -> config.staleDays().get(), value -> config.staleDays().set(value)));
    this.rows.add(new KeysRow(config));
    this.rows.add(new HintRow("keysHint"));

    // Eigenes Ladebild "Allingtonia Studios": eigene Datei, gilt nach einem Neustart
    this.rows.add(new SectionRow("startbild",
        de.amando.lagermod.core.startbild.StartbildPreview.IMAGE, COLOR_POSITION));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.startbild"),
        de.amando.lagermod.core.startbild.StartbildSetting::enabled,
        de.amando.lagermod.core.startbild.StartbildSetting::setEnabled));
    this.rows.add(new Row() {
      @Override
      float height() {
        return de.amando.lagermod.core.startbild.StartbildPreview.HEIGHT;
      }

      @Override
      void render(ScreenCanvas canvas, float x, float y, float width) {
        de.amando.lagermod.core.startbild.StartbildPreview.render(canvas, x, y, width);
      }
    });
    this.rows.add(new HintRow("startbildHint"));
  }

  private boolean fullyVisible(Row row) {
    return row.y >= this.contentTop - 0.5F && row.y + row.height() <= this.contentBottom + 0.5F;
  }

  private static Window window() {
    return Laby.labyAPI().minecraft().minecraftWindow();
  }

  // ---------------------------------------------------------------------------------------------
  // Zeichnen
  // ---------------------------------------------------------------------------------------------

  @Override
  public void render(ScreenContext context) {
    this.buildRows();
    ScreenCanvas canvas = context.canvas();
    // Vorschau aller Tafeln. Die gewählte Tafel hat einen lila Rahmen, die anderen einen grauen.
    LagerHud hud = this.addon.hud();
    HudPanel selected = this.panel();
    MutableMouse mouse = context.mouse();
    for (HudPanel other : this.addon.lager().hudPanels()) {
      if (!other.isVisible()) {
        // Ausgeschaltete Tafeln sind auch im Editor weg (in der Liste bleiben sie)
        continue;
      }
      hud.render(context, other, true);
      if (!hud.wasRenderedRecently(other)) {
        continue;
      }
      boolean isSelected = other == selected;
      boolean hover = isSelected && (this.draggingHud
          || hud.contains(other, (float) mouse.getXDouble(), (float) mouse.getYDouble()));
      int color = hover ? TEXT_COLOR : isSelected ? COLOR_POSITION : COLOR_OTHER_PANEL;
      canvas.submitRelativeOutlineRect(hud.screenX(other) - 1.0F, hud.screenY(other) - 1.0F,
          hud.screenWidth(other) + 2.0F, hud.screenHeight(other) + 2.0F, 1.0F, color, color);
    }
    float screenWidth = window().getScaledWidth();
    float screenHeight = window().getScaledHeight();

    // Die Tafel weicht dem HUD aus: liegt das HUD rechts, kommt die Tafel nach links
    if (!this.draggingHud && hud.wasRenderedRecently(selected)) {
      this.panelLeft = hud.screenX(selected) + hud.screenWidth(selected) / 2.0F
          > screenWidth / 2.0F;
    }
    float savedX = this.addon.configuration().hudEditorPanelX().get();
    if (savedX >= 0.0F) {
      // Selbst verschoben: dort lassen (bleibt im Bild)
      this.panelX = Math.max(0.0F, Math.min(screenWidth - PANEL_WIDTH, savedX));
    } else {
      this.panelX = this.panelLeft ? PANEL_MARGIN : screenWidth - PANEL_WIDTH - PANEL_MARGIN;
    }
    this.panelY = PANEL_MARGIN;
    this.panelHeight = screenHeight - PANEL_MARGIN * 2.0F;
    this.contentTop = this.panelY + HEADER_HEIGHT;
    this.contentBottom = this.panelY + this.panelHeight - FOOTER_HEIGHT;

    canvas.submitRelativeRoundedRect(this.panelX, this.panelY, PANEL_WIDTH, this.panelHeight,
        PANEL_BACKGROUND, PANEL_SHAPE);

    // Header: gear, title, subtitle, close button.
    float titleX = this.panelX + PADDING + TITLE_ICON_SIZE + 6.0F;
    canvas.submitIcon(IconsCommon.GEAR, this.panelX + PADDING + 2.0F, this.panelY + 8.0F,
        TITLE_ICON_SIZE, TITLE_ICON_SIZE, false, COLOR_POSITION);
    canvas.submitComponent(TITLE, titleX, this.panelY + 9.0F, TEXT_COLOR,
        TextRenderingOptions.SHADOW);
    // Untertitel kürzen, damit er nicht über den Rand ragt
    String subtitle = I18n.translate("lagermod.editor.subtitle");
    float subtitleMax = this.panelX + PANEL_WIDTH - PADDING - titleX;
    while (canvas.getTextWidth(subtitle) > subtitleMax && subtitle.length() > 4) {
      subtitle = subtitle.substring(0, subtitle.length() - 2) + "…";
    }
    canvas.submitText(subtitle, titleX, this.panelY + 20.0F, SUBTITLE_COLOR,
        TextRenderingOptions.SHADOW);
    float closeY = this.closeY();
    canvas.submitRelativeRoundedRect(this.closeX(), closeY, CLOSE_SIZE, CLOSE_SIZE,
        CLOSE_BACKGROUND, CLOSE_SHAPE);
    canvas.submitComponent(CLOSE, this.closeX() + (CLOSE_SIZE - canvas.getTextWidth(CLOSE)) / 2.0F,
        closeY + (CLOSE_SIZE - canvas.getLineHeight()) / 2.0F + 1.0F, TEXT_COLOR,
        TextRenderingOptions.SHADOW);

    // Sections with their rows, scrollable.
    this.contentHeight = 0.0F;
    for (Row row : this.rows) {
      this.contentHeight += row.height();
    }
    // Etwas Luft unter dem letzten Abschnitt, damit die letzte Zeile ganz lesbar ist
    this.contentHeight += SECTION_BOTTOM + 10.0F;
    this.clampScroll();

    float y = this.contentTop - this.scroll;
    for (Row row : this.rows) {
      row.y = y;
      y += row.height();
    }

    canvas.pushClipShape(ClipShape.rect(this.panelX, this.contentTop, PANEL_WIDTH,
        this.contentBottom - this.contentTop));
    float boxX = this.panelX + PADDING;
    float boxWidth = PANEL_WIDTH - PADDING * 2.0F;
    for (int i = 0; i < this.rows.size(); i++) {
      if (!(this.rows.get(i) instanceof SectionRow section)) {
        continue;
      }
      int last = i;
      while (last + 1 < this.rows.size() && !(this.rows.get(last + 1) instanceof SectionRow)) {
        last++;
      }
      Row lastRow = this.rows.get(last);
      float top = section.y + SECTION_GAP;
      float bottom = lastRow.y + lastRow.height() + SECTION_BOTTOM;
      // Text is not cut by the clip shape, so boxes are trimmed to the visible area and only
      // rows that are fully visible are drawn; nothing reaches under the header or footer.
      float visibleTop = Math.max(top, this.contentTop);
      float visibleBottom = Math.min(bottom, this.contentBottom);
      if (visibleBottom > visibleTop) {
        canvas.submitRelativeRoundedRect(boxX, visibleTop, boxWidth, visibleBottom - visibleTop,
            SECTION_BACKGROUND, SECTION_SHAPE);
      }
      if (this.fullyVisible(section)) {
        section.render(canvas, boxX, section.y, boxWidth);
      }
    }
    float rowX = this.rowX();
    float rowWidth = this.rowWidth();
    for (Row row : this.rows) {
      if (!(row instanceof SectionRow) && this.fullyVisible(row)) {
        row.render(canvas, rowX, row.y, rowWidth);
      }
    }
    canvas.popClipShape();

    // Bildlaufleiste, wenn nicht alles auf einmal passt (Mausrad scrollt)
    float visible = this.contentBottom - this.contentTop;
    if (this.contentHeight > visible + 0.5F) {
      float trackX = this.panelX + PANEL_WIDTH - 4.0F;
      canvas.submitRelativeRoundedRect(trackX, this.contentTop, 2.0F, visible, TRACK_COLOR,
          TRACK_SHAPE);
      float thumbHeight = Math.max(16.0F, visible * visible / this.contentHeight);
      float maxScroll = this.contentHeight - visible;
      float thumbY = this.contentTop + (visible - thumbHeight) * (this.scroll / maxScroll);
      canvas.submitRelativeRoundedRect(trackX, thumbY, 2.0F, thumbHeight, SLIDER_COLOR,
          TRACK_SHAPE);
    }

    // Footer buttons.
    float buttonY = this.buttonY();
    float buttonWidth = this.buttonWidth();
    float saveX = this.panelX + PADDING;
    float resetX = saveX + buttonWidth + PADDING;
    canvas.submitRelativeRoundedRect(saveX, buttonY, buttonWidth, BUTTON_HEIGHT, COLOR_POSITION,
        BUTTON_SHAPE);
    this.button(canvas, IconsCommon.CHECK, SAVE, saveX, buttonY, buttonWidth, TEXT_COLOR);

    boolean armed = this.isResetArmed();
    canvas.submitRelativeRoundedRect(resetX, buttonY, buttonWidth, BUTTON_HEIGHT,
        RESET_BACKGROUND, armed ? RESET_ARMED_SHAPE : RESET_SHAPE);
    this.button(canvas, IconsCommon.REFRESH, armed ? RESET_CONFIRM : RESET, resetX, buttonY,
        buttonWidth, armed ? WARNING_COLOR : TEXT_COLOR);
  }

  /**
   * Draws an icon and a label centred on a button.
   */
  private void button(
      ScreenCanvas canvas,
      Icon icon,
      Component text,
      float x,
      float y,
      float width,
      int color
  ) {
    float iconSize = 9.0F;
    float textWidth = canvas.getTextWidth(text);
    float contentWidth = iconSize + 4.0F + textWidth;
    float startX = x + (width - contentWidth) / 2.0F;
    canvas.submitIcon(icon, startX, y + (BUTTON_HEIGHT - iconSize) / 2.0F, iconSize, iconSize,
        false, color);
    canvas.submitComponent(text, startX + iconSize + 4.0F,
        y + (BUTTON_HEIGHT - canvas.getLineHeight()) / 2.0F + 1.0F, color,
        TextRenderingOptions.SHADOW);
  }

  private float rowX() {
    return this.panelX + PADDING + ROW_INDENT;
  }

  private float rowWidth() {
    return PANEL_WIDTH - PADDING * 2.0F - ROW_INDENT - ROW_RIGHT;
  }

  private float closeX() {
    return this.panelX + PANEL_WIDTH - PADDING - CLOSE_SIZE;
  }

  private float closeY() {
    return this.panelY + PADDING;
  }

  private float buttonY() {
    return this.panelY + this.panelHeight - FOOTER_HEIGHT + (FOOTER_HEIGHT - BUTTON_HEIGHT) / 2.0F;
  }

  private float buttonWidth() {
    return (PANEL_WIDTH - PADDING * 3.0F) / 2.0F;
  }

  private void clampScroll() {
    float max = Math.max(0.0F, this.contentHeight - (this.contentBottom - this.contentTop));
    this.scroll = Math.max(0.0F, Math.min(max, this.scroll));
  }

  private boolean isResetArmed() {
    return System.currentTimeMillis() - this.resetArmedMillis < RESET_CONFIRM_MILLIS;
  }

  // ---------------------------------------------------------------------------------------------
  // Eingaben
  // ---------------------------------------------------------------------------------------------

  @Override
  public boolean mouseClicked(MutableMouse mouse, MouseButton mouseButton) {
    if (!mouseButton.isLeft()) {
      return true;
    }
    float x = (float) mouse.getXDouble();
    float y = (float) mouse.getYDouble();

    if (this.editingName && !this.isInsidePanel(x, y)) {
      this.finishEditing();
    }
    if (!this.isInsidePanel(x, y)) {
      LagerHud hud = this.addon.hud();
      List<HudPanel> panels = this.addon.lager().hudPanels();
      // Die gewählte Tafel hat Vorrang, dann die oberste (zuletzt gezeichnete)
      HudPanel hit = hud.contains(this.panel(), x, y) ? this.panel() : null;
      for (int i = panels.size() - 1; hit == null && i >= 0; i--) {
        if (hud.contains(panels.get(i), x, y)) {
          hit = panels.get(i);
        }
      }
      if (hit != null) {
        this.panel = hit;
        this.draggingHud = true;
        this.dragOffsetX = x - hud.screenX(hit);
        this.dragOffsetY = y - hud.screenY(hit);
      }
      return true;
    }

    if (y >= this.closeY() && y < this.closeY() + CLOSE_SIZE && x >= this.closeX()
        && x < this.closeX() + CLOSE_SIZE) {
      this.close();
      return true;
    }

    // Am Kopf der Tafel greifen und verschieben
    if (y < this.contentTop) {
      this.draggingPanel = true;
      this.panelDragOffset = x - this.panelX;
      return true;
    }

    float buttonY = this.buttonY();
    if (y >= buttonY && y < buttonY + BUTTON_HEIGHT) {
      float saveX = this.panelX + PADDING;
      float resetX = saveX + this.buttonWidth() + PADDING;
      if (x >= saveX && x < saveX + this.buttonWidth()) {
        this.close();
      } else if (x >= resetX && x < resetX + this.buttonWidth()) {
        if (this.isResetArmed()) {
          this.resetArmedMillis = 0L;
          this.resetToDefaults();
        } else {
          this.resetArmedMillis = System.currentTimeMillis();
        }
      }
      return true;
    }

    if (y < this.contentTop || y >= this.contentBottom) {
      return true;
    }
    for (Row row : this.rows) {
      if (y >= row.y && y < row.y + row.height()) {
        if (row instanceof SliderRow slider) {
          this.draggedSlider = slider;
          slider.setFromMouse(x, this.rowX(), this.rowWidth());
        } else if (row instanceof SwitchRow switchRow) {
          switchRow.toggle();
        } else if (row instanceof ButtonPairRow buttons) {
          buttons.click(x, this.rowX(), this.rowWidth());
        } else if (row instanceof PanelRow panelRow) {
          panelRow.click(x, y, this.rowX(), this.rowWidth());
        } else if (row instanceof ColorRow colorRow) {
          colorRow.click(x, this.rowX());
        } else if (row instanceof ProjectRow) {
          this.nextProject();
        } else if (row instanceof PresetRow preset) {
          preset.click(x, this.rowX(), this.rowWidth());
        } else if (row instanceof NameRow) {
          if (this.editingName) {
            this.finishEditing();
          } else {
            this.startEditing();
          }
        }
        break;
      }
    }
    return true;
  }

  @Override
  public boolean mouseDragged(MutableMouse mouse, MouseButton button, double deltaX,
      double deltaY) {
    float x = (float) mouse.getXDouble();
    float y = (float) mouse.getYDouble();
    if (this.draggedSlider != null) {
      this.draggedSlider.setFromMouse(x, this.rowX(), this.rowWidth());
      return true;
    }
    if (this.draggingPanel) {
      float maxX = Math.max(0.0F, window().getScaledWidth() - PANEL_WIDTH);
      this.addon.configuration().hudEditorPanelX()
          .set(Math.max(0.0F, Math.min(maxX, x - this.panelDragOffset)));
      return true;
    }
    if (this.draggingHud) {
      this.addon.hud().moveTo(this.panel(), x - this.dragOffsetX, y - this.dragOffsetY);
      return true;
    }
    return super.mouseDragged(mouse, button, deltaX, deltaY);
  }

  @Override
  public boolean mouseReleased(MutableMouse mouse, MouseButton mouseButton) {
    this.draggedSlider = null;
    this.draggingHud = false;
    this.draggingPanel = false;
    return true;
  }

  @Override
  public boolean mouseScrolled(MutableMouse mouse, double scrollDelta) {
    if (this.isInsidePanel((float) mouse.getXDouble(), (float) mouse.getYDouble())) {
      this.scroll -= (float) scrollDelta * 12.0F;
      this.clampScroll();
    }
    return true;
  }

  @Override
  public boolean keyPressed(Key key, InputType type) {
    if (this.editingName) {
      if (key == Key.ESCAPE || key == Key.ENTER) {
        this.finishEditing();
      } else if (key == Key.BACK && !this.nameDraft.isEmpty()) {
        this.nameDraft = this.nameDraft.substring(0, this.nameDraft.length() - 1);
      }
      return true;
    }
    if (key == Key.ESCAPE || key == this.addon.configuration().hudEditorKey().get()) {
      this.close();
    }
    return true;
  }

  @Override
  public boolean charTyped(Key key, char character) {
    if (this.editingName && character >= ' ' && character != 127
        && this.nameDraft.length() < 24) {
      this.nameDraft += character;
    }
    return true;
  }

  /** Was gerade als Name getippt wird. Beginnt leer. */
  private String nameDraft = "";

  /** Namensfeld leeren und tippen lassen. */
  private void startEditing() {
    this.editingName = true;
    this.nameDraft = "";
  }

  /** Getippten Namen übernehmen. Leer gelassen bleibt der alte Name. */
  private void finishEditing() {
    if (this.editingName && !this.nameDraft.isBlank()) {
      this.panel().setName(this.nameDraft);
    }
    this.editingName = false;
    this.nameDraft = "";
  }

  private boolean isInsidePanel(float x, float y) {
    return x >= this.panelX && x < this.panelX + PANEL_WIDTH
        && y >= this.panelY && y < this.panelY + this.panelHeight;
  }

  private void close() {
    window().displayScreenRaw(null);
  }

  private void save() {
    this.addon.lager().panelsChanged();
    try {
      this.addon.saveConfiguration();
    } catch (ConfigurationSaveException exception) {
      this.addon.logger().error("Could not save the LagerMod settings", exception);
    } catch (RuntimeException exception) {
      this.addon.logger().error("Could not save the LagerMod settings", exception);
    }
  }

  /** Setzt alle Werte dieses Editors zurück, auch die Position. */
  private void resetToDefaults() {
    this.panel().resetLook();
    this.addon.configuration().hudEditorPanelX().reset();
  }

  // ---------------------------------------------------------------------------------------------
  // Row types
  // ---------------------------------------------------------------------------------------------

  private abstract static class Row {

    protected float y;

    abstract float height();

    abstract void render(ScreenCanvas canvas, float x, float y, float width);
  }

  /**
   * Title line of a section. The section box itself is drawn by the activity, because it spans
   * every row of the section.
   */
  private static final class SectionRow extends Row {

    private final Component label;
    private final Icon icon;
    private final int color;

    SectionRow(String key, Icon icon, int color) {
      this.label = Component.translatable("lagermod.editor.section." + key)
          .decorate(TextDecoration.BOLD);
      this.icon = icon;
      this.color = color;
    }

    @Override
    float height() {
      return SECTION_GAP + SECTION_TITLE_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      float titleY = y + SECTION_GAP;
      canvas.submitIcon(this.icon, x + (ROW_INDENT - SECTION_ICON_SIZE) / 2.0F, titleY + 3.0F,
          SECTION_ICON_SIZE, SECTION_ICON_SIZE, false, this.color);
      canvas.submitComponent(this.label, x + ROW_INDENT, titleY + 5.0F, this.color,
          TextRenderingOptions.SHADOW);
    }
  }

  private static final class SwitchRow extends Row {

    private final Component label;
    private final Supplier<Boolean> getter;
    private final Consumer<Boolean> setter;

    SwitchRow(Component label, ConfigProperty<Boolean> property) {
      this(label, property::get, property::set);
    }

    SwitchRow(Component label, Supplier<Boolean> getter, Consumer<Boolean> setter) {
      this.label = Component.empty().append(label).append(Component.text(":"));
      this.getter = getter;
      this.setter = setter;
    }

    void toggle() {
      this.setter.accept(!Boolean.TRUE.equals(this.getter.get()));
    }

    @Override
    float height() {
      return SWITCH_ROW_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      boolean on = Boolean.TRUE.equals(this.getter.get());
      canvas.submitComponent(this.label, x, y + 2.0F, TEXT_COLOR, TextRenderingOptions.SHADOW);
      float switchX = x + width - SWITCH_WIDTH;
      float switchY = y + (SWITCH_ROW_HEIGHT - SWITCH_HEIGHT) / 2.0F;
      canvas.submitRelativeRoundedRect(switchX, switchY, SWITCH_WIDTH, SWITCH_HEIGHT,
          on ? SWITCH_ON_COLOR : SWITCH_OFF_COLOR, SWITCH_SHAPE);
      float radius = SWITCH_HEIGHT / 2.0F - 1.0F;
      float knobX = on ? switchX + SWITCH_WIDTH - SWITCH_HEIGHT / 2.0F : switchX + SWITCH_HEIGHT / 2.0F;
      canvas.submitCircle(knobX, switchY + SWITCH_HEIGHT / 2.0F, radius, TEXT_COLOR);
    }
  }

  /**
   * Alle Tafeln untereinander: Farbpunkt, Name und Schalter zum Ein- und Ausblenden.
   * Klick auf den Namen wählt die Tafel, die unten eingestellt wird.
   */
  private final class PanelRow extends Row {

    private static final float LINE = 13.0F;

    private List<HudPanel> panels() {
      return HudEditorActivity.this.addon.lager().hudPanels();
    }

    void click(float mouseX, float mouseY, float x, float width) {
      List<HudPanel> panels = this.panels();
      int index = (int) ((mouseY - this.y) / LINE);
      if (index < 0 || index >= panels.size()) {
        return;
      }
      HudPanel clicked = panels.get(index);
      if (mouseX >= x + width - SWITCH_WIDTH - 4.0F) {
        clicked.setVisible(!clicked.isVisible());
      } else {
        HudEditorActivity.this.finishEditing();
        HudEditorActivity.this.panel = clicked;
      }
    }

    @Override
    float height() {
      return Math.max(1, this.panels().size()) * LINE;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      HudPanel current = HudEditorActivity.this.panel();
      float lineY = y;
      for (HudPanel entry : this.panels()) {
        boolean selected = entry == current;
        if (selected) {
          canvas.submitRelativeRoundedRect(x - 3.0F, lineY, width + 3.0F, LINE - 1.0F,
              0x40A855F7, BUTTON_SHAPE);
        }
        int dot = entry.isTitleColored() ? 0xFF000000 | entry.getTitleColor() : TEXT_COLOR;
        canvas.submitCircle(x + 3.0F, lineY + LINE / 2.0F - 0.5F, 2.5F, dot);
        String name = entry.getName();
        float maxWidth = width - SWITCH_WIDTH - 16.0F;
        while (canvas.getTextWidth(name) > maxWidth && name.length() > 2) {
          name = name.substring(0, name.length() - 2) + "…";
        }
        canvas.submitText(name, x + 10.0F, lineY + 3.0F,
            selected ? TEXT_COLOR : entry.isVisible() ? VALUE_COLOR : SUBTITLE_COLOR,
            TextRenderingOptions.SHADOW);
        boolean on = entry.isVisible();
        float switchX = x + width - SWITCH_WIDTH;
        float switchY = lineY + (LINE - 1.0F - SWITCH_HEIGHT) / 2.0F;
        canvas.submitRelativeRoundedRect(switchX, switchY, SWITCH_WIDTH, SWITCH_HEIGHT,
            on ? SWITCH_ON_COLOR : SWITCH_OFF_COLOR, SWITCH_SHAPE);
        float radius = SWITCH_HEIGHT / 2.0F - 1.0F;
        float knobX = on ? switchX + SWITCH_WIDTH - SWITCH_HEIGHT / 2.0F
            : switchX + SWITCH_HEIGHT / 2.0F;
        canvas.submitCircle(knobX, switchY + SWITCH_HEIGHT / 2.0F, radius, TEXT_COLOR);
        lineY += LINE;
      }
    }
  }

  /** Farbfelder für die Überschrift. Ein Klick wählt die Farbe und schaltet "farbig" an. */
  private final class ColorRow extends Row {

    private static final float SWATCH = 11.0F;
    private static final float GAP = 3.0F;
    /** Für andere Farben als die Tafel-Titelfarbe (z. B. CB-Schilder). */
    private final java.util.function.IntSupplier getter;
    private final java.util.function.IntConsumer setter;

    ColorRow() {
      this(null, null);
    }

    ColorRow(java.util.function.IntSupplier getter, java.util.function.IntConsumer setter) {
      this.getter = getter;
      this.setter = setter;
    }

    void click(float mouseX, float x) {
      int index = (int) ((mouseX - x) / (SWATCH + GAP));
      if (index >= 0 && index < HudPanel.TITLE_COLORS.length
          && mouseX - x - index * (SWATCH + GAP) <= SWATCH) {
        if (this.setter != null) {
          this.setter.accept(HudPanel.TITLE_COLORS[index]);
          return;
        }
        HudPanel current = HudEditorActivity.this.panel();
        current.setTitleColor(HudPanel.TITLE_COLORS[index]);
        current.setTitleColored(true);
      }
    }

    @Override
    float height() {
      return SWATCH + 3.0F;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      HudPanel current = HudEditorActivity.this.panel();
      boolean colored = this.getter != null || current.isTitleColored();
      for (int i = 0; i < HudPanel.TITLE_COLORS.length; i++) {
        int rgb = HudPanel.TITLE_COLORS[i];
        float swatchX = x + i * (SWATCH + GAP);
        boolean chosen = this.getter != null
            ? (this.getter.getAsInt() & 0xFFFFFF) == (rgb & 0xFFFFFF)
            : current.isTitleColored() && current.getTitleColor() == rgb;
        if (chosen) {
          canvas.submitRelativeRoundedRect(swatchX - 1.5F, y - 0.5F, SWATCH + 3.0F, SWATCH + 3.0F,
              TEXT_COLOR, BUTTON_SHAPE);
        }
        canvas.submitRelativeRoundedRect(swatchX, y + 1.0F, SWATCH, SWATCH,
            (colored ? 0xFF000000 : 0x60000000) | rgb, BUTTON_SHAPE);
      }
    }
  }

  /** Name der Tafel. Anklicken und tippen ändert ihn, Enter beendet. */
  private final class NameRow extends Row {

    @Override
    float height() {
      return BUTTON_PAIR_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      boolean editing = HudEditorActivity.this.editingName;
      float height = BUTTON_PAIR_HEIGHT - 2.0F;
      String label = I18n.translate("lagermod.editor.panelName") + ":";
      float textY = y + (height - canvas.getLineHeight()) / 2.0F + 1.0F;
      canvas.submitText(label, x, textY, TEXT_COLOR, TextRenderingOptions.SHADOW);
      float boxX = x + canvas.getTextWidth(label) + 6.0F;
      float boxWidth = x + width - boxX;
      canvas.submitRelativeRoundedRect(boxX, y, boxWidth, height,
          editing ? 0xFF3A3648 : RESET_BACKGROUND, BUTTON_SHAPE);
      String name = editing ? HudEditorActivity.this.nameDraft
          : HudEditorActivity.this.panel().getName();
      boolean blink = editing && (System.currentTimeMillis() / 500L) % 2L == 0L;
      String shown = name + (blink ? "_" : "");
      while (canvas.getTextWidth(shown) > boxWidth - 8.0F && shown.length() > 2) {
        shown = shown.substring(1);
      }
      if (editing && name.isEmpty()) {
        // Leeres Feld: grauer Hinweis, verschwindet beim Tippen
        canvas.submitText(I18n.translate("lagermod.editor.panelNameHint") + (blink ? "_" : ""),
            boxX + 4.0F, textY, SUBTITLE_COLOR, TextRenderingOptions.SHADOW);
      } else {
        canvas.submitText(shown, boxX + 4.0F, textY, editing ? TEXT_COLOR : VALUE_COLOR,
            TextRenderingOptions.SHADOW);
      }
      if (!editing) {
        String hint = "✎";
        canvas.submitText(hint, boxX + boxWidth - canvas.getTextWidth(hint) - 4.0F, textY,
            SUBTITLE_COLOR, TextRenderingOptions.SHADOW);
      }
    }
  }

  /** Nächstes Projekt für die Tafel wählen (Klick auf die Projekt-Zeile). */
  private void nextProject() {
    java.util.List<de.amando.lagermod.core.data.Project> projects =
        this.addon.lager().projects();
    if (projects.isEmpty()) {
      return;
    }
    de.amando.lagermod.core.data.Project current = this.addon.hud().projectFor(this.panel());
    int index = (projects.indexOf(current) + 1) % projects.size();
    this.panel().setProjectId(projects.get(index).getId());
    this.panel().setShowProject(true);
  }

  /** Zeigt das Projekt der Tafel. Ein Klick nimmt das nächste. */
  private final class ProjectRow extends Row {

    @Override
    float height() {
      return BUTTON_PAIR_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      de.amando.lagermod.core.data.Project project =
          HudEditorActivity.this.addon.hud().projectFor(HudEditorActivity.this.panel());
      float buttonHeight = BUTTON_PAIR_HEIGHT - 2.0F;
      canvas.submitRelativeRoundedRect(x, y, width, buttonHeight, RESET_BACKGROUND, BUTTON_SHAPE);
      String text = project == null ? I18n.translate("lagermod.editor.projectNone")
          : I18n.translate("lagermod.editor.projectPick", project.getName());
      while (canvas.getTextWidth(text) > width - 8.0F && text.length() > 2) {
        text = text.substring(0, text.length() - 2) + "…";
      }
      canvas.submitText(text, x + (width - canvas.getTextWidth(text)) / 2.0F,
          y + (buttonHeight - canvas.getLineHeight()) / 2.0F + 1.0F,
          project == null ? SUBTITLE_COLOR : TEXT_COLOR, TextRenderingOptions.SHADOW);
    }
  }

  /** OPSUCHT-Jobs als fertige Namen zum Anklicken. */
  private static final String[] JOB_NAMES_TOP = {"Miner", "Holzfäller", "Gräber"};
  private static final String[] JOB_NAMES_BOTTOM = {"Fischer", "Farmer"};

  /** Knöpfe mit fertigen Namen. Ein Klick setzt den Namen der Tafel. */
  private final class PresetRow extends Row {

    private static final float GAP = 4.0F;

    private final String[] names;

    PresetRow(String[] names) {
      this.names = names;
    }

    void click(float mouseX, float x, float width) {
      float buttonWidth = (width - GAP * (this.names.length - 1)) / this.names.length;
      int index = (int) ((mouseX - x) / (buttonWidth + GAP));
      if (index >= 0 && index < this.names.length
          && mouseX - x - index * (buttonWidth + GAP) <= buttonWidth) {
        HudEditorActivity.this.editingName = false;
        HudEditorActivity.this.nameDraft = "";
        HudEditorActivity.this.panel().setName(this.names[index]);
      }
    }

    @Override
    float height() {
      return BUTTON_PAIR_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      float buttonWidth = (width - GAP * (this.names.length - 1)) / this.names.length;
      float buttonHeight = BUTTON_PAIR_HEIGHT - 2.0F;
      String current = HudEditorActivity.this.panel().getName();
      for (int i = 0; i < this.names.length; i++) {
        String name = this.names[i];
        float buttonX = x + i * (buttonWidth + GAP);
        boolean chosen = name.equals(current);
        canvas.submitRelativeRoundedRect(buttonX, y, buttonWidth, buttonHeight,
            chosen ? 0xFF3A3648 : RESET_BACKGROUND, BUTTON_SHAPE);
        float textWidth = canvas.getTextWidth(name);
        canvas.submitText(name, buttonX + (buttonWidth - textWidth) / 2.0F,
            y + (buttonHeight - canvas.getLineHeight()) / 2.0F + 1.0F,
            chosen ? SLIDER_COLOR : TEXT_COLOR, TextRenderingOptions.SHADOW);
      }
    }
  }

  /** Zeigt die eingestellten Tasten (ändern in den Addon-Einstellungen). */
  private static final class KeysRow extends Row {

    private final LagerConfig config;

    KeysRow(LagerConfig config) {
      this.config = config;
    }

    @Override
    float height() {
      return SWITCH_ROW_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      String keys = I18n.translate("lagermod.editor.keys",
          keyName(this.config.openKey().get()), keyName(this.config.hudEditorKey().get()));
      canvas.submitText(keys, x, y + 2.0F, VALUE_COLOR, TextRenderingOptions.SHADOW);
    }

    private static String keyName(Key key) {
      return key == null || key == Key.NONE ? "-" : key.getName();
    }
  }

  /**
   * A short grey hint line.
   */
  private static final class HintRow extends Row {

    private final String key;

    HintRow(String key) {
      this.key = "lagermod.editor." + key;
    }

    @Override
    float height() {
      // Room for two lines, so a hint wider than the panel wraps instead of being cut off.
      return SWITCH_ROW_HEIGHT * 2.0F;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      String full = I18n.translate(this.key);
      String first = full;
      String second = "";
      while (canvas.getTextWidth(first) > width && first.lastIndexOf(' ') > 0) {
        int cut = first.lastIndexOf(' ');
        second = first.substring(cut + 1) + (second.isEmpty() ? "" : " " + second);
        first = first.substring(0, cut);
      }
      canvas.submitText(first, x, y + 2.0F, SUBTITLE_COLOR, TextRenderingOptions.SHADOW);
      if (!second.isEmpty()) {
        canvas.submitText(second, x, y + 2.0F + SWITCH_ROW_HEIGHT, SUBTITLE_COLOR,
            TextRenderingOptions.SHADOW);
      }
    }
  }

  /**
   * Two buttons side by side, for the corner quick choices of the position.
   */
  private static final class ButtonPairRow extends Row {

    private static final float GAP = 4.0F;

    private final Supplier<Component> leftLabel;
    private final Supplier<Component> rightLabel;
    private final Runnable leftAction;
    private final Runnable rightAction;

    ButtonPairRow(String leftKey, String rightKey, Runnable leftAction, Runnable rightAction) {
      this(() -> Component.translatable("lagermod.editor." + leftKey),
          () -> Component.translatable("lagermod.editor." + rightKey), leftAction, rightAction);
    }

    ButtonPairRow(Supplier<Component> leftLabel, Supplier<Component> rightLabel,
        Runnable leftAction, Runnable rightAction) {
      this.leftLabel = leftLabel;
      this.rightLabel = rightLabel;
      this.leftAction = leftAction;
      this.rightAction = rightAction;
    }

    void click(float mouseX, float x, float width) {
      float half = (width - GAP) / 2.0F;
      if (mouseX < x + half) {
        this.leftAction.run();
      } else if (mouseX >= x + half + GAP) {
        this.rightAction.run();
      }
    }

    @Override
    float height() {
      return BUTTON_PAIR_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      float half = (width - GAP) / 2.0F;
      float buttonHeight = BUTTON_PAIR_HEIGHT - 2.0F;
      this.button(canvas, this.leftLabel.get(), x, y, half, buttonHeight);
      this.button(canvas, this.rightLabel.get(), x + half + GAP, y, half, buttonHeight);
    }

    private void button(ScreenCanvas canvas, Component label, float x, float y, float width,
        float height) {
      canvas.submitRelativeRoundedRect(x, y, width, height, RESET_BACKGROUND, BUTTON_SHAPE);
      float textWidth = canvas.getTextWidth(label);
      canvas.submitComponent(label, x + (width - textWidth) / 2.0F,
          y + (height - canvas.getLineHeight()) / 2.0F + 1.0F, TEXT_COLOR,
          TextRenderingOptions.SHADOW);
    }
  }

  /**
   * Label on the left, slider in the middle, value on the right, like in the mockup.
   */
  private static final class SliderRow extends Row {

    private static final float VALUE_WIDTH = 26.0F;
    private static final float KNOB_RADIUS = 3.5F;
    private static final float LABEL_GAP = 8.0F;
    private static final float MIN_TRACK_WIDTH = 30.0F;

    private final Component label;
    private final int min;
    private final int max;
    private final String unit;
    private final Supplier<Integer> getter;
    private final Consumer<Integer> setter;

    SliderRow(
        String key,
        int min,
        int max,
        String unit,
        Supplier<Integer> getter,
        Consumer<Integer> setter
    ) {
      this.label = Component.empty()
          .append(Component.translatable("lagermod.editor." + key))
          .append(Component.text(":"));
      this.min = min;
      this.max = max;
      this.unit = unit;
      this.getter = getter;
      this.setter = setter;
    }

    /** Width of the label in the last frame; the track starts after it, so they never overlap. */
    private float labelWidth;

    private float trackX(float x, float width) {
      return x + Math.max(width * 0.48F, this.labelWidth + LABEL_GAP);
    }

    private float trackWidth(float x, float width) {
      return Math.max(MIN_TRACK_WIDTH, x + width - VALUE_WIDTH - 4.0F - this.trackX(x, width));
    }

    private int value() {
      Integer value = this.getter.get();
      return value == null ? this.min : Math.max(this.min, Math.min(this.max, value));
    }

    void setFromMouse(float mouseX, float x, float width) {
      float trackWidth = this.trackWidth(x, width);
      float fraction =
          Math.max(0.0F, Math.min(1.0F, (mouseX - this.trackX(x, width)) / trackWidth));
      int value = this.min + Math.round(fraction * (this.max - this.min));
      if (value != this.value()) {
        this.setter.accept(value);
      }
    }

    @Override
    float height() {
      return SLIDER_ROW_HEIGHT;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      int value = this.value();
      this.labelWidth = canvas.getTextWidth(this.label);
      canvas.submitComponent(this.label, x, y + 2.0F, TEXT_COLOR, TextRenderingOptions.SHADOW);
      String text = value + this.unit;
      canvas.submitText(text, x + width - canvas.getTextWidth(text), y + 2.0F, VALUE_COLOR,
          TextRenderingOptions.SHADOW);

      float trackX = this.trackX(x, width);
      float trackWidth = this.trackWidth(x, width);
      float trackY = y + SLIDER_ROW_HEIGHT / 2.0F - 1.0F;
      float fraction = (value - this.min) / (float) Math.max(1, this.max - this.min);
      canvas.submitRelativeRoundedRect(trackX, trackY, trackWidth, 2.0F, TRACK_COLOR,
          TRACK_SHAPE);
      if (fraction > 0.0F) {
        canvas.submitRelativeRoundedRect(trackX, trackY, trackWidth * fraction, 2.0F,
            SLIDER_COLOR, TRACK_SHAPE);
      }
      canvas.submitCircle(trackX + trackWidth * fraction, trackY + 1.0F, KNOB_RADIUS,
          SLIDER_COLOR);
    }
  }
}
