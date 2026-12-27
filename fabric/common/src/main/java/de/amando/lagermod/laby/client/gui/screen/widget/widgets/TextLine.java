package de.amando.lagermod.laby.client.gui.screen.widget.widgets;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;

/** Zeichnet Text in einen Kasten und kürzt ihn mit "…", wenn er nicht passt. */
public final class TextLine {

  public static final float HEIGHT = 8.0F;
  private static final String DOTS = "…";

  private TextLine() {
  }

  private static Font font() {
    return Minecraft.getInstance().font;
  }

  public static float width(Component text) {
    return font().width(text.toMinecraft());
  }

  public static void draw(ScreenCanvas canvas, Component text, Style style, float x, float y,
      float width, float height) {
    float size = style.fontSize;
    float left = x + style.paddingLeft;
    float inner = width - style.paddingLeft - style.paddingRight;
    net.minecraft.network.chat.Component shown = text.toMinecraft();
    float textWidth = font().width(shown) * size;
    if (textWidth > inner + 0.5F) {
      shown = shorten(shown, (int) (inner / size));
      textWidth = font().width(shown) * size;
    }
    float textX = switch (style.textAlignX) {
      case CENTER -> left + (inner - textWidth) / 2.0F;
      case END -> left + inner - textWidth;
      default -> left;
    };
    float textY = style.textAlignY == Style.Align.CENTER
        ? y + (height - HEIGHT * size) / 2.0F : y + style.paddingTop;
    canvas.text(shown, textX, textY, size, style.textColor, style.shadow);
  }

  private static net.minecraft.network.chat.Component shorten(
      net.minecraft.network.chat.Component text, int width) {
    int room = width - font().width(DOTS);
    MutableComponent result = net.minecraft.network.chat.Component.empty();
    if (room <= 0) {
      return result;
    }
    FormattedText cut = font().substrByWidth(text, room);
    cut.visit((style, part) -> {
      result.append(net.minecraft.network.chat.Component.literal(part).withStyle(style));
      return java.util.Optional.empty();
    }, net.minecraft.network.chat.Style.EMPTY);
    return result.append(DOTS);
  }
}
