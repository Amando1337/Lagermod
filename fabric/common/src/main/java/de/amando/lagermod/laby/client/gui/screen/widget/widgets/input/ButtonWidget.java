package de.amando.lagermod.laby.client.gui.screen.widget.widgets.input;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.RoundedData;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.ComponentWidget;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.TextLine;

/** Ein Knopf mit Text: dunkler Rand, helle Kante oben, unten dicker. */
public final class ButtonWidget extends ComponentWidget {

  private static final int EDGE = 0xFF04060B;
  private static final int LIGHT = 0xFF535763;
  private static final int BODY = 0xFF282D3C;
  private static final int LIGHT_HOVER = 0xFF6E7383;
  private static final int BODY_HOVER = 0xFF383F54;
  private static final RoundedData OUTSIDE = new RoundedData(4.0F, 0.0F, 0);
  private static final RoundedData INSIDE = new RoundedData(3.0F, 0.0F, 0);
  /** Kleiner wird die Schrift nicht, danach wird gekürzt. */
  private static final float SMALLEST_TEXT = 0.65F;

  private ButtonWidget(Component component, Runnable action) {
    super(component);
    this.setPressable(action);
  }

  public static ButtonWidget component(Component component, Runnable action) {
    return new ButtonWidget(component, action);
  }

  /** Ein Knopf sieht auch ohne eigene Regel wie einer aus, so wie in LabyMod. */
  @Override
  public Style baseStyle() {
    Style style = new Style();
    style.raised = true;
    style.background = 0xFF2A2835;
    style.radius = 4.0F;
    style.textColor = 0xFFE0E0EA;
    style.fontSize = 0.8F;
    style.textAlignX = Style.Align.CENTER;
    style.textAlignY = Style.Align.CENTER;
    return style;
  }

  @Override
  protected float contentWidth() {
    return this.style().raised ? TextLine.width(this.component()) : super.contentWidth();
  }

  @Override
  protected void renderBackground(ScreenCanvas canvas, Style current, boolean hover) {
    if (!current.raised) {
      super.renderBackground(canvas, current, hover);
      return;
    }
    canvas.submitRelativeRoundedRect(this.x, this.y, this.width, this.height, EDGE, OUTSIDE);
    canvas.submitRelativeRoundedRect(this.x + 1.0F, this.y + 1.0F, this.width - 2.0F,
        this.height - 4.0F, hover ? LIGHT_HOVER : LIGHT, INSIDE);
    canvas.submitRelativeRoundedRect(this.x + 1.0F, this.y + 2.0F, this.width - 2.0F,
        this.height - 5.0F, hover ? BODY_HOVER : BODY, INSIDE);
  }

  @Override
  protected void renderContent(ScreenCanvas canvas, MutableMouse mouse, Style current) {
    if (!current.raised) {
      super.renderContent(canvas, mouse, current);
      return;
    }
    // Volle Schriftgröße wie in LabyMod, auf schmalen Knöpfen so groß, wie es passt
    float room = this.width - 6.0F;
    float size = Math.max(SMALLEST_TEXT,
        Math.min(1.0F, room / Math.max(1.0F, TextLine.width(this.component()))));
    TextLine.draw(canvas, this.component(), current.withText(current.raisedTextColor, size),
        this.x, this.y + 2.0F, this.width, this.height - 4.0F);
  }
}
