package de.amando.lagermod.core.listener;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ItemSummary;
import de.amando.lagermod.core.data.LagerService;
import de.amando.lagermod.core.data.StackFormat;
import de.amando.lagermod.core.item.ItemNames;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextColor;
import net.labymod.api.client.resources.ResourceLocation;
import net.labymod.api.client.world.item.Item;
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.world.ItemStackTooltipEvent;

/**
 * Zeigt im Item-Tooltip, wie viel davon im Lager liegt, z. B. "Im Lager: 1.234× in 3 Kisten".
 * Reine Anzeige.
 */
public class LagerTooltipListener {

  private static final TextColor ACCENT = TextColor.color(0xA855F7);
  private static final TextColor QUIET = TextColor.color(0xB4B4C4);

  private final LagerAddon addon;
  private final Map<String, ItemSummary> byKey = new HashMap<>();
  private long cachedRevision = -1;

  public LagerTooltipListener(LagerAddon addon) {
    this.addon = addon;
  }

  @Subscribe
  public void onTooltip(ItemStackTooltipEvent event) {
    if (!this.addon.configuration().enabled().get()
        || !this.addon.configuration().tooltipInfo().get() || this.addon.lager() == null) {
      return;
    }
    ItemStack stack = event.itemStack();
    if (stack == null || stack.isAir()) {
      return;
    }
    try {
      ItemSummary summary = this.find(stack);
      if (summary == null || summary.total() <= 0) {
        return;
      }
      List<Component> lines = event.getTooltipLines();
      Component line = Component.translatable("lagermod.tooltip.stock",
          Component.text(StackFormat.number(summary.total())).color(ACCENT),
          Component.text(summary.places().size())).color(QUIET);
      if (!summary.places().isEmpty()) {
        line = line.append(Component.text(" · ").color(QUIET))
            .append(de.amando.lagermod.core.ui.Labels.location(summary.places().get(0).chest())
                .color(QUIET));
      }
      lines.add(line);
    } catch (RuntimeException ignored) {
      // Tooltip ohne Lager-Info, nie das Spiel stören
    }
  }

  private ItemSummary find(ItemStack stack) {
    LagerService lager = this.addon.lager();
    if (lager.revision() != this.cachedRevision) {
      this.byKey.clear();
      for (ItemSummary summary : lager.summaries("")) {
        this.byKey.put(summary.key(), summary);
      }
      this.cachedRevision = lager.revision();
    }
    Item item = stack.getAsItem();
    ResourceLocation id = item == null ? null : item.getIdentifier();
    if (id == null) {
      return null;
    }
    String itemId = id.getNamespace() + ":" + id.getPath();
    boolean custom = ItemNames.hasCustomName(stack);
    String key = LagerService.scanKey(itemId, ItemNames.readableName(stack), custom);
    return this.byKey.get(key);
  }
}
