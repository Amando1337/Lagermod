package de.amando.lagermod.core.data;

import java.util.List;

/**
 * Ein Item mit seiner Gesamtanzahl über alle Kisten des aktiven Lagers.
 *
 * @param key     Summen-Schlüssel (Minecraft-ID oder Name)
 * @param name    Anzeigename
 * @param total   Gesamtanzahl
 * @param minimum Mindestbestand, 0 = keiner
 * @param pinned  im HUD angepinnt
 * @param places  die Kisten, in denen es liegt, größte Menge zuerst
 */
public record ItemSummary(String key, String name, int total, int minimum, boolean pinned,
    List<StockRow> places) {

  /** Anzeigename wie im Spiel (vom größten Eintrag). */
  public String label() {
    if (this.places != null && !this.places.isEmpty()) {
      return this.places.get(0).item().getLabel();
    }
    return this.name == null || this.name.isEmpty() ? ""
        : this.name.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + this.name.substring(1);
  }

  public boolean isLow() {
    return this.minimum > 0 && this.total < this.minimum;
  }

  /** Knapp: unter 125 % des Mindestbestands, aber noch nicht darunter. */
  public boolean isNearlyLow() {
    return this.minimum > 0 && !this.isLow() && this.total < this.minimum * 1.25;
  }
}
