package de.amando.lagermod.laby.client.world.item;

import de.amando.lagermod.laby.client.resources.ResourceLocation;

/** Baut Items zum Anzeigen. */
public final class ItemStackFactory {

  public ItemStack create(VanillaItem item) {
    return new ItemStack(new net.minecraft.world.item.ItemStack(item.item()));
  }

  /** Ein leeres Item, wenn es die ID nicht gibt. */
  public ItemStack create(String namespace, String path) {
    VanillaItem item = VanillaItems.findItem(ResourceLocation.create(namespace, path));
    return item == null ? new ItemStack(net.minecraft.world.item.ItemStack.EMPTY)
        : this.create(item);
  }
}
