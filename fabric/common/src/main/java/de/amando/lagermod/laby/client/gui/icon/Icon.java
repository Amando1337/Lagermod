package de.amando.lagermod.laby.client.gui.icon;

import de.amando.lagermod.laby.client.resources.ResourceLocation;

/** Ein Symbol: ein kleines Muster aus Punkten oder eine Textur. */
public final class Icon {

  private final String[] pattern;
  private final ResourceLocation texture;
  private int width;
  private int height;

  private Icon(String[] pattern, ResourceLocation texture) {
    this.pattern = pattern;
    this.texture = texture;
  }

  /** Jedes Zeichen ein Punkt, '#' ist gefüllt. */
  public static Icon pattern(String... rows) {
    return new Icon(rows, null).resolution(rows[0].length(), rows.length);
  }

  public static Icon texture(ResourceLocation location) {
    return new Icon(null, location);
  }

  public Icon resolution(int width, int height) {
    this.width = width;
    this.height = height;
    return this;
  }

  public String[] pattern() {
    return this.pattern;
  }

  public ResourceLocation texture() {
    return this.texture;
  }

  public int width() {
    return this.width;
  }

  public int height() {
    return this.height;
  }
}
