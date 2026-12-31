package de.amando.lagermod.laby.util;

/** Eine Farbe mit Deckkraft. */
public record Color(int argb) {

  public static Color of(int argb) {
    return new Color(argb);
  }
}
