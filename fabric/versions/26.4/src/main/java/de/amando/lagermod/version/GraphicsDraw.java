package de.amando.lagermod.version;

import de.amando.lagermod.fabric.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

/** {@link Draw} für Minecraft 26.4. */
public final class GraphicsDraw implements Draw {

  private final GuiGraphicsExtractor graphics;

  public GraphicsDraw(GuiGraphicsExtractor graphics) {
    this.graphics = graphics;
  }

  @Override
  public void fill(int x1, int y1, int x2, int y2, int color) {
    this.graphics.fill(x1, y1, x2, y2, color);
  }

  @Override
  public void text(FormattedCharSequence text, int x, int y, int color, boolean shadow) {
    this.graphics.text(Minecraft.getInstance().font, text, x, y, color, shadow);
  }

  @Override
  public void enableScissor(int x1, int y1, int x2, int y2) {
    this.graphics.enableScissor(x1, y1, x2, y2);
  }

  @Override
  public void disableScissor() {
    this.graphics.disableScissor();
  }

  @Override
  public Matrix3x2fStack pose() {
    return this.graphics.pose();
  }

  @Override
  public void item(ItemStack stack, int x, int y) {
    this.graphics.item(stack, x, y);
  }

  @Override
  public void texture(Identifier texture, int x1, int y1, int x2, int y2) {
    this.graphics.blit(texture, x1, y1, x2, y2, 0.0F, 1.0F, 0.0F, 1.0F);
  }
}
