package de.amando.lagermod.core.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Wurzel der Lagerdatei: Dateiversion, alle Lager und das aktive Lager.
 */
public class LagerStore {

  public static final int CURRENT_VERSION = 2;
  public static final String DEFAULT_STORAGE_NAME = "Mein Lager";

  private int version = CURRENT_VERSION;
  private String activeStorage;
  private List<Storage> storages = new ArrayList<>();
  /** HUD-Tafeln, für alle Lager gleich. Leer = noch nicht aus den alten Einstellungen übernommen. */
  private List<HudPanel> hudPanels = new ArrayList<>();

  /** Macht eine (evtl. unvollständig geladene) Datei gültig. */
  public void repair() {
    if (this.storages == null) {
      this.storages = new ArrayList<>();
    }
    this.storages.removeIf(storage -> storage == null);
    for (Storage storage : this.storages) {
      storage.repair();
    }
    if (this.storages.isEmpty()) {
      this.storages.add(new Storage(DEFAULT_STORAGE_NAME));
    }
    if (this.findStorage(this.activeStorage) == null) {
      this.activeStorage = this.storages.get(0).getId();
    }
    if (this.hudPanels == null) {
      this.hudPanels = new ArrayList<>();
    }
    this.hudPanels.removeIf(panel -> panel == null);
    for (HudPanel panel : this.hudPanels) {
      panel.repair();
    }
    this.version = CURRENT_VERSION;
  }

  public Storage findStorage(String id) {
    if (id == null) {
      return null;
    }
    for (Storage storage : this.storages) {
      if (id.equals(storage.getId())) {
        return storage;
      }
    }
    return null;
  }

  public void setActiveStorage(String id) {
    if (this.findStorage(id) != null) {
      this.activeStorage = id;
    }
  }

  public Storage getActiveStorage() {
    Storage active = this.findStorage(this.activeStorage);
    return active != null ? active : this.storages.get(0);
  }

  public List<HudPanel> getHudPanels() {
    return this.hudPanels;
  }

  void setHudPanels(List<HudPanel> panels) {
    this.hudPanels = panels;
  }

  public int getVersion() {
    return this.version;
  }

  public List<Storage> getStorages() {
    return this.storages;
  }
}
