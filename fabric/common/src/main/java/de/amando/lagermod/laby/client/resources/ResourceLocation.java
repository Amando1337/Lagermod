package de.amando.lagermod.laby.client.resources;

import net.minecraft.resources.Identifier;

/** Eine ID wie "minecraft:diamond". */
public record ResourceLocation(String getNamespace, String getPath) {

  public static ResourceLocation create(String namespace, String path) {
    return new ResourceLocation(namespace, path);
  }

  public static ResourceLocation of(Identifier id) {
    return id == null ? null : new ResourceLocation(id.getNamespace(), id.getPath());
  }

  /** null, wenn die ID ungültige Zeichen hat. */
  public Identifier toMinecraft() {
    return Identifier.tryBuild(this.getNamespace, this.getPath);
  }
}
