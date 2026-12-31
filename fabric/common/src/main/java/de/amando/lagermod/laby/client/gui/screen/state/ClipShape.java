package de.amando.lagermod.laby.client.gui.screen.state;

/** Bereich, in dem gezeichnet werden darf. */
public record ClipShape(float x, float y, float width, float height) {

  public static ClipShape rect(float x, float y, float width, float height) {
    return new ClipShape(x, y, width, height);
  }
}
