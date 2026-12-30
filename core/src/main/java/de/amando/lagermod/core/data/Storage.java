package de.amando.lagermod.core.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ein Lager, zum Beispiel "Base" oder "Clan". Enthält beliebig viele Kisten.
 */
public class Storage {

  private String id;
  private String name;
  /** Server, zu dem dieses Lager gehört (z. B. "opsucht.net", "local" = Einzelspieler). */
  private String server;
  /** Lager für die Endertruhe (Inhalt ist überall gleich, gehört zum Spieler). */
  private boolean ender;
  private List<StorageChest> chests = new ArrayList<>();
  /** Im HUD angezeigte Items (Summen-Schlüssel). */
  private List<String> pinned = new ArrayList<>();
  /** Mindestbestand pro Item (Summen-Schlüssel → Anzahl). */
  private Map<String, Integer> minimums = new LinkedHashMap<>();
  /** Markierte Items der weiteren HUD-Tafeln (Tafel-ID → Summen-Schlüssel). */
  private Map<String, List<String>> panelPins = new LinkedHashMap<>();
  /** Farbe pro Kategorie (Kategorie klein geschrieben → RGB). */
  private Map<String, Integer> categoryColors = new LinkedHashMap<>();
  /** Notiz pro Kategorie: was in diese Kisten gehört. */
  private Map<String, String> categoryNotes = new LinkedHashMap<>();
  /** Bauprojekte: was man für einen Bau braucht. */
  private List<Project> projects = new ArrayList<>();
  /** Selbst angelegte Kategorien, auch ohne Kiste. */
  private List<String> customCategories = new ArrayList<>();
  /** Eingetragene Werkzeuge. */
  private List<Tool> tools = new ArrayList<>();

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
    if (this.pinned == null) {
      this.pinned = new ArrayList<>();
    }
    if (this.minimums == null) {
      this.minimums = new LinkedHashMap<>();
    }
    this.minimums.values().removeIf(value -> value == null || value <= 0);
    if (this.panelPins == null) {
      this.panelPins = new LinkedHashMap<>();
    }
    this.panelPins.values().removeIf(list -> list == null);
    if (this.categoryColors == null) {
      this.categoryColors = new LinkedHashMap<>();
    }
    this.categoryColors.values().removeIf(value -> value == null);
    if (this.categoryNotes == null) {
      this.categoryNotes = new LinkedHashMap<>();
    }
    this.categoryNotes.values().removeIf(value -> value == null || value.isBlank());
    for (StorageChest chest : this.chests) {
      chest.repair();
    }
    if (this.customCategories == null) {
      this.customCategories = new ArrayList<>();
    }
    this.customCategories.removeIf(category -> category == null || category.isBlank());
    if (this.tools == null) {
      this.tools = new ArrayList<>();
    }
    this.tools.removeIf(tool -> tool == null);
    for (Tool tool : this.tools) {
      tool.repair();
    }
    if (this.projects == null) {
      this.projects = new ArrayList<>();
    }
    this.projects.removeIf(project -> project == null);
    for (Project project : this.projects) {
      project.repair();
    }
  }

  public List<Tool> getTools() {
    return this.tools;
  }

  public List<String> getCustomCategories() {
    return this.customCategories;
  }

  public List<Project> getProjects() {
    return this.projects;
  }

  public Project findProject(String id) {
    for (Project project : this.projects) {
      if (project.getId().equals(id)) {
        return project;
      }
    }
    return null;
  }

  public StorageChest findChest(String row, String number, ChestPosition position) {
    for (StorageChest chest : this.chests) {
      if (chest.isAt(row, number, position)) {
        return chest;
      }
    }
    return null;
  }

  public StorageChest findChestById(String id) {
    for (StorageChest chest : this.chests) {
      if (chest.getId().equals(id)) {
        return chest;
      }
    }
    return null;
  }

  /** Findet eine Kiste über ihren Block, auch über die zweite Hälfte einer Doppelkiste. */
  public StorageChest findChestAt(ChestLocation location) {
    if (location == null) {
      return null;
    }
    StorageChest neighbour = null;
    for (StorageChest chest : this.chests) {
      if (location.sameBlock(chest.getLocation())) {
        return chest;
      }
      if (neighbour == null && location.isNeighbour(chest.getLocation())) {
        neighbour = chest;
      }
    }
    return neighbour;
  }

  public void setName(String name) {
    if (name != null && !name.isBlank()) {
      this.name = name.trim();
    }
  }

  public List<String> getPinned() {
    return this.pinned;
  }

  /** Markierte Items einer HUD-Tafel. Die erste Tafel nutzt {@link #getPinned()}. */
  public List<String> pinsFor(String panelId) {
    if (panelId == null || HudPanel.MAIN_ID.equals(panelId)) {
      return this.pinned;
    }
    return this.panelPins.computeIfAbsent(panelId, id -> new ArrayList<>());
  }

  /** Ist das Item auf irgendeiner Tafel markiert? */
  public boolean isPinnedAnywhere(String key) {
    if (this.pinned.contains(key)) {
      return true;
    }
    for (List<String> pins : this.panelPins.values()) {
      if (pins.contains(key)) {
        return true;
      }
    }
    return false;
  }

  public Map<String, String> getCategoryNotes() {
    return this.categoryNotes;
  }

  public Map<String, Integer> getCategoryColors() {
    return this.categoryColors;
  }

  public void removePanelPins(String panelId) {
    this.panelPins.remove(panelId);
  }

  public Map<String, Integer> getMinimums() {
    return this.minimums;
  }

  public boolean isEnder() {
    return this.ender;
  }

  public String getServer() {
    return this.server;
  }

  public void setServer(String server) {
    this.server = server;
  }

  public void setEnder(boolean ender) {
    this.ender = ender;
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
