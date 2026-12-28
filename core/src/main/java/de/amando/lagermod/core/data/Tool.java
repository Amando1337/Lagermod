package de.amando.lagermod.core.data;

import java.util.Locale;
import java.util.UUID;

/**
 * Ein eingetragenes Werkzeug, zum Beispiel "Diamant-Spitzhacke, Effizienz V, Inventar".
 */
public class Tool {

  private String id;
  /** Art: Spitzhacke, Axt, Schaufel, Schwert, Hacke, Angel, Bogen, Schere, Anderes. */
  private String type;
  /** Holz, Stein, Eisen, Gold, Diamant, Netherit oder leer. */
  private String material;
  /** Eigener Name, leer = Material-Art. */
  private String name;
  private String enchantments;
  private String place;
  private int amount = 1;

  public Tool() {
  }

  public Tool(String type, String material, String name, String enchantments, String place,
      int amount) {
    this.id = UUID.randomUUID().toString();
    this.set(type, material, name, enchantments, place, amount);
  }

  public final void set(String type, String material, String name, String enchantments,
      String place, int amount) {
    this.type = clean(type);
    this.material = clean(material);
    this.name = clean(name);
    this.enchantments = clean(enchantments);
    this.place = clean(place);
    this.amount = Math.max(1, amount);
  }

  void repair() {
    if (this.id == null || this.id.isEmpty()) {
      this.id = UUID.randomUUID().toString();
    }
    if (this.type == null) {
      this.type = "Anderes";
    }
    this.amount = Math.max(1, this.amount);
  }

  /** "Diamant-Spitzhacke", oder der eigene Name. */
  public String displayName() {
    if (this.name != null && !this.name.isEmpty()) {
      return this.name;
    }
    boolean special = this.material != null && (this.material.equalsIgnoreCase("Opitem")
        || this.material.equalsIgnoreCase("Casten Item"));
    // Angel, Bogen und Schere haben kein Material
    if (this.material == null || this.material.isEmpty() || (!special
        && ("Angel".equals(this.type) || "Bogen".equals(this.type)
            || "Schere".equals(this.type)))) {
      return this.type;
    }
    // OP-Items vom Server: Material unbekannt
    if (this.material.equalsIgnoreCase("Opitem")
        || this.material.equalsIgnoreCase("Casten Item")) {
      return this.type + " (" + this.material + ")";
    }
    return this.material + "-" + this.type;
  }

  /** Gleiches Werkzeug am gleichen Ort: dann nur die Anzahl erhöhen. */
  public boolean sameAs(Tool other) {
    return eq(this.type, other.type) && eq(this.material, other.material)
        && eq(this.name, other.name) && eq(this.enchantments, other.enchantments)
        && eq(this.place, other.place);
  }

  private static boolean eq(String a, String b) {
    return (a == null ? "" : a.toLowerCase(Locale.ROOT))
        .equals(b == null ? "" : b.toLowerCase(Locale.ROOT));
  }

  private static String clean(String text) {
    return text == null ? "" : text.trim();
  }

  public String getId() {
    return this.id;
  }

  public String getType() {
    return this.type;
  }

  public String getMaterial() {
    return this.material == null ? "" : this.material;
  }

  public String getName() {
    return this.name == null ? "" : this.name;
  }

  public String getEnchantments() {
    return this.enchantments == null ? "" : this.enchantments;
  }

  public String getPlace() {
    return this.place == null ? "" : this.place;
  }

  public int getAmount() {
    return this.amount;
  }

  public void setAmount(int amount) {
    this.amount = Math.max(1, amount);
  }
}
