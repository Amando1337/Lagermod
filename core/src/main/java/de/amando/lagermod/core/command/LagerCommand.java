package de.amando.lagermod.core.command;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ItemSummary;
import de.amando.lagermod.core.data.StackFormat;
import de.amando.lagermod.core.data.StockRow;
import de.amando.lagermod.core.data.StorageChest;
import de.amando.lagermod.core.scan.ScanController;
import de.amando.lagermod.core.ui.Labels;
import java.util.List;
import java.util.Objects;
import net.labymod.api.client.chat.command.Command;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextColor;
import net.labymod.api.client.entity.player.ClientPlayer;
import net.labymod.api.util.math.position.Position;

/**
 * {@code /lager} öffnet das Lagerfenster, {@code /lager <item>} zeigt im Chat, wo es liegt, und
 * startet den Wegweiser zur nächsten Kiste. {@code /lager stopp} beendet den Wegweiser.
 * Alles läuft nur lokal, nichts geht an den Server.
 */
public class LagerCommand extends Command {

  private static final TextColor ACCENT = TextColor.color(0xA855F7);
  private static final TextColor TEXT = TextColor.color(0xE0E0EA);
  private static final TextColor QUIET = TextColor.color(0xB4B4C4);
  private static final TextColor LOW = TextColor.color(0xE11D48);
  private static final int MAX_RESULTS = 5;

  private final LagerAddon addon;

  public LagerCommand(LagerAddon addon) {
    super("lager");
    this.addon = addon;
  }

  @Override
  public boolean execute(String prefix, String[] arguments) {
    if (arguments.length == 0) {
      this.addon.openLagerScreen();
      return true;
    }
    String query = String.join(" ", arguments).trim();
    if (query.equalsIgnoreCase("stopp") || query.equalsIgnoreCase("stop")) {
      this.addon.marker().stop();
      this.print(Component.translatable("lagermod.chat.marker_stopped").color(QUIET));
      return true;
    }
    this.lookup(query);
    return true;
  }

  private void lookup(String query) {
    List<ItemSummary> results = this.addon.lager().summaries(query);
    if (results.isEmpty()) {
      this.print(Component.translatable("lagermod.chat.not_found", Component.text(query))
          .color(LOW));
      return;
    }

    StockRow nearest = null;
    double nearestDistance = Double.MAX_VALUE;
    int shown = 0;
    for (ItemSummary summary : results) {
      if (shown++ >= MAX_RESULTS) {
        this.print(Component.translatable("lagermod.chat.more",
            Component.text(results.size() - MAX_RESULTS)).color(QUIET));
        break;
      }
      this.print(Component.translatable("lagermod.chat.item",
          Component.text(Labels.capitalize(summary.name())).color(ACCENT),
          Component.text(StackFormat.number(summary.total())),
          Component.text(StackFormat.stacks(summary.total()))).color(TEXT));
      for (StockRow place : summary.places()) {
        this.print(Component.translatable("lagermod.chat.place", Labels.chest(place.chest()),
            Component.text(StackFormat.number(place.item().getAmount()))).color(QUIET));
        double distance = this.distanceTo(place.chest());
        if (distance < nearestDistance) {
          nearestDistance = distance;
          nearest = place;
        }
      }
    }

    if (nearest != null && this.addon.marker().start(nearest.chest(), nearest.item().getName())) {
      this.print(Component.translatable("lagermod.chat.marker_started",
          Labels.chest(nearest.chest())).color(ACCENT));
    }
  }

  /** Entfernung zur Kiste, oder MAX_VALUE, wenn sie keine Position hat oder woanders liegt. */
  private double distanceTo(StorageChest chest) {
    ClientPlayer player = this.addon.labyAPI().minecraft().getClientPlayer();
    if (player == null || chest.getLocation() == null
        || !Objects.equals(chest.getLocation().getServer(), ScanController.currentServer())
        || !Objects.equals(chest.getLocation().getWorld(), ScanController.currentWorld())) {
      return Double.MAX_VALUE;
    }
    Position position = player.position();
    return chest.getLocation().distanceTo(position.getX(), position.getY(), position.getZ());
  }

  private void print(Component message) {
    this.addon.labyAPI().minecraft().chatExecutor().displayClientMessage(
        Component.text("[Lager] ", ACCENT).append(message));
  }
}
