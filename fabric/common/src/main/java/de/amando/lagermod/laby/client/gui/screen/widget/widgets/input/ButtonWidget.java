package de.amando.lagermod.laby.client.gui.screen.widget.widgets.input;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.ComponentWidget;

/** Ein Knopf mit Text. */
public final class ButtonWidget extends ComponentWidget {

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
    style.background = 0xFF2A2835;
    style.radius = 4.0F;
    style.textColor = 0xFFE0E0EA;
    style.fontSize = 0.8F;
    style.textAlignX = Style.Align.CENTER;
    style.textAlignY = Style.Align.CENTER;
    return style;
  }
}
