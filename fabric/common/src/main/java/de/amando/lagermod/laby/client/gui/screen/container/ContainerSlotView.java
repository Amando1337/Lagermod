package de.amando.lagermod.laby.client.gui.screen.container;

import de.amando.lagermod.laby.client.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Ein Platz in einem Kisten-Fenster, nur lesen. */
public record ContainerSlotView(Slot slot) {

  public boolean isPlayerInventory() {
    return this.slot.container instanceof Inventory;
  }

  public ItemStack itemStack() {
    return new ItemStack(this.slot.getItem());
  }
}
