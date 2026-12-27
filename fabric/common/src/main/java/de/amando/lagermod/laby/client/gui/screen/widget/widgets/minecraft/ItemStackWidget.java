package de.amando.lagermod.laby.client.gui.screen.widget.widgets.minecraft;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;
import de.amando.lagermod.laby.client.world.item.ItemStack;

/** Ein Item-Bild. */
public final class ItemStackWidget extends Widget {

  private final ItemStack stack;

  public ItemStackWidget(ItemStack stack) {
    this.stack = stack;
  }

  @Override
  protected float contentWidth() {
    return 16.0F;
  }

  @Override
  protected float contentHeight(float innerWidth) {
    return 16.0F;
  }

  @Override
  protected void renderContent(ScreenCanvas canvas, MutableMouse mouse, Style current) {
    if (this.stack != null && !this.stack.isAir()) {
      canvas.item(this.stack, this.x, this.y, Math.min(this.width, this.height));
    }
  }
}
