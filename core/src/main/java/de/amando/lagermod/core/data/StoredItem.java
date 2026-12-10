package de.amando.lagermod.core.data;

import java.util.Locale;

/**
 * Ein Item in einer Kiste.
 */
public class StoredItem {

  /** Freitext-Name, wie eingegeben (klein geschrieben, getrimmt). */
  private String name;
  /** Echte Minecraft-ID wie "minecraft:diamond", falls bekannt. */
  private String itemId;
  private int amount;

  public StoredItem() {
  }

  public StoredItem(String name, String itemId, int amount) {
    this.name = normalizeName(name);
    this.itemId = itemId;
    this.amount = amount;
  }

  public static String normalizeName(String input) {
    return input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
  }

  public String getName() {
    return this.name == null ? "" : this.name;
  }

  public String getItemId() {
    return this.itemId;
  }

  public void setItemId(String itemId) {
    this.itemId = itemId;
  }

  public int getAmount() {
    return this.amount;
  }

  public void setAmount(int amount) {
    this.amount = Math.max(0, amount);
  }

  /** Zwei Einträge meinen dasselbe Item, wenn ID oder Name übereinstimmen. */
  public boolean sameItem(String otherName, String otherId) {
    if (this.itemId != null && otherId != null) {
      return this.itemId.equals(otherId);
    }
    return this.getName().equals(normalizeName(otherName));
  }

  /** Schlüssel für Summen über mehrere Kisten. */
  public String totalKey() {
    return this.itemId != null ? this.itemId : this.getName();
  }
}
