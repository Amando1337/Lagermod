package de.amando.lagermod.core.data;

/**
 * Ergebnis einer Änderung am Lager, damit das Fenster eine klare Meldung zeigen kann.
 *
 * @param type   was passiert ist
 * @param amount betroffene Anzahl (bei {@link Type#NOT_ENOUGH}: wie viele da sind)
 * @param chest  betroffene Kiste, oder bei einem Fehler die Kiste, in der das Item stattdessen
 *               liegt (kann null sein)
 */
public record ChangeResult(Type type, int amount, StorageChest chest) {

  public enum Type {
    ADDED,
    REMOVED,
    INVALID_NAME,
    INVALID_AMOUNT,
    CHEST_NOT_FOUND,
    ITEM_NOT_IN_CHEST,
    NOT_ENOUGH
  }

  public boolean success() {
    return this.type == Type.ADDED || this.type == Type.REMOVED;
  }

  static ChangeResult of(Type type) {
    return new ChangeResult(type, 0, null);
  }
}
