package de.amando.lagermod.laby.client.gui.screen.state;

import de.amando.lagermod.fabric.Draw;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.gfx.pipeline.renderer.text.TextRenderingOptions;
import de.amando.lagermod.laby.client.gui.icon.Icon;
import de.amando.lagermod.laby.client.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;

/**
 * Zeichnet Rechtecke, Text und Items. Formen werden in echten Bildschirm-Pixeln gezeichnet, damit
 * runde Ecken auch bei großer GUI-Größe glatt aussehen.
 */
public final class ScreenCanvas {

  private final Draw draw;
  private final int pixel;

  public ScreenCanvas(Draw draw) {
    this.draw = draw;
    this.pixel = Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
  }

  private static Font font() {
    return Minecraft.getInstance().font;
  }

  // ----- Text -----

  public float getTextWidth(String text) {
    return font().width(text);
  }

  public float getTextWidth(Component text) {
    return font().width(text.toMinecraft());
  }

  public float getLineHeight() {
    return font().lineHeight;
  }

  public void submitText(String text, float x, float y, int color, TextRenderingOptions options) {
    this.text(net.minecraft.network.chat.Component.literal(text), x, y, 1.0F, color,
        options == TextRenderingOptions.SHADOW);
  }

  public void submitComponent(Component text, float x, float y, int color,
      TextRenderingOptions options) {
    this.text(text.toMinecraft(), x, y, 1.0F, color, options == TextRenderingOptions.SHADOW);
  }

  public void text(net.minecraft.network.chat.Component text, float x, float y, float size,
      int color, boolean shadow) {
    this.text(text.getVisualOrderText(), x, y, size, color, shadow);
  }

  public void text(FormattedCharSequence text, float x, float y, float size, int color,
      boolean shadow) {
    Matrix3x2fStack pose = this.draw.pose();
    pose.pushMatrix();
    // Auf ganze Bildschirm-Pixel setzen, sonst wird die Schrift unscharf
    pose.translate(this.snap(x), this.snap(y));
    pose.scale(size, size);
    this.draw.text(text, 0, 0, color, shadow);
    pose.popMatrix();
  }

  private float snap(float value) {
    return Math.round(value * this.pixel) / (float) this.pixel;
  }

  // ----- Formen -----

  public void submitRelativeRect(float x, float y, float width, float height, int color) {
    this.shape(x, y, width, height, 0.0F, color);
  }

  public void submitRelativeRoundedRect(float x, float y, float width, float height, int color,
      RoundedData shape) {
    float border = shape.borderThickness();
    if (border <= 0.0F) {
      this.shape(x, y, width, height, shape.radius(), color);
      return;
    }
    this.shape(x + border, y + border, width - border * 2.0F, height - border * 2.0F,
        Math.max(0.0F, shape.radius() - border), color);
    this.ring(x, y, width, height, shape.radius(), border, shape.borderColor());
  }

  public void submitRelativeOutlineRect(float x, float y, float width, float height,
      float thickness, int color, int secondColor) {
    this.ring(x, y, width, height, 0.0F, thickness, color);
  }

  public void submitCircle(float centerX, float centerY, float radius, int color) {
    this.shape(centerX - radius, centerY - radius, radius * 2.0F, radius * 2.0F, radius, color);
  }

  private void shape(float x, float y, float width, float height, float radius, int color) {
    int left = Math.round(x * this.pixel);
    int top = Math.round(y * this.pixel);
    int right = Math.round((x + width) * this.pixel);
    int bottom = Math.round((y + height) * this.pixel);
    if (right <= left || bottom <= top || (color >>> 24) == 0) {
      return;
    }
    float r = Math.min(radius * this.pixel, Math.min(right - left, bottom - top) / 2.0F);
    this.beginPixels();
    int rows = (int) Math.ceil(r);
    int start = 0;
    while (start < rows) {
      // Gleich breite Zeilen zusammen zeichnen
      int inset = inset(r, start);
      int end = start + 1;
      while (end < rows && inset(r, end) == inset) {
        end++;
      }
      this.draw.fill(left + inset, top + start, right - inset, top + end, color);
      this.draw.fill(left + inset, bottom - end, right - inset, bottom - start, color);
      start = end;
    }
    if (bottom - rows > top + rows) {
      this.draw.fill(left, top + rows, right, bottom - rows, color);
    }
    this.endPixels();
  }

  /** Nur der Rahmen, damit halb durchsichtige Farben sich nicht überlagern. */
  private void ring(float x, float y, float width, float height, float radius, float thickness,
      int color) {
    int left = Math.round(x * this.pixel);
    int top = Math.round(y * this.pixel);
    int right = Math.round((x + width) * this.pixel);
    int bottom = Math.round((y + height) * this.pixel);
    int line = Math.max(1, Math.round(thickness * this.pixel));
    if (right - left <= line * 2 || bottom - top <= line * 2) {
      return;
    }
    float r = Math.min(radius * this.pixel, Math.min(right - left, bottom - top) / 2.0F);
    float inner = Math.max(0.0F, r - line);
    int rows = Math.max(line, (int) Math.ceil(r));
    this.beginPixels();
    for (int row = 0; row < rows; row++) {
      int outside = inset(r, row);
      for (int y0 : new int[] {top + row, bottom - row - 1}) {
        if (row < line) {
          this.draw.fill(left + outside, y0, right - outside, y0 + 1, color);
        } else {
          int inside = Math.max(outside + 1, line + inset(inner, row - line));
          this.draw.fill(left + outside, y0, left + inside, y0 + 1, color);
          this.draw.fill(right - inside, y0, right - outside, y0 + 1, color);
        }
      }
    }
    if (bottom - rows > top + rows) {
      this.draw.fill(left, top + rows, left + line, bottom - rows, color);
      this.draw.fill(right - line, top + rows, right, bottom - rows, color);
    }
    this.endPixels();
  }

  /** So weit rückt eine Zeile an der runden Ecke ein. */
  private static int inset(float radius, int row) {
    float dy = radius - row - 0.5F;
    if (dy <= 0.0F) {
      return 0;
    }
    return Math.round(radius - (float) Math.sqrt(Math.max(0.0F, radius * radius - dy * dy)));
  }

  private void beginPixels() {
    this.draw.pose().pushMatrix();
    this.draw.pose().scale(1.0F / this.pixel, 1.0F / this.pixel);
  }

  private void endPixels() {
    this.draw.pose().popMatrix();
  }

  /** Eine gerade Linie, auch schräg. */
  public void line(float x1, float y1, float x2, float y2, float thickness, int color) {
    float length = (float) Math.hypot(x2 - x1, y2 - y1);
    if (length < 0.01F) {
      return;
    }
    Matrix3x2fStack pose = this.draw.pose();
    pose.pushMatrix();
    pose.translate(x1, y1);
    pose.rotate((float) Math.atan2(y2 - y1, x2 - x1));
    pose.scale(length, thickness);
    pose.translate(0.0F, -0.5F);
    this.draw.fill(0, 0, 1, 1, color);
    pose.popMatrix();
  }

  // ----- Bilder und Items -----

  public void submitIcon(Icon icon, float x, float y, float width, float height, boolean hover,
      int color) {
    if (icon.texture() != null) {
      this.draw.texture(icon.texture().toMinecraft(), Math.round(x), Math.round(y),
          Math.round(x + width), Math.round(y + height));
      return;
    }
    Matrix3x2fStack pose = this.draw.pose();
    float scale = Math.min(width / icon.width(), height / icon.height());
    pose.pushMatrix();
    pose.translate(x + (width - icon.width() * scale) / 2.0F,
        y + (height - icon.height() * scale) / 2.0F);
    pose.scale(scale, scale);
    String[] rows = icon.pattern();
    for (int row = 0; row < rows.length; row++) {
      int start = rows[row].indexOf('#');
      while (start >= 0) {
        int end = start;
        while (end < rows[row].length() && rows[row].charAt(end) == '#') {
          end++;
        }
        this.draw.fill(start, row, end, row + 1, color);
        start = rows[row].indexOf('#', end);
      }
    }
    pose.popMatrix();
  }

  public void submitItem(ItemStack stack, int x, int y) {
    this.item(stack, x, y, 16.0F);
  }

  public void item(ItemStack stack, float x, float y, float size) {
    Matrix3x2fStack pose = this.draw.pose();
    pose.pushMatrix();
    pose.translate(x, y);
    pose.scale(size / 16.0F, size / 16.0F);
    this.draw.item(stack.stack(), 0, 0);
    pose.popMatrix();
  }

  // ----- Ausschnitt -----

  public void pushClipShape(ClipShape shape) {
    this.draw.enableScissor((int) Math.floor(shape.x()), (int) Math.floor(shape.y()),
        (int) Math.ceil(shape.x() + shape.width()), (int) Math.ceil(shape.y() + shape.height()));
  }

  public void popClipShape() {
    this.draw.disableScissor();
  }
}
