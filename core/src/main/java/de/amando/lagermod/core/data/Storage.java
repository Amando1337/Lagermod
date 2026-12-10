package de.amando.lagermod.core.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ein Lager, zum Beispiel "Base" oder "Clan". Enthält beliebig viele Kisten.
 */
public class Storage {

  private String id;
  private String name;
  private List<StorageChest> chests = new ArrayList<>();

  public Storage() {
  }

  public Storage(String name) {
    this.id = UUID.randomUUID().toString();
    this.name = name;
  }

  void repair() {
    if (this.id == null || this.id.isEmpty()) {
      this.id = UUID.randomUUID().toString();
    }
    if (this.name == null || this.name.isBlank()) {
      this.name = LagerStore.DEFAULT_STORAGE_NAME;
    }
    if (this.chests == null) {
      this.chests = new ArrayList<>();
    }
    this.chests.removeIf(chest -> chest == null);
    for (StorageChest chest : this.chests) {
      chest.repair();
    }
  }

  public StorageChest findChest(String row, String number, ChestPosition position) {
    for (StorageChest chest : this.chests) {
      if (chest.isAt(row, number, position)) {
        return chest;
      }
    }
    return null;
  }

  public String getId() {
    return this.id;
  }

  public String getName() {
    return this.name;
  }

  public List<StorageChest> getChests() {
    return this.chests;
  }
}
