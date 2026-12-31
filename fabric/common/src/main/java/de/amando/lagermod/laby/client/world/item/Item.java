package de.amando.lagermod.laby.client.world.item;

import de.amando.lagermod.laby.client.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;

/** Eine Item-Art. */
public record Item(net.minecraft.world.item.Item item) {

  public ResourceLocation getIdentifier() {
    return ResourceLocation.of(BuiltInRegistries.ITEM.getKey(this.item));
  }
}
