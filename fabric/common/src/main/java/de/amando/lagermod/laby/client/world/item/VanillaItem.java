package de.amando.lagermod.laby.client.world.item;

import de.amando.lagermod.laby.client.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Ein Item aus der Liste des Spiels. */
public record VanillaItem(Item item) {

  public ResourceLocation identifier() {
    return ResourceLocation.of(BuiltInRegistries.ITEM.getKey(this.item));
  }

  public boolean isAvailable() {
    return true;
  }
}
