package de.amando.lagermod.core.hud;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.LagerConfig;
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

    this.rows.add(new SectionRow("position", IconsMods.MOVE_WIDGET, COLOR_POSITION));
    this.rows.add(new SliderRow("positionX", 0, 100, "%",
        () -> Math.round(config.hudX().get() * 100.0F),
        value -> config.hudX().set(value / 100.0F)));
    this.rows.add(new SliderRow("positionY", 0, 100, "%",
        () -> Math.round(config.hudY().get() * 100.0F),
        value -> config.hudY().set(value / 100.0F)));
    this.rows.add(new ButtonPairRow("cornerTopLeft", "cornerTopRight",
        () -> hud.moveToCorner(false, false), () -> hud.moveToCorner(true, false)));
    this.rows.add(new ButtonPairRow("cornerBottomLeft", "cornerBottomRight",
        () -> hud.moveToCorner(false, true), () -> hud.moveToCorner(true, true)));
    this.rows.add(new HintRow("dragHint"));

    this.rows.add(new SectionRow("appearance", IconsCommon.EYE, COLOR_APPEARANCE));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.visible"),
        config.hudVisible()));
    this.rows.add(new SliderRow("size", 50, 200, "%",
        () -> config.hudScale().get(), value -> config.hudScale().set(value)));
    this.rows.add(new SliderRow("opacity", 0, 100, "%",
        () -> config.hudOpacity().get(), value -> config.hudOpacity().set(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.roundedCorners"),
        config.hudRounded()));
    this.rows.add(new SliderRow("cornerRadius", 1, 10, "",
        () -> config.hudRadius().get(), value -> config.hudRadius().set(value)));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showTitle"),
        config.hudShowTitle()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showIcons"),
        config.hudIcons()));

    this.rows.add(new SectionRow("content", IconsCommon.CHAT_BUBBLE, COLOR_CONTENT));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.onlyPinned"),
        config.hudOnlyPinned()));
    this.rows.add(new HintRow("pinHint"));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showLow"),
        config.hudShowLow()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.lowColors"),
        config.hudLowColors()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showStorageName"),
        config.hudShowStorageName()));
    this.rows.add(new SwitchRow(Component.translatable("lagermod.editor.showStacks"),
        config.hudShowStacks()));
    this.rows.add(new SliderRow("maxLines", 1, 30, "",
        () -> config.hudMaxLines().get(), value -> config.hudMaxLines().set(value)));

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
    this.rows.add(new KeysRow(config));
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
    // Vorschau des HUDs mit lila Rahmen, damit man es greifen kann
    LagerHud hud = this.addon.hud();
    hud.render(context, true);
    if (hud.wasRenderedRecently()) {
      MutableMouse mouse = context.mouse();
      boolean hover = this.draggingHud
          || hud.contains((float) mouse.getXDouble(), (float) mouse.getYDouble());
      canvas.submitRelativeOutlineRect(hud.screenX() - 1.0F, hud.screenY() - 1.0F,
          hud.screenWidth() + 2.0F, hud.screenHeight() + 2.0F, 1.0F,
          hover ? TEXT_COLOR : COLOR_POSITION, hover ? TEXT_COLOR : COLOR_POSITION);
    }
    float screenWidth = window().getScaledWidth();
    float screenHeight = window().getScaledHeight();

    // Die Tafel weicht dem HUD aus: liegt das HUD rechts, kommt die Tafel nach links
    if (!this.draggingHud && hud.wasRenderedRecently()) {
      this.panelLeft = hud.screenX() + hud.screenWidth() / 2.0F > screenWidth / 2.0F;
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
    canvas.submitComponent(SUBTITLE, titleX, this.panelY + 20.0F, SUBTITLE_COLOR,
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
    this.contentHeight += SECTION_BOTTOM;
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

    if (!this.isInsidePanel(x, y)) {
      LagerHud hud = this.addon.hud();
      if (hud.contains(x, y)) {
        this.draggingHud = true;
        this.dragOffsetX = x - hud.screenX();
        this.dragOffsetY = y - hud.screenY();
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
      this.addon.hud().moveTo(x - this.dragOffsetX, y - this.dragOffsetY);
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
    if (key == Key.ESCAPE || key == this.addon.configuration().hudEditorKey().get()) {
      this.close();
    }
    return true;
  }

  @Override
  public boolean charTyped(Key key, char character) {
    return true;
  }

  private boolean isInsidePanel(float x, float y) {
    return x >= this.panelX && x < this.panelX + PANEL_WIDTH
        && y >= this.panelY && y < this.panelY + this.panelHeight;
  }

  private void close() {
    window().displayScreenRaw(null);
  }

  private void save() {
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
    LagerConfig config = this.addon.configuration();
    config.hudVisible().reset();
    config.hudX().reset();
    config.hudY().reset();
    config.hudScale().reset();
    config.hudOpacity().reset();
    config.hudRounded().reset();
    config.hudRadius().reset();
    config.hudShowTitle().reset();
    config.hudIcons().reset();
    config.hudOnlyPinned().reset();
    config.hudShowStacks().reset();
    config.hudMaxLines().reset();
    config.hudEditorPanelX().reset();
    config.hudShowLow().reset();
    config.hudLowColors().reset();
    config.hudShowStorageName().reset();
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

  /** Zeigt die eingestellten Tasten (ändern in den Addon-Einstellungen). */
  private static final class KeysRow extends Row {

    private final LagerConfig config;

    KeysRow(LagerConfig config) {
      this.config = config;
    }

    @Override
    float height() {
      return SWITCH_ROW_HEIGHT * 2.0F;
    }

    @Override
    void render(ScreenCanvas canvas, float x, float y, float width) {
      String keys = I18n.translate("lagermod.editor.keys",
          keyName(this.config.openKey().get()), keyName(this.config.hudEditorKey().get()));
      canvas.submitText(keys, x, y + 2.0F, VALUE_COLOR, TextRenderingOptions.SHADOW);
      canvas.submitText(I18n.translate("lagermod.editor.keysHint"), x,
          y + 2.0F + SWITCH_ROW_HEIGHT, SUBTITLE_COLOR, TextRenderingOptions.SHADOW);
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

    private final Component leftLabel;
    private final Component rightLabel;
    private final Runnable leftAction;
    private final Runnable rightAction;

    ButtonPairRow(String leftKey, String rightKey, Runnable leftAction, Runnable rightAction) {
      this.leftLabel = Component.translatable("lagermod.editor." + leftKey);
      this.rightLabel = Component.translatable("lagermod.editor." + rightKey);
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
      this.button(canvas, this.leftLabel, x, y, half, buttonHeight);
      this.button(canvas, this.rightLabel, x + half + GAP, y, half, buttonHeight);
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
