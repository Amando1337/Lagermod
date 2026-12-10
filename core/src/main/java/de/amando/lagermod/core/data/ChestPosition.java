package de.amando.lagermod.core.data;

import java.util.Locale;

/**
 * Höhe einer Kiste im Regal. Gespeichert wird nur der sprachunabhängige Schlüssel.
 */
public enum ChestPosition {
  TOP("top", "oben"),
  MIDDLE("middle", "mitte"),
  BOTTOM("bottom", "unten"),
  NONE("", "");

  private final String key;
  private final String german;

  ChestPosition(String key, String german) {
    this.key = key;
    this.german = german;
  }

  public String key() {
    return this.key;
  }

  public String translationKey() {
    return this == NONE ? null : "kistenlagermod.screen.position." + this.key;
  }

  /** Erkennt gespeicherte Schlüssel sowie deutsche oder englische Eingaben. */
  public static ChestPosition parse(String value) {
    if (value == null) {
      return NONE;
    }
    String clean = value.trim().toLowerCase(Locale.ROOT);
    if (clean.isEmpty()) {
      return NONE;
    }
    for (ChestPosition position : values()) {
      if (position == NONE) {
        continue;
      }
      if (clean.equals(position.key) || clean.contains(position.german)) {
        return position;
      }
    }
    return NONE;
  }

  /** Für die Suche: passt die Eingabe zu dieser Position (DE oder EN)? */
  public boolean matches(String query) {
    return this != NONE && (this.key.contains(query) || this.german.contains(query));
  }
}
