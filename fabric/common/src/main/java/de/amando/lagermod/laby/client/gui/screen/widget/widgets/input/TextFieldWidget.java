package de.amando.lagermod.laby.client.gui.screen.widget.widgets.input;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.version.Keys;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.gfx.pipeline.renderer.text.TextRenderingOptions;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.ClipShape;
import de.amando.lagermod.laby.client.gui.screen.state.RoundedData;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.TextLine;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/** Ein Eingabefeld. */
public final class TextFieldWidget extends Widget {

  private static final int MAX_LENGTH = 256;
  private static final int EDGE = 0xFF04060B;
  private static final int SIDE = 0xFF292639;
  private static final int TOP = 0xFF1F1F2B;
  private static final int SHADE = 0xFF120F1A;
  private static final int BOTTOM = 0xFF363445;
  private static final int BODY = 0xFF1E192C;

  private Component placeholder = Component.empty();
  private String text = "";
  private int cursor;
  private boolean allSelected;
  private boolean focused;
  private float scroll;
  private Consumer<String> listener;

  public void placeholder(Component placeholder) {
    this.placeholder = placeholder;
  }

  public void setText(String text) {
    this.text = text == null ? "" : text;
    this.cursor = this.text.length();
    this.allSelected = false;
  }

  public String getText() {
    return this.text;
  }

  public void updateListener(Consumer<String> listener) {
    this.listener = listener;
  }

  public void setFocused(boolean focused) {
    this.focused = focused;
    this.allSelected = false;
  }

  @Override
  public boolean isPressable() {
    return true;
  }

  private void change(String text, int cursor) {
    this.text = text;
    this.cursor = cursor;
    this.allSelected = false;
    if (this.listener != null) {
      this.listener.accept(text);
    }
  }

  public void insert(String input) {
    String clean = input.replaceAll("[\\p{Cntrl}§]", "");
    if (clean.isEmpty()) {
      return;
    }
    String base = this.allSelected ? "" : this.text;
    int at = this.allSelected ? 0 : this.cursor;
    if (base.length() + clean.length() > MAX_LENGTH) {
      return;
    }
    this.change(base.substring(0, at) + clean + base.substring(at), at + clean.length());
  }

  public boolean key(int code, boolean control) {
    if (control && code == Keys.A) {
      this.allSelected = !this.text.isEmpty();
    } else if (control && (code == Keys.C || code == Keys.X)) {
      if (!this.text.isEmpty()) {
        Minecraft.getInstance().keyboardHandler.setClipboard(this.text);
        if (code == Keys.X) {
          this.change("", 0);
        }
      }
    } else if (control && code == Keys.V) {
      this.insert(Minecraft.getInstance().keyboardHandler.getClipboard());
    } else if (code == Keys.BACKSPACE || code == Keys.DELETE) {
      this.delete(code == Keys.BACKSPACE);
    } else if (code == Keys.LEFT) {
      this.moveTo(this.cursor - 1);
    } else if (code == Keys.RIGHT) {
      this.moveTo(this.cursor + 1);
    } else if (code == Keys.HOME) {
      this.moveTo(0);
    } else if (code == Keys.END) {
      this.moveTo(this.text.length());
    } else {
      return false;
    }
    return true;
  }

  private void moveTo(int position) {
    this.cursor = Math.max(0, Math.min(this.text.length(), position));
    this.allSelected = false;
  }

  private void delete(boolean before) {
    if (this.allSelected) {
      this.change("", 0);
      return;
    }
    int start = before ? this.cursor - 1 : this.cursor;
    if (start >= 0 && start < this.text.length()) {
      this.change(this.text.substring(0, start) + this.text.substring(start + 1), start);
    }
  }

  /** Setzt den Strich an die angeklickte Stelle. */
  public void clickAt(float mouseX) {
    float target = (mouseX - this.textLeft()) / this.style().fontSize;
    int best = 0;
    while (best < this.text.length()
        && width(this.text.substring(0, best + 1)) <= target + 2.0F) {
      best++;
    }
    this.moveTo(best);
  }

  private static float width(String text) {
    return Minecraft.getInstance().font.width(text);
  }

  private float textLeft() {
    Style style = this.style();
    float inner = this.width - style.paddingLeft - style.paddingRight;
    float textWidth = width(this.text) * style.fontSize;
    float left = this.x + style.paddingLeft;
    if (textWidth <= inner) {
      this.scroll = 0.0F;
      return style.textAlignX == Style.Align.CENTER ? left + (inner - textWidth) / 2.0F : left;
    }
    // Langer Text: so verschieben, dass der Strich sichtbar bleibt
    float cursorX = width(this.text.substring(0, this.cursor)) * style.fontSize;
    this.scroll = Math.max(cursorX - inner + 1.0F, Math.min(this.scroll, cursorX));
    this.scroll = Math.max(0.0F, Math.min(this.scroll, textWidth - inner + 1.0F));
    return left - this.scroll;
  }

  @Override
  protected float contentWidth() {
    return 100.0F;
  }

  @Override
  protected float contentHeight(float innerWidth) {
    return 14.0F;
  }

  /** Vertieftes Feld: dunkler Rand, oben Schatten, unten helle Kante. */
  @Override
  protected void renderBackground(ScreenCanvas canvas, Style current, boolean hover) {
    RoundedData flat = new RoundedData(3.0F, 0.0F, 0);
    canvas.submitRelativeRoundedRect(this.x, this.y, this.width, this.height,
        this.focused ? current.cursorColor : EDGE, new RoundedData(4.0F, 0.0F, 0));
    float left = this.x + 1.0F;
    float inner = this.width - 2.0F;
    float tall = this.height - 2.0F;
    canvas.submitRelativeRoundedRect(left, this.y + 1.0F, inner, tall, BOTTOM, flat);
    canvas.submitRelativeRoundedRect(left, this.y + 1.0F, inner, tall - 1.0F, SIDE, flat);
    canvas.submitRelativeRoundedRect(left, this.y + 1.0F, inner, 4.0F, TOP,
        new RoundedData(2.0F, 0.0F, 0));
    canvas.submitRelativeRoundedRect(left + 1.0F, this.y + 2.0F, inner - 2.0F, tall - 2.0F,
        SHADE, new RoundedData(2.0F, 0.0F, 0));
    canvas.submitRelativeRoundedRect(left + 1.0F, this.y + 3.0F, inner - 2.0F, tall - 3.0F,
        BODY, new RoundedData(2.0F, 0.0F, 0));
  }

  @Override
  protected void renderContent(ScreenCanvas canvas, MutableMouse mouse, Style current) {
    float size = current.fontSize;
    float textY = this.y + (this.height - TextLine.HEIGHT * size) / 2.0F;
    if (this.text.isEmpty() && !this.focused) {
      Style hint = current.withTextColor(current.placeholderColor);
      TextLine.draw(canvas, this.placeholder, hint, this.x, this.y, this.width, this.height);
      return;
    }
    float left = this.textLeft();
    canvas.pushClipShape(ClipShape.rect(this.x + 2.0F, this.y, this.width - 4.0F, this.height));
    if (this.allSelected) {
      canvas.submitRelativeRect(left, textY - 1.0F, width(this.text) * size,
          TextLine.HEIGHT * size + 2.0F, 0x80A855F7);
    }
    canvas.text(Component.text(this.text).toMinecraft(), left, textY, size, current.textColor,
        false);
    if (this.focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
      canvas.submitRelativeRect(left + width(this.text.substring(0, this.cursor)) * size,
          textY - 1.0F, 0.75F, TextLine.HEIGHT * size + 2.0F, current.cursorColor);
    }
    canvas.popClipShape();
  }
}
