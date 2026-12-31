package de.amando.lagermod.laby.client.component.format;

/** Textfarbe. */
public record TextColor(int rgb) {

  public static TextColor color(int rgb) {
    return new TextColor(rgb & 0xFFFFFF);
  }
}
