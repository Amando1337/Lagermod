package de.amando.lagermod.core.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Eine Kiste im Lager: Reihe, Nummer, Höhe und ihr Inhalt.
 * Koordinaten und Kategorie werden ab dem Kisten-Scan (Phase 3) gefüllt.
 */
public class StorageChest {

  private String id;
  private String row;
  private String number;
  private String position;
  private String name;
  private String category;
  private long lastChecked;
  private ChestLocation location;
  private List<StoredItem> items = new ArrayList<>();

  public StorageChest() {
  }

  public StorageChest(String row, String number, ChestPosition position) {
    this.id = UUID.randomUUID().toString();
    this.row = clean(row);
    this.number = clean(number);
    this.position = position.key();
    this.lastChecked = System.currentTimeMillis();
  }

  private static String clean(String value) {
    return value == null ? "" : value.trim();
  }

  /** Gson setzt fehlende Felder auf null: hier wieder gültig machen. */
  void repair() {
    if (this.id == null || this.id.isEmpty()) {
      this.id = UUID.randomUUID().toString();
    }
    this.row = clean(this.row);
    this.number = clean(this.number);
    if (this.position == null) {
      this.position = "";
    }
    if (this.items == null) {
      this.items = new ArrayList<>();
    }
    this.items.removeIf(item -> item == null || item.getName().isEmpty() || item.getAmount() <= 0);
  }

  public boolean isAt(String row, String number, ChestPosition position) {
    return this.row.equalsIgnoreCase(clean(row))
        && this.number.equalsIgnoreCase(clean(number))
        && this.getPosition() == position;
  }

  public StoredItem findItem(String name, String itemId, boolean custom) {
    for (StoredItem item : this.items) {
      if (item.sameItem(name, itemId, custom)) {
        return item;
      }
    }
    return null;
  }

  public boolean matchesSearch(String query) {
    String q = query.toLowerCase(Locale.ROOT);
    return this.row.toLowerCase(Locale.ROOT).contains(q)
        || this.number.toLowerCase(Locale.ROOT).contains(q)
        || this.getPosition().matches(q)
        || (this.name != null && this.name.toLowerCase(Locale.ROOT).contains(q))
        || (this.category != null && this.category.toLowerCase(Locale.ROOT).contains(q));
  }

  public void moveTo(String row, String number, ChestPosition position) {
    this.row = clean(row);
    this.number = clean(number);
    this.position = position.key();
  }

  public void setName(String name) {
    this.name = name == null || name.isBlank() ? null : name.trim();
  }

  public void setCategory(String category) {
    this.category = category == null || category.isBlank() ? null : category.trim();
  }

  public void setLocation(ChestLocation location) {
    this.location = location;
  }

  /** Alter der Daten in Tagen, seit die Kiste zuletzt geprüft wurde. */
  public long ageDays() {
    return Math.max(0, (System.currentTimeMillis() - this.lastChecked) / 86_400_000L);
  }

  public int totalAmount() {
    int total = 0;
    for (StoredItem item : this.items) {
      total = (int) Math.min(Integer.MAX_VALUE, (long) total + item.getAmount());
    }
    return total;
  }

  public void touch() {
    this.lastChecked = System.currentTimeMillis();
  }

  public String getId() {
    return this.id;
  }

  public String getRow() {
    return this.row;
  }

  public String getNumber() {
    return this.number;
  }

  public ChestPosition getPosition() {
    return ChestPosition.parse(this.position);
  }

  public String getName() {
    return this.name;
  }

  public String getCategory() {
    return this.category;
  }

  public long getLastChecked() {
    return this.lastChecked;
  }

  public ChestLocation getLocation() {
    return this.location;
  }

  public List<StoredItem> getItems() {
    return this.items;
  }
}
