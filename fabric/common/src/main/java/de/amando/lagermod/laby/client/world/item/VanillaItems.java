package de.amando.lagermod.laby.client.world.item;

import de.amando.lagermod.laby.client.resources.ResourceLocation;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

/** Alle Items des Spiels. */
public final class VanillaItems {

  public static final VanillaItem CHEST = new VanillaItem(Items.CHEST);

  private VanillaItems() {
  }

  public static List<VanillaItem> findItems(Predicate<VanillaItem> filter) {
    return BuiltInRegistries.ITEM.stream().map(VanillaItem::new).filter(filter).toList();
  }

  /** null, wenn es das Item nicht gibt. */
  public static VanillaItem findItem(ResourceLocation location) {
    Identifier id = location.toMinecraft();
    return id == null ? null
        : BuiltInRegistries.ITEM.getOptional(id).map(VanillaItem::new).orElse(null);
  }
}
