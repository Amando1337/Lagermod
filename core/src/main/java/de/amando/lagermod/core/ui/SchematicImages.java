package de.amando.lagermod.core.ui;

import de.amando.lagermod.core.schematic.SchematicLibrary;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import net.labymod.api.Laby;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.client.resources.ResourceLocation;
import net.labymod.api.client.resources.texture.DynamicTexture;
import net.labymod.api.client.resources.texture.GameImage;

/** Lädt die Vorschaubilder der Schematics als Textur (nur einmal pro Datei und Stand). */
final class SchematicImages {

  private static final int MAX_WIDTH = 480;
  private static final Map<String, Entry> CACHE = new HashMap<>();
  private static int counter;

  private SchematicImages() {
  }

  /** Icon für das Bild, oder null, wenn es keins gibt oder es nicht lesbar ist. */
  static Icon icon(Path image) {
    if (image == null) {
      return null;
    }
    String key = image.toAbsolutePath().toString();
    long modified = SchematicLibrary.modified(image);
    Entry cached = CACHE.get(key);
    if (cached != null && cached.modified == modified) {
      return cached.icon;
    }
    Icon icon = null;
    try {
      BufferedImage read = ImageIO.read(image.toFile());
      if (read != null) {
        BufferedImage small = scale(read);
        GameImage gameImage = GameImage.IMAGE_PROVIDER.getImage(small);
        ResourceLocation location = ResourceLocation.create("kistenlagermod",
            "schematic/image_" + (counter++) + "_"
                + Integer.toHexString(key.hashCode()).toLowerCase(Locale.ROOT));
        DynamicTexture texture = new DynamicTexture(location, gameImage);
        Laby.references().textureRepository().register(location, texture);
        icon = Icon.texture(location).resolution(small.getWidth(), small.getHeight());
        if (cached != null && cached.location != null) {
          try {
            Laby.references().textureRepository().releaseTexture(cached.location);
          } catch (RuntimeException ignored) {
            // alte Textur bleibt dann eben im Speicher
          }
        }
        CACHE.put(key, new Entry(modified, icon, location));
        return icon;
      }
    } catch (Exception | LinkageError ignored) {
      // Bild kaputt oder Format unbekannt: ohne Bild anzeigen
    }
    CACHE.put(key, new Entry(modified, null, null));
    return icon;
  }

  private static BufferedImage scale(BufferedImage source) {
    int width = source.getWidth();
    int height = source.getHeight();
    if (width <= MAX_WIDTH && source.getType() == BufferedImage.TYPE_INT_ARGB) {
      return source;
    }
    int targetWidth = Math.min(width, MAX_WIDTH);
    int targetHeight = Math.max(1, Math.round(height * (targetWidth / (float) width)));
    BufferedImage result = new BufferedImage(targetWidth, targetHeight,
        BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = result.createGraphics();
    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
    graphics.dispose();
    return result;
  }

  private record Entry(long modified, Icon icon, ResourceLocation location) {
  }
}
