package de.amando.lagermod.laby.event.client.world;

import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.world.item.ItemStack;
import java.util.List;

/** Ein Item-Tooltip wird gebaut. {@code getTooltipLines} nimmt zusätzliche Zeilen auf. */
public record ItemStackTooltipEvent(ItemStack itemStack, List<Component> getTooltipLines) {
}
