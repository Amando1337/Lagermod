package de.amando.lagermod.laby.client.component;

import de.amando.lagermod.laby.client.component.format.TextColor;
import de.amando.lagermod.laby.client.component.format.TextDecoration;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Ein Text mit Farbe. Jede Änderung liefert einen neuen Text. */
public class Component {

  protected final net.minecraft.network.chat.Component text;

  protected Component(net.minecraft.network.chat.Component text) {
    this.text = text;
  }

  public static Component of(net.minecraft.network.chat.Component text) {
    return text.getContents() instanceof TranslatableContents contents
        ? new TranslatableComponent(text, contents.getKey()) : new Component(text);
  }

  public static Component empty() {
    return new Component(net.minecraft.network.chat.Component.empty());
  }

  public static Component text(Object value) {
    return new Component(net.minecraft.network.chat.Component.literal(String.valueOf(value)));
  }

  public static Component text(String value, TextColor color) {
    return text(value).color(color);
  }

  public static Component translatable(String key, Object... arguments) {
    Object[] converted = new Object[arguments.length];
    for (int i = 0; i < arguments.length; i++) {
      converted[i] = arguments[i] instanceof Component component ? component.text : arguments[i];
    }
    return of(net.minecraft.network.chat.Component.translatable(key, converted));
  }

  public Component color(TextColor color) {
    MutableComponent copy = this.text.copy();
    return of(copy.withStyle(style -> style.withColor(color.rgb())));
  }

  public Component decorate(TextDecoration decoration) {
    MutableComponent copy = this.text.copy();
    return of(copy.withStyle(style -> decoration == TextDecoration.BOLD
        ? style.withBold(true) : style.withItalic(true)));
  }

  public Component append(Component other) {
    return of(this.text.copy().append(other.text));
  }

  public net.minecraft.network.chat.Component toMinecraft() {
    return this.text;
  }

  public String plain() {
    return this.text.getString();
  }
}
