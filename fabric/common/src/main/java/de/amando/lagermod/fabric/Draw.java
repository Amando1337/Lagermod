package de.amando.lagermod.fabric;

import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

/** Zeichnen auf dem Bildschirm, für jede Minecraft-Version gleich. */
public interface Draw {

  void fill(int x1, int y1, int x2, int y2, int color);

  void text(FormattedCharSequence text, int x, int y, int color, boolean shadow);

  void enableScissor(int x1, int y1, int x2, int y2);

  void disableScissor();

  Matrix3x2fStack pose();

  void item(ItemStack stack, int x, int y);

  /** Ein ganzes Bild in diesen Bereich zeichnen. */
  void texture(Identifier texture, int x1, int y1, int x2, int y2);
}
