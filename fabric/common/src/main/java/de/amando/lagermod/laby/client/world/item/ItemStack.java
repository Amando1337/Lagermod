package de.amando.lagermod.laby.client.world.item;

import de.amando.lagermod.version.Compat;
import de.amando.lagermod.laby.client.component.Component;
import java.util.List;

/** Ein Stapel Items. */
public record ItemStack(net.minecraft.world.item.ItemStack stack) {

  public boolean isAir() {
    return this.stack.isEmpty();
  }

  public int getSize() {
    return this.stack.getCount();
  }

  public Item getAsItem() {
    return new Item(this.stack.getItem());
  }

  public Component getDisplayName() {
    return Component.of(this.stack.getHoverName());
  }

  /** Inhalt einer Shulkerbox, oder null. */
  public StoredContents getStoredContents() {
    List<net.minecraft.world.item.ItemStack> contents = Compat.containerContents(this.stack);
    return contents.isEmpty() ? null : new StoredContents(contents.stream()
        .map(inner -> new StoredContents.Entry(new ItemStack(inner))).toList());
  }
}
