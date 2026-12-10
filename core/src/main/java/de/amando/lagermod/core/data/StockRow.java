package de.amando.lagermod.core.data;

/**
 * Eine Zeile der Bestandsliste: ein Item in einer bestimmten Kiste.
 */
public record StockRow(StorageChest chest, StoredItem item) {
}
