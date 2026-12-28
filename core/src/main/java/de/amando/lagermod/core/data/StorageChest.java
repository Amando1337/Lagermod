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
  /** Anzahl Slots der Kiste (27 oder 54) beim letzten Scan, 0 = unbekannt. */
  private int slots;
  /** Belegte Slots beim letzten Scan. */
  private int usedSlots;
  private List<StoredItem> items = new ArrayList<>();
  /** Art des Blocks beim Scan: Kiste, Fass, Shulkerbox, ... null = unbekannt. */
  private String blockType;
  /** CityBuild beim letzten Scan, z. B. "5". */
  private String cb;
  /** Schild an der Kiste steht schon (selbst abgehakt). */
  private boolean signDone;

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

  public String getBlockType() {
    return this.blockType;
  }

  public void setBlockType(String blockType) {
    if (blockType != null && !blockType.isBlank()) {
      this.blockType = blockType;
    }
  }

  public String getCb() {
    return this.cb;
  }

  public void setCb(String cb) {
    if (cb != null && !cb.isBlank()) {
      this.cb = cb.trim();
    }
  }

  public boolean isSignDone() {
    return this.signDone;
  }

  public void setSignDone(boolean signDone) {
    this.signDone = signDone;
  }

  public void setCategory(String category) {
    this.category = category == null || category.isBlank() ? null : category.trim();
  }

  public void setLocation(ChestLocation location) {
    this.location = location;
  }

  /** Merkt sich beim Scan, wie viele Slots die Kiste hat und wie viele belegt sind. */
  public void setSlots(int slots, int usedSlots) {
    this.slots = Math.max(0, slots);
    this.usedSlots = Math.max(0, Math.min(this.slots, usedSlots));
  }

  public int getSlots() {
    return this.slots;
  }

  /** Freie Slots, oder -1, wenn die Kiste noch nie gescannt wurde. */
  public int freeSlots() {
    return this.slots <= 0 ? -1 : this.slots - this.usedSlots;
  }

  public boolean isFull() {
    return this.slots > 0 && this.freeSlots() == 0;
  }

  /** Fast voll: höchstens 3 Slots frei. */
  public boolean isNearlyFull() {
    return this.slots > 0 && this.freeSlots() > 0 && this.freeSlots() <= 3;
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
