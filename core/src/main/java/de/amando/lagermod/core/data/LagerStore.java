package de.amando.lagermod.core.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Wurzel der Lagerdatei: Dateiversion, alle Lager und das aktive Lager.
 */
public class LagerStore {

  public static final int CURRENT_VERSION = 2;
  public static final String DEFAULT_STORAGE_NAME = "Mein Lager";

  private int version = CURRENT_VERSION;
  private String activeStorage;
  private List<Storage> storages = new ArrayList<>();
  /** Aktives Lager je Server (Server → Lager-ID). */
  private Map<String, String> activeByServer = new LinkedHashMap<>();
  /** Zuletzt benutzter Server: gilt im Hauptmenü, wenn man mit keinem Server verbunden ist. */
  private String lastServer;
  /** 2 = Server-Namen ohne Kürzung auf die Hauptdomain (2.18.0-beta.3). */
  private int serverKeyVersion;
  /** Eigene Namen für Server (Server → Name), z. B. "tom.aternos.me" → "Tom-Server". */
  private Map<String, String> serverNames = new LinkedHashMap<>();

  /** Liefert den Server, auf dem man gerade ist (normalisiert), oder null ohne Welt. */
  private static volatile Supplier<String> serverSupplier = () -> null;
  /** Server für Lager, die noch keinen haben (LagerMod ist für OPSUCHT gemacht). */
  public static final String DEFAULT_SERVER = "opsucht.net";

  public static void setServerSupplier(Supplier<String> supplier) {
    serverSupplier = supplier == null ? () -> null : supplier;
  }

  /** Der Server, dessen Lager gerade gilt. */
  public String currentServer() {
    String server = null;
    try {
      server = serverSupplier.get();
    } catch (RuntimeException ignored) {
      // im Hauptmenü oder beim Laden
    }
    if (server != null && !server.isBlank()) {
      this.lastServer = server;
      return server;
    }
    return this.lastServer != null ? this.lastServer : DEFAULT_SERVER;
  }

  /**
   * Macht aus einer Server-Adresse einen festen Namen: klein, ohne Port, nur die Hauptdomain
   * ("mc.opsucht.net" → "opsucht.net"). IP-Adressen, "local" und "unknown" bleiben.
   */
  public static String normalizeServer(String host) {
    if (host == null || host.isBlank()) {
      return null;
    }
    String value = host.trim().toLowerCase(java.util.Locale.ROOT);
    if (value.endsWith(".")) {
      value = value.substring(0, value.length() - 1);
    }
    int colon = value.indexOf(':');
    if (colon > 0 && value.indexOf(':', colon + 1) < 0) {
      value = value.substring(0, colon);
    }
    if (value.equals("opsucht.net") || value.endsWith(".opsucht.net")) {
      return "opsucht.net";
    }
    if (value.matches("[0-9.]+") || !value.contains(".")) {
      return value;
    }
    // Nur bekannte Vorsilben weg ("mc.", "play." …), sonst bleibt der ganze Name:
    // "tom.aternos.me" und "max.aternos.me" sind verschiedene Server
    String[] prefixes = {"mc.", "play.", "www.", "join.", "server.", "srv.", "lobby.", "pvp."};
    boolean stripped = true;
    while (stripped) {
      stripped = false;
      for (String prefix : prefixes) {
        if (value.startsWith(prefix) && value.indexOf('.', prefix.length()) > 0) {
          value = value.substring(prefix.length());
          stripped = true;
        }
      }
    }
    return value;
  }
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
    if (this.activeByServer == null) {
      this.activeByServer = new LinkedHashMap<>();
    }
    if (this.serverNames == null) {
      this.serverNames = new LinkedHashMap<>();
    }
    if (this.serverKeyVersion < 2) {
      // beta.1/2 kürzten auf die Hauptdomain: Lager mit Kisten-Orten neu zuordnen
      for (Storage storage : this.storages) {
        for (StorageChest chest : storage.getChests()) {
          if (chest.getLocation() != null && chest.getLocation().getServer() != null) {
            storage.setServer(null);
            break;
          }
        }
      }
      this.activeByServer.clear();
      this.lastServer = null;
      this.serverKeyVersion = 2;
    }
    this.assignServers();
    String server = this.currentServer();
    if (this.serverStorages(server).isEmpty()) {
      Storage fresh = new Storage(DEFAULT_STORAGE_NAME);
      fresh.setServer(server);
      this.storages.add(fresh);
    }
    if (this.findStorage(this.activeStorage) == null) {
      this.activeStorage = this.serverStorages(server).get(0).getId();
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

  /**
   * Alte Lager (ohne Server) bekommen ihren Server: aus den Orten ihrer Kisten. Kisten von anderen
   * Servern kommen in ein eigenes Lager mit gleichem Namen für diesen Server. Ohne Orte: OPSUCHT.
   */
  private void assignServers() {
    List<Storage> added = new ArrayList<>();
    for (Storage storage : this.storages) {
      if (storage.getServer() != null) {
        continue;
      }
      Map<String, List<StorageChest>> byServer = new LinkedHashMap<>();
      Map<String, Integer> counts = new HashMap<>();
      for (StorageChest chest : storage.getChests()) {
        ChestLocation location = chest.getLocation();
        String server = location == null ? null : normalizeServer(location.getServer());
        if (server == null || "unknown".equals(server)) {
          continue;
        }
        byServer.computeIfAbsent(server, key -> new ArrayList<>()).add(chest);
        counts.merge(server, 1, Integer::sum);
      }
      String main = DEFAULT_SERVER;
      int best = 0;
      for (Map.Entry<String, Integer> entry : counts.entrySet()) {
        if (entry.getValue() > best) {
          best = entry.getValue();
          main = entry.getKey();
        }
      }
      storage.setServer(main);
      for (Map.Entry<String, List<StorageChest>> entry : byServer.entrySet()) {
        if (entry.getKey().equals(main)) {
          continue;
        }
        Storage other = new Storage(storage.getName());
        other.setServer(entry.getKey());
        other.setEnder(storage.isEnder());
        other.getChests().addAll(entry.getValue());
        storage.getChests().removeAll(entry.getValue());
        added.add(other);
      }
    }
    this.storages.addAll(added);
  }

  private List<Storage> serverStorages(String server) {
    List<Storage> result = new ArrayList<>();
    for (Storage storage : this.storages) {
      if (server.equals(storage.getServer())) {
        result.add(storage);
      }
    }
    return result;
  }

  /** Das aktive Lager gehört zum aktuellen Server, sonst gilt das zuletzt aktive dieses Servers. */
  private void syncActive() {
    String server = this.currentServer();
    Storage active = this.findStorage(this.activeStorage);
    if (active != null && server.equals(active.getServer())) {
      return;
    }
    Storage remembered = this.findStorage(this.activeByServer.get(server));
    if (remembered != null && server.equals(remembered.getServer())) {
      this.activeStorage = remembered.getId();
      return;
    }
    List<Storage> own = this.serverStorages(server);
    for (Storage storage : own) {
      if (!storage.isEnder()) {
        this.activeStorage = storage.getId();
        return;
      }
    }
    Storage fresh = new Storage(DEFAULT_STORAGE_NAME);
    fresh.setServer(server);
    this.storages.add(fresh);
    this.activeStorage = fresh.getId();
  }

  public void setActiveStorage(String id) {
    Storage storage = this.findStorage(id);
    if (storage != null) {
      this.activeStorage = id;
      if (storage.getServer() != null) {
        this.activeByServer.put(storage.getServer(), id);
      }
    }
  }

  public Storage getActiveStorage() {
    this.syncActive();
    Storage active = this.findStorage(this.activeStorage);
    return active != null ? active : this.storages.get(0);
  }

  /** Neues Lager für den aktuellen Server. */
  public void addStorage(Storage storage) {
    if (storage.getServer() == null) {
      storage.setServer(this.currentServer());
    }
    this.storages.add(storage);
  }

  public void removeStorage(Storage storage) {
    this.storages.remove(storage);
  }

  /** Eigener Name des Servers, oder null. */
  public String serverName(String server) {
    return server == null ? null : this.serverNames.get(server);
  }

  /** Setzt den eigenen Namen; leer oder null nimmt ihn weg. */
  public void setServerName(String server, String name) {
    if (server == null) {
      return;
    }
    if (name == null || name.isBlank()) {
      this.serverNames.remove(server);
    } else {
      this.serverNames.put(server, name.trim());
    }
  }

  /** Alle Lager aller Server (für Speichern und Tafeln). */
  public List<Storage> allStorages() {
    return this.storages;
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

  /** Nur die Lager des aktuellen Servers. Neue Lager mit {@link #addStorage} anlegen. */
  public List<Storage> getStorages() {
    return java.util.Collections.unmodifiableList(this.serverStorages(this.currentServer()));
  }
}
