package de.amando.lagermod.core.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Alle Änderungen am Lager laufen hier durch. Wird nur aus dem Spiel-Thread benutzt.
 * Nach jeder Änderung wird gespeichert und die Revision erhöht (für HUD und Fenster).
 */
public final class LagerService {

  private final LagerRepository repository;
  private final Function<String, String> itemIdResolver;
  private LagerStore store;
  private long revision;

  /**
   * @param itemIdResolver macht aus einem Freitext-Namen eine Minecraft-ID wie
   *                       "minecraft:diamond", oder null, wenn unbekannt
   */
  public LagerService(LagerRepository repository, Function<String, String> itemIdResolver) {
    this.repository = repository;
    this.itemIdResolver = itemIdResolver;
  }

  public void load() {
    this.store = this.repository.load();
    this.revision++;
  }

  public long revision() {
    return this.revision;
  }

  public Storage activeStorage() {
    return this.store.getActiveStorage();
  }

  public ChangeResult add(String name, int amount, String row, String number,
      ChestPosition position) {
    String cleanName = StoredItem.normalizeName(name);
    if (cleanName.isEmpty()) {
      return ChangeResult.of(ChangeResult.Type.INVALID_NAME);
    }
    if (amount <= 0) {
      return ChangeResult.of(ChangeResult.Type.INVALID_AMOUNT);
    }

    Storage storage = this.activeStorage();
    StorageChest chest = storage.findChest(row, number, position);
    if (chest == null) {
      chest = new StorageChest(row, number, position);
      storage.getChests().add(chest);
    }

    String itemId = this.resolveId(cleanName);
    StoredItem item = chest.findItem(cleanName, itemId);
    if (item == null) {
      chest.getItems().add(new StoredItem(cleanName, itemId, amount));
    } else {
      // Schutz vor Überlauf bei absurden Eingaben
      item.setAmount((int) Math.min(Integer.MAX_VALUE, (long) item.getAmount() + amount));
      if (item.getItemId() == null) {
        item.setItemId(itemId);
      }
    }
    chest.touch();
    this.changed();
    return new ChangeResult(ChangeResult.Type.ADDED, amount, chest);
  }

  public ChangeResult remove(String name, int amount, String row, String number,
      ChestPosition position) {
    String cleanName = StoredItem.normalizeName(name);
    if (cleanName.isEmpty()) {
      return ChangeResult.of(ChangeResult.Type.INVALID_NAME);
    }
    if (amount <= 0) {
      return ChangeResult.of(ChangeResult.Type.INVALID_AMOUNT);
    }

    Storage storage = this.activeStorage();
    String itemId = this.resolveId(cleanName);
    StorageChest chest = storage.findChest(row, number, position);
    if (chest == null) {
      return new ChangeResult(ChangeResult.Type.CHEST_NOT_FOUND, 0,
          this.findChestWith(storage, cleanName, itemId));
    }

    StoredItem item = chest.findItem(cleanName, itemId);
    if (item == null) {
      return new ChangeResult(ChangeResult.Type.ITEM_NOT_IN_CHEST, 0,
          this.findChestWith(storage, cleanName, itemId));
    }
    if (amount > item.getAmount()) {
      return new ChangeResult(ChangeResult.Type.NOT_ENOUGH, item.getAmount(), chest);
    }

    item.setAmount(item.getAmount() - amount);
    if (item.getAmount() <= 0) {
      chest.getItems().remove(item);
    }
    if (chest.getItems().isEmpty() && chest.getName() == null && chest.getLocation() == null) {
      storage.getChests().remove(chest);
    }
    chest.touch();
    this.changed();
    return new ChangeResult(ChangeResult.Type.REMOVED, amount, chest);
  }

  /** Alle Item-Zeilen des aktiven Lagers, gefiltert und sortiert. */
  public List<StockRow> rows(String query) {
    String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    List<StockRow> rows = new ArrayList<>();
    for (StorageChest chest : this.activeStorage().getChests()) {
      boolean chestMatches = !q.isEmpty() && chest.matchesSearch(q);
      for (StoredItem item : chest.getItems()) {
        if (item.getAmount() <= 0) {
          continue;
        }
        if (q.isEmpty() || chestMatches || this.itemMatches(item, q)) {
          rows.add(new StockRow(chest, item));
        }
      }
    }
    rows.sort(Comparator
        .comparing((StockRow row) -> row.item().getName())
        .thenComparing(row -> row.chest().getRow(), String.CASE_INSENSITIVE_ORDER)
        .thenComparing(row -> row.chest().getNumber(), String.CASE_INSENSITIVE_ORDER)
        .thenComparing(row -> row.chest().getPosition()));
    return rows;
  }

  /** Gesamtanzahl pro Item über alle Kisten des aktiven Lagers (Anzeigename → Anzahl). */
  public Map<String, Integer> totals() {
    Map<String, Integer> byKey = new LinkedHashMap<>();
    Map<String, String> names = new LinkedHashMap<>();
    for (StorageChest chest : this.activeStorage().getChests()) {
      for (StoredItem item : chest.getItems()) {
        if (item.getAmount() <= 0) {
          continue;
        }
        byKey.merge(item.totalKey(), item.getAmount(),
            (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
        names.putIfAbsent(item.totalKey(), item.getName());
      }
    }
    Map<String, Integer> totals = new LinkedHashMap<>();
    names.entrySet().stream()
        .sorted(Map.Entry.comparingByValue())
        .forEach(entry -> totals.merge(entry.getValue(), byKey.get(entry.getKey()), Integer::sum));
    return totals;
  }

  public int itemRowCount() {
    int count = 0;
    for (StorageChest chest : this.activeStorage().getChests()) {
      count += chest.getItems().size();
    }
    return count;
  }

  public void flush() {
    this.repository.flush();
  }

  private boolean itemMatches(StoredItem item, String query) {
    return item.getName().contains(query)
        || (item.getItemId() != null && item.getItemId().contains(query));
  }

  private StorageChest findChestWith(Storage storage, String name, String itemId) {
    for (StorageChest chest : storage.getChests()) {
      if (chest.findItem(name, itemId) != null) {
        return chest;
      }
    }
    return null;
  }

  private String resolveId(String name) {
    try {
      return this.itemIdResolver.apply(name);
    } catch (RuntimeException e) {
      return null;
    }
  }

  private void changed() {
    this.revision++;
    this.repository.saveAsync(this.store);
  }
}
