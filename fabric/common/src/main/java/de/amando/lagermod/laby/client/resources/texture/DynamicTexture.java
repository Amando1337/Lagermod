package de.amando.lagermod.laby.client.resources.texture;

import de.amando.lagermod.laby.client.resources.ResourceLocation;

/** Ein Bild, das als Textur angemeldet werden soll. */
public record DynamicTexture(ResourceLocation location, GameImage image) {
}
