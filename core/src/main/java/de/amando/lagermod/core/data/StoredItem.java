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
  /** Anzeigename mit Groß- und Kleinschreibung, z. B. "Glas" oder "OPSUCHT Miner Spitzhacke". */
  private String label;
  /** Umbenanntes Server-Item (z. B. "Geldsack" auf Papier): zählt getrennt vom Vanilla-Item. */
  private boolean custom;

  public StoredItem() {
  }

  public StoredItem(String name, String itemId, int amount, boolean custom) {
    this.name = normalizeName(name);
    this.label = name == null ? null : name.trim();
    this.itemId = itemId;
    this.amount = amount;
    this.custom = custom;
  }

  public static String normalizeName(String input) {
    return input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
  }

  public String getName() {
    return this.name == null ? "" : this.name;
  }

  /** Name für die Anzeige. Ältere Einträge ohne Label bekommen einen großen Anfangsbuchstaben. */
  public String getLabel() {
    if (this.label != null && !this.label.isBlank()
        && !this.label.equals(this.label.toLowerCase(Locale.ROOT))) {
      return this.label;
    }
    String plain = this.getName();
    return plain.isEmpty() ? "" : plain.substring(0, 1).toUpperCase(Locale.ROOT) + plain.substring(1);
  }

  public void setLabel(String label) {
    this.label = label == null ? null : label.trim();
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

  public boolean isCustom() {
    return this.custom;
  }

  /**
   * Zwei Einträge meinen dasselbe Item, wenn die Minecraft-ID übereinstimmt (bei Vanilla-Items)
   * oder Name und ID übereinstimmen (bei umbenannten Server-Items).
   */
  public boolean sameItem(String otherName, String otherId, boolean otherCustom) {
    String cleanName = normalizeName(otherName);
    if (this.custom || otherCustom) {
      return this.getName().equals(cleanName) && java.util.Objects.equals(this.itemId, otherId);
    }
    if (this.itemId != null && otherId != null) {
      return this.itemId.equals(otherId);
    }
    return this.getName().equals(cleanName);
  }

  /** Schlüssel für Summen über mehrere Kisten. */
  public String totalKey() {
    if (this.itemId == null) {
      return this.getName();
    }
    return this.custom ? this.itemId + "#" + this.getName() : this.itemId;
  }
}
