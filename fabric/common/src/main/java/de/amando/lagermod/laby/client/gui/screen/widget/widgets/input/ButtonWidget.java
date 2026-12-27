package de.amando.lagermod.laby.client.gui.screen.widget.widgets.input;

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
}
