package de.amando.lagermod.laby.client.resources.texture;

import java.awt.image.BufferedImage;

/** Ein Bild im Speicher. */
public record GameImage(BufferedImage image) {

  public static final Provider IMAGE_PROVIDER = GameImage::new;

  /** Macht aus einem Java-Bild ein {@link GameImage}. */
  public interface Provider {
    GameImage getImage(BufferedImage image);
  }
}
