package de.amando.lagermod.laby.client.component.serializer.plain;

import de.amando.lagermod.laby.client.component.Component;

/** Macht aus einem Text eine einfache Zeichenkette. */
public final class PlainTextComponentSerializer {

  private static final PlainTextComponentSerializer INSTANCE = new PlainTextComponentSerializer();

  private PlainTextComponentSerializer() {
  }

  public static PlainTextComponentSerializer plainText() {
    return INSTANCE;
  }

  public String serialize(Component component) {
    return component.plain();
  }
}
