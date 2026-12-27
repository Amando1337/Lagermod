package de.amando.lagermod.laby.client.resources.texture;

import de.amando.lagermod.version.Compat;
import de.amando.lagermod.laby.client.resources.ResourceLocation;
import java.awt.image.BufferedImage;

/** Meldet Bilder bei Minecraft als Textur an und ab. */
public final class TextureRepository {

  public void register(ResourceLocation location, DynamicTexture texture) {
    BufferedImage image = texture.image().image();
    int width = image.getWidth();
    int height = image.getHeight();
    Compat.registerTexture(location.toMinecraft(), width, height,
        image.getRGB(0, 0, width, height, null, 0, width));
  }

  public void releaseTexture(ResourceLocation location) {
    Compat.releaseTexture(location.toMinecraft());
  }
}
