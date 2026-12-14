package de.amando.lagermod.core.scan;

import de.amando.lagermod.core.data.ChestLocation;
import de.amando.lagermod.core.data.StorageChest;
import java.util.List;
import net.labymod.api.client.world.item.ItemStack;

/**
 * Was beim Scannen einer geöffneten Kiste gelesen wurde. Wird nur angezeigt und erst nach einem
 * Klick auf "Speichern" ins Lager übernommen.
 *
 * @param items    Inhalt, zusammengefasst pro Item
 * @param location Block der Kiste, falls bekannt
 * @param known    die schon eingetragene Kiste an dieser Stelle, oder null
 * @param slots     Anzahl Slots der Kiste
 * @param usedSlots belegte Slots
 */
public record ScanSession(List<ScannedStack> items, ChestLocation location, StorageChest known,
    int slots, int usedSlots, boolean ender, String block) {

  /**
   * @param itemId Minecraft-ID wie "minecraft:diamond"
   * @param name   Anzeigename wie im Spiel
   * @param amount Anzahl über alle Slots
   * @param icon   ein Stack zum Anzeigen
   * @param custom eigener Name vom Server
   * @param inShulker davon in Shulkerboxen
   */
  public record ScannedStack(String itemId, String name, int amount, ItemStack icon,
      boolean custom, int inShulker) {
  }

  public int totalAmount() {
    int total = 0;
    for (ScannedStack stack : this.items) {
      total += stack.amount();
    }
    return total;
  }
}
