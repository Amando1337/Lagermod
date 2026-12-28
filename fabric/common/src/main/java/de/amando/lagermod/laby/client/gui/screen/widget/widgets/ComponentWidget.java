package de.amando.lagermod.laby.client.gui.screen.widget.widgets;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;

/** Eine Zeile Text. */
public class ComponentWidget extends Widget {

  private Component component;

  protected ComponentWidget(Component component) {
    this.component = component;
  }

  public static ComponentWidget component(Component component) {
    return new ComponentWidget(component);
  }

  public static ComponentWidget text(String text) {
    return new ComponentWidget(Component.text(text));
  }

  public void updateComponent(Component component) {
    this.component = component;
    this.markDirty();
  }

  @Override
  public String plainText() {
    return this.component.plain();
  }

  protected Component component() {
    return this.component;
  }

  boolean isRightAligned() {
    return this.style().right != null;
  }

  void limitRight(float limit) {
    this.width = Math.max(0.0F, Math.min(this.width, limit - this.x));
  }

  @Override
  protected float contentWidth() {
    return TextLine.width(this.component) * this.style().fontSize;
  }

  @Override
  protected float contentHeight(float innerWidth) {
    return TextLine.HEIGHT * this.style().fontSize;
  }

  @Override
  protected void renderContent(ScreenCanvas canvas, MutableMouse mouse, Style current) {
    TextLine.draw(canvas, this.component, current, this.x, this.y, this.width, this.height);
  }
}
