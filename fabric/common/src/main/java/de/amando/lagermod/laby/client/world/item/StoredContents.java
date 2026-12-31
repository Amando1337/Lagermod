package de.amando.lagermod.laby.client.world.item;

import java.util.List;

/** Was in einem Item steckt, z. B. in einer Shulkerbox. */
public record StoredContents(List<Entry> items) {

  /** Art des Behälters. */
  public enum Kind {
    CONTAINER,
    BUNDLE
  }

  /** Ein belegter Platz. */
  public record Entry(ItemStack itemStack) {
  }

  public boolean isEmpty() {
    return this.items.isEmpty();
  }

  public boolean hidden() {
    return false;
  }

  public Kind kind() {
    return Kind.CONTAINER;
  }
}
