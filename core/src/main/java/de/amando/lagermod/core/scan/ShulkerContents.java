package de.amando.lagermod.core.scan;

import java.util.ArrayList;
import java.util.List;
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.client.world.item.StoredContents;

/**
 * Liest den Inhalt einer Shulkerbox aus ihren Item-Daten (wie der Tooltip im Spiel).
 * Es wird nichts geöffnet oder geklickt.
 */
final class ShulkerContents {

  private ShulkerContents() {
  }

  static List<ItemStack> read(ItemStack stack) {
    List<ItemStack> result = new ArrayList<>();
    try {
      StoredContents contents = stack.getStoredContents();
      if (contents == null || contents.isEmpty() || contents.hidden()
          || contents.kind() != StoredContents.Kind.CONTAINER) {
        return result;
      }
      for (StoredContents.Entry entry : contents.items()) {
        ItemStack inner = entry == null ? null : entry.itemStack();
        if (inner != null && !inner.isAir() && inner.getSize() > 0) {
          result.add(inner);
        }
      }
    } catch (RuntimeException ignored) {
      // Ältere Version oder unbekannte Daten: Shulker zählt nur als Item
    }
    return result;
  }
}
