package de.amando.lagermod.core.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Alle Änderungen am Lager laufen hier durch. Wird nur aus dem Spiel-Thread benutzt.
 * Nach jeder Änderung wird gespeichert und die Revision erhöht (für HUD und Fenster).
 */
public final class LagerService {

  private static final Gson GSON = new GsonBuilder().create();
  private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();
  private static final int MAX_UNDO = 20;

  private final LagerRepository repository;
  private final Function<String, String> itemIdResolver;
  private final Deque<String> undoStack = new ArrayDeque<>();
  private LagerStore store;
  private long revision;

  /**
   * @param itemIdResolver macht aus einem Freitext-Namen eine Minecraft-ID wie
   *                       "minecraft:diamond", oder null, wenn unbekannt
   */
  public LagerService(LagerRepository repository, Function<String, String> itemIdResolver) {
    this.repository = repository;
    this.itemIdResolver = itemIdResolver;
  }

  public void load() {
    this.store = this.repository.load();
    this.revision++;
  }

  public long revision() {
    return this.revision;
  }

  private String lastActiveId;

  public Storage activeStorage() {
    Storage active = this.store.getActiveStorage();
    if (!active.getId().equals(this.lastActiveId)) {
      // Anderer Server oder anderes Lager: zwischengespeicherte Summen gelten nicht mehr
      this.lastActiveId = active.getId();
      this.revision++;
    }
    return active;
  }

  /** Eigener Name des aktuellen Servers, oder null. */
  public String serverName() {
    return this.store.serverName(this.store.currentServer());
  }

  public void setServerName(String name) {
    this.remember();
    this.store.setServerName(this.store.currentServer(), name);
    this.changed();
  }

  /** Server des aktiven Lagers, für die Anzeige oben im Fenster. */
  public String currentServer() {
    return this.store.currentServer();
  }

  // ===== Lager (mehrere) =====

  public List<Storage> storages() {
    return this.store.getStorages();
  }

  public void switchStorage(String id) {
    this.store.setActiveStorage(id);
    this.changed();
  }

  public Storage createStorage(String name) {
    this.remember();
    Storage storage = new Storage(name == null || name.isBlank() ? "Lager "
        + (this.store.getStorages().size() + 1) : name.trim());
    this.store.addStorage(storage);
    this.store.setActiveStorage(storage.getId());
    this.changed();
    return storage;
  }

  public void renameStorage(String name) {
    this.remember();
    this.activeStorage().setName(name);
    this.changed();
  }

  /**
   * Löscht das aktive Lager. Ist es das letzte, wird danach ein neues, leeres Lager angelegt
   * (Rückgängig holt es zurück).
   */
  public boolean deleteActiveStorage() {
    this.remember();
    this.store.removeStorage(this.activeStorage());
    // repair() legt ein leeres "Mein Lager" an, wenn keins mehr da ist
    this.store.repair();
    this.changed();
    return true;
  }

  // ===== Items eintragen und austragen =====

  public ChangeResult add(String name, int amount, String row, String number,
      ChestPosition position) {
    String cleanName = StoredItem.normalizeName(name);
    if (cleanName.isEmpty()) {
      return ChangeResult.of(ChangeResult.Type.INVALID_NAME);
    }
    if (amount <= 0) {
      return ChangeResult.of(ChangeResult.Type.INVALID_AMOUNT);
    }

    this.remember();
    Storage storage = this.activeStorage();
    StorageChest chest = storage.findChest(row, number, position);
    if (chest == null) {
      chest = new StorageChest(row, number, position);
      storage.getChests().add(chest);
    }
    this.addTo(chest, cleanName, this.resolveId(cleanName), amount);
    chest.touch();
    this.changed();
    return new ChangeResult(ChangeResult.Type.ADDED, amount, chest);
  }

  public ChangeResult remove(String name, int amount, String row, String number,
      ChestPosition position) {
    String cleanName = StoredItem.normalizeName(name);
    if (cleanName.isEmpty()) {
      return ChangeResult.of(ChangeResult.Type.INVALID_NAME);
    }
    if (amount <= 0) {
      return ChangeResult.of(ChangeResult.Type.INVALID_AMOUNT);
    }

    Storage storage = this.activeStorage();
    String itemId = this.resolveId(cleanName);
    StorageChest chest = storage.findChest(row, number, position);
    if (chest == null) {
      return new ChangeResult(ChangeResult.Type.CHEST_NOT_FOUND, 0,
          this.findChestWith(storage, cleanName, itemId));
    }

    StoredItem item = chest.findItem(cleanName, itemId, false);
    if (item == null) {
      return new ChangeResult(ChangeResult.Type.ITEM_NOT_IN_CHEST, 0,
          this.findChestWith(storage, cleanName, itemId));
    }
    if (amount > item.getAmount()) {
      return new ChangeResult(ChangeResult.Type.NOT_ENOUGH, item.getAmount(), chest);
    }

    this.remember();
    item.setAmount(item.getAmount() - amount);
    this.cleanUp(storage, chest, item);
    chest.touch();
    this.changed();
    return new ChangeResult(ChangeResult.Type.REMOVED, amount, chest);
  }

  // ===== Direkt am Eintrag (bearbeiten, verschieben, löschen) =====

  public void setAmount(StockRow row, int amount) {
    if (amount < 0) {
      return;
    }
    this.remember();
    row.item().setAmount(amount);
    this.cleanUp(this.activeStorage(), row.chest(), row.item());
    row.chest().touch();
    this.changed();
  }

  public void deleteItem(StockRow row) {
    this.setAmount(row, 0);
  }

  /** Verschiebt die ganze Menge in eine andere Kiste (wird bei Bedarf angelegt). */
  public ChangeResult moveItem(StockRow row, String targetRow, String targetNumber,
      ChestPosition targetPosition) {
    Storage storage = this.activeStorage();
    if (row.chest().isAt(targetRow, targetNumber, targetPosition)) {
      return new ChangeResult(ChangeResult.Type.ADDED, 0, row.chest());
    }
    this.remember();
    StorageChest target = storage.findChest(targetRow, targetNumber, targetPosition);
    if (target == null) {
      target = new StorageChest(targetRow, targetNumber, targetPosition);
      storage.getChests().add(target);
    }
    int amount = row.item().getAmount();
    this.addTo(target, row.item().getName(), row.item().getItemId(), amount);
    row.item().setAmount(0);
    this.cleanUp(storage, row.chest(), row.item());
    target.touch();
    this.changed();
    return new ChangeResult(ChangeResult.Type.ADDED, amount, target);
  }

  public void deleteChest(StorageChest chest) {
    this.remember();
    this.activeStorage().getChests().remove(chest);
    this.changed();
  }

  public void updateChest(StorageChest chest, String name, String category) {
    this.remember();
    chest.setName(name);
    chest.setCategory(category);
    this.changed();
  }

  // ===== Kisten-Scan =====

  /**
   * Übernimmt den gelesenen Inhalt einer geöffneten Kiste. Der bisherige Inhalt dieser Kiste wird
   * ersetzt. Ist die Kiste unbekannt, wird sie mit den angegebenen Daten angelegt.
   *
   * @param existing bekannte Kiste, oder null für eine neue
   * @param contents Inhalt: Minecraft-ID → (Anzeigename, Anzahl)
   */
  public StorageChest applyScan(StorageChest existing, ChestLocation location, String row,
      String number, ChestPosition position, Map<String, ScannedItem> contents, int slots,
      int usedSlots) {
    this.remember();
    if (!this.applyingEnder && this.activeStorage().isEnder()) {
      // Normale Kiste gescannt, während die Endertruhe offen war: zurück ins Hauptlager
      this.store.setActiveStorage(this.scanStorage().getId());
    }
    Storage storage = this.activeStorage();
    StorageChest chest = existing;
    if (chest == null) {
      chest = storage.findChest(row, number, position);
      if (chest == null) {
        chest = new StorageChest(row, number, position);
        storage.getChests().add(chest);
      }
    }
    if (location != null) {
      chest.setLocation(location);
    }
    if (slots > 0) {
      chest.setSlots(slots, usedSlots);
    }
    chest.getItems().clear();
    for (Map.Entry<String, ScannedItem> entry : contents.entrySet()) {
      ScannedItem scanned = entry.getValue();
      if (scanned.amount() > 0) {
        this.addTo(chest, scanned.name(), scanned.itemId(), scanned.amount(), scanned.custom(),
            true);
      }
    }
    chest.touch();
    this.changed();
    return chest;
  }

  /** Ein Item aus einer gescannten Kiste. */
  public record ScannedItem(String itemId, String name, int amount, boolean custom) {
  }

  // ===== Rückgängig =====

  public boolean canUndo() {
    return !this.undoStack.isEmpty();
  }

  public boolean undo() {
    String json = this.undoStack.pollFirst();
    if (json == null) {
      return false;
    }
    LagerStore previous = GSON.fromJson(json, LagerStore.class);
    // HUD-Tafeln gehören nicht zum Lagerbestand: Rückgängig lässt sie, wie sie sind
    previous.setHudPanels(this.store.getHudPanels());
    previous.repair();
    this.store = previous;
    this.changed();
    return true;
  }

  // ===== Abfragen =====

  /** Alle Item-Zeilen des aktiven Lagers, gefiltert und sortiert. */
  public List<StockRow> rows(String query) {
    return this.rows(query, null);
  }

  /** Wie {@link #rows(String)}, aber nur Kisten dieser Kategorie (null = alle). */
  public List<StockRow> rows(String query, String category) {
    String q = normalizeQuery(query);
    List<StockRow> rows = new ArrayList<>();
    for (StorageChest chest : this.activeStorage().getChests()) {
      if (!inCategory(chest, category)) {
        continue;
      }
      boolean chestMatches = !q.isEmpty() && chest.matchesSearch(q);
      for (StoredItem item : chest.getItems()) {
        if (item.getAmount() <= 0) {
          continue;
        }
        if (q.isEmpty() || chestMatches || itemMatches(item, q)) {
          rows.add(new StockRow(chest, item));
        }
      }
    }
    rows.sort(Comparator
        .comparing((StockRow row) -> row.item().getName())
        .thenComparing(row -> row.chest().getRow(), String.CASE_INSENSITIVE_ORDER)
        .thenComparing(row -> row.chest().getNumber(), String.CASE_INSENSITIVE_ORDER)
        .thenComparing(row -> row.chest().getPosition()));
    return rows;
  }

  /** Items mit Summe über alle Kisten, gefiltert, nach Name sortiert. */
  public List<ItemSummary> summaries(String query) {
    return this.summaries(query, null);
  }

  public List<ItemSummary> summaries(String query, String category) {
    boolean all = (query == null || query.isBlank()) && category == null;
    if (all && this.summaryCache != null && this.summaryCacheRevision == this.revision
        && this.summaryCacheStorage == this.activeStorage()) {
      return new ArrayList<>(this.summaryCache);
    }
    List<ItemSummary> result = this.computeSummaries(query, category);
    if (all) {
      this.summaryCache = new ArrayList<>(result);
      this.summaryCacheRevision = this.revision;
      this.summaryCacheStorage = this.activeStorage();
    }
    return result;
  }

  /** Letzte vollständige Liste, für HUD und Tooltip (jedes Bild neu rechnen ist teuer). */
  private List<ItemSummary> summaryCache;
  private long summaryCacheRevision = -1L;
  private Storage summaryCacheStorage;

  private List<ItemSummary> computeSummaries(String query, String category) {
    Storage storage = this.activeStorage();
    Map<String, List<StockRow>> byKey = new LinkedHashMap<>();
    for (StockRow row : this.rows(query, category)) {
      byKey.computeIfAbsent(row.item().totalKey(), key -> new ArrayList<>()).add(row);
    }
    List<ItemSummary> summaries = new ArrayList<>();
    for (Map.Entry<String, List<StockRow>> entry : byKey.entrySet()) {
      List<StockRow> places = entry.getValue();
      places.sort(Comparator.comparingInt((StockRow row) -> row.item().getAmount()).reversed());
      long total = 0;
      for (StockRow row : places) {
        total += row.item().getAmount();
      }
      String key = entry.getKey();
      summaries.add(new ItemSummary(key, places.get(0).item().getName(),
          (int) Math.min(Integer.MAX_VALUE, total), storage.getMinimums().getOrDefault(key, 0),
          storage.isPinnedAnywhere(key), places));
    }
    summaries.sort(Comparator.comparing(ItemSummary::name));
    return summaries;
  }

  /** Kisten des aktiven Lagers, gefiltert (Kiste oder Inhalt passt), sortiert. */
  public List<StorageChest> chests(String query) {
    return this.chests(query, null);
  }

  public List<StorageChest> chests(String query, String category) {
    String q = normalizeQuery(query);
    List<StorageChest> chests = new ArrayList<>();
    for (StorageChest chest : this.activeStorage().getChests()) {
      if (!inCategory(chest, category)) {
        continue;
      }
      if (q.isEmpty() || chest.matchesSearch(q)
          || chest.getItems().stream().anyMatch(item -> itemMatches(item, q))) {
        chests.add(chest);
      }
    }
    chests.sort(Comparator
        .comparing(StorageChest::getRow, LagerService::naturalCompare)
        .thenComparing(StorageChest::getNumber, LagerService::naturalCompare)
        .thenComparing(StorageChest::getPosition));
    return chests;
  }

  /** Alle Items mit Mindestbestand, knappe zuerst (für den Reiter "Knapp"). */
  public List<ItemSummary> minimumItems() {
    Storage storage = this.activeStorage();
    Map<String, ItemSummary> present = new LinkedHashMap<>();
    for (ItemSummary summary : this.summaries("")) {
      present.put(summary.key(), summary);
    }
    List<ItemSummary> result = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : storage.getMinimums().entrySet()) {
      ItemSummary summary = present.get(entry.getKey());
      result.add(summary != null ? summary : new ItemSummary(entry.getKey(),
          displayName(entry.getKey()), 0, entry.getValue(),
          storage.isPinnedAnywhere(entry.getKey()), List.of()));
    }
    result.sort(Comparator.comparingDouble(
        (ItemSummary summary) -> summary.total() / (double) summary.minimum()));
    return result;
  }

  /** Alle Items, die unter oder knapp über ihrem Mindestbestand liegen. */
  public List<ItemSummary> lowStock() {
    Storage storage = this.activeStorage();
    Map<String, ItemSummary> present = new LinkedHashMap<>();
    for (ItemSummary summary : this.summaries("")) {
      present.put(summary.key(), summary);
    }
    List<ItemSummary> result = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : storage.getMinimums().entrySet()) {
      ItemSummary summary = present.get(entry.getKey());
      if (summary == null) {
        // Ganz aufgebraucht
        result.add(new ItemSummary(entry.getKey(), displayName(entry.getKey()), 0,
            entry.getValue(), storage.isPinnedAnywhere(entry.getKey()), List.of()));
      } else if (summary.isLow() || summary.isNearlyLow()) {
        result.add(summary);
      }
    }
    result.sort(Comparator.comparingDouble(
        (ItemSummary summary) -> summary.total() / (double) summary.minimum()));
    return result;
  }

  /** Für eine HUD-Tafel: ihre markierten Items (oder alle, wenn "nur markierte" aus ist). */
  public List<ItemSummary> hudItems(HudPanel panel) {
    Storage storage = this.activeStorage();
    List<ItemSummary> all = this.summaries("");
    if (!panel.isOnlyPinned()) {
      return all;
    }
    List<String> pins = storage.pinsFor(panel.getId());
    if (pins.isEmpty()) {
      // Nichts markiert: Tafel bleibt leer, statt alles zu zeigen
      return new ArrayList<>();
    }
    Map<String, ItemSummary> byKey = new LinkedHashMap<>();
    for (ItemSummary summary : all) {
      byKey.put(summary.key(), summary);
    }
    List<ItemSummary> result = new ArrayList<>();
    for (String key : pins) {
      ItemSummary summary = byKey.get(key);
      result.add(summary != null ? summary : new ItemSummary(key, displayName(key), 0,
          storage.getMinimums().getOrDefault(key, 0), true, List.of()));
    }
    return result;
  }

  public int itemRowCount() {
    int count = 0;
    for (StorageChest chest : this.activeStorage().getChests()) {
      count += chest.getItems().size();
    }
    return count;
  }

  // ===== HUD-Auswahl und Mindestbestand =====

  public void togglePinned(String key) {
    this.togglePinned(HudPanel.MAIN_ID, key);
  }

  public void togglePinned(String panelId, String key) {
    List<String> pinned = this.activeStorage().pinsFor(panelId);
    if (!pinned.remove(key)) {
      pinned.add(key);
    }
    this.changed();
  }

  public boolean isPinned(String panelId, String key) {
    return this.activeStorage().pinsFor(panelId).contains(key);
  }

  // ===== HUD-Tafeln =====

  public List<HudPanel> hudPanels() {
    return this.store.getHudPanels();
  }

  public HudPanel findPanel(String id) {
    for (HudPanel panel : this.store.getHudPanels()) {
      if (panel.getId().equals(id)) {
        return panel;
      }
    }
    return this.store.getHudPanels().isEmpty() ? null : this.store.getHudPanels().get(0);
  }

  /** Legt beim ersten Start mit Tafeln die erste Tafel an (Werte aus den alten Einstellungen). */
  public void ensureMainPanel(java.util.function.Supplier<HudPanel> fromOldSettings) {
    if (this.store.getHudPanels().isEmpty()) {
      this.store.getHudPanels().add(fromOldSettings.get());
      this.changed();
    }
  }

  public HudPanel addPanel() {
    List<HudPanel> panels = this.store.getHudPanels();
    if (panels.size() >= HudPanel.MAX_PANELS) {
      return null;
    }
    HudPanel panel = HudPanel.extra("Tafel " + (panels.size() + 1));
    panels.add(panel);
    this.changed();
    return panel;
  }

  /** Löscht eine weitere Tafel. Die erste Tafel bleibt immer. */
  public boolean removePanel(HudPanel panel) {
    if (panel == null || panel.isMain()) {
      return false;
    }
    this.store.getHudPanels().remove(panel);
    for (Storage storage : this.store.allStorages()) {
      storage.removePanelPins(panel.getId());
    }
    this.changed();
    return true;
  }

  /** Speichert Änderungen an den Tafeln (Platz, Aussehen, Name). */
  public void panelsChanged() {
    this.changed();
  }

  // ===== Endertruhe =====

  public static final String ENDER_ROW = "Ender";
  /** Lager, das vor dem Endertruhen-Scan aktiv war. */
  private String beforeEnderId;
  private boolean applyingEnder;

  /** Das Lager der Endertruhe; wird beim ersten Mal angelegt. */
  public Storage enderStorage() {
    for (Storage storage : this.store.getStorages()) {
      if (storage.isEnder()) {
        return storage;
      }
    }
    Storage storage = new Storage("Endertruhe");
    storage.setEnder(true);
    this.store.addStorage(storage);
    this.changed();
    return storage;
  }

  /**
   * Lager für normale Kisten-Scans: das aktive Lager, außer es ist das Endertruhen-Lager. Dann
   * das erste andere Lager (wird bei Bedarf angelegt).
   */
  public Storage scanStorage() {
    Storage active = this.activeStorage();
    if (!active.isEnder()) {
      return active;
    }
    Storage before = this.store.findStorage(this.beforeEnderId);
    if (before != null && !before.isEnder()) {
      return before;
    }
    for (Storage storage : this.store.getStorages()) {
      if (!storage.isEnder()) {
        return storage;
      }
    }
    Storage fresh = new Storage(LagerStore.DEFAULT_STORAGE_NAME);
    this.store.addStorage(fresh);
    return fresh;
  }

  /** Die eine Kiste im Endertruhen-Lager, oder null, wenn noch nie gescannt. */
  public StorageChest enderChest() {
    for (Storage storage : this.store.getStorages()) {
      if (storage.isEnder()) {
        return storage.findChest(ENDER_ROW, "1", ChestPosition.NONE);
      }
    }
    return null;
  }

  /** Übernimmt den Inhalt der Endertruhe in ihr eigenes Lager und wechselt dorthin. */
  public StorageChest applyEnderScan(Map<String, ScannedItem> contents, int slots,
      int usedSlots) {
    Storage ender = this.enderStorage();
    if (!this.activeStorage().isEnder()) {
      this.beforeEnderId = this.activeStorage().getId();
    }
    this.store.setActiveStorage(ender.getId());
    this.applyingEnder = true;
    StorageChest chest;
    try {
      chest = this.applyScan(ender.findChest(ENDER_ROW, "1", ChestPosition.NONE),
          null, ENDER_ROW, "1", ChestPosition.NONE, contents, slots, usedSlots);
    } finally {
      this.applyingEnder = false;
    }
    if (chest.getName() == null) {
      chest.setName("Endertruhe");
    }
    return chest;
  }

  // ===== Wo passt das hin? =====

  /**
   * Vorschlag, wohin ein Item gehört: zuerst eine Kiste, in der es schon liegt und die noch Platz
   * hat, dann eine Kiste, deren Kategorie-Notiz das Item nennt, dann eine leere Kiste.
   *
   * @return die Kiste, oder null, wenn nichts passt
   */
  public StorageChest suggestPlace(ItemSummary summary) {
    StorageChest best = null;
    for (StockRow place : summary.places()) {
      StorageChest chest = place.chest();
      if (chest.freeSlots() != 0 && (best == null || chest.freeSlots() > best.freeSlots())) {
        best = chest;
      }
    }
    if (best != null) {
      return best;
    }
    String label = summary.label().toLowerCase(Locale.ROOT);
    String name = summary.name().toLowerCase(Locale.ROOT);
    for (StorageChest chest : this.activeStorage().getChests()) {
      String note = this.categoryNote(chest.getCategory());
      if (note != null && chest.freeSlots() != 0) {
        String lower = note.toLowerCase(Locale.ROOT);
        if ((!label.isEmpty() && lower.contains(label)) || (!name.isEmpty() && lower.contains(name))) {
          return chest;
        }
      }
    }
    for (StorageChest chest : this.activeStorage().getChests()) {
      if (chest.getItems().isEmpty()) {
        return chest;
      }
    }
    return null;
  }

  // ===== Kategorien, Vorschläge, Erinnerungen =====

  /** OPSUCHT-Jobs, immer als Kategorien zum Auswählen da. */
  public static final List<String> JOB_CATEGORIES =
      List.of("Werkzeug", "Miner", "Holzfäller", "Gräber", "Fischer", "Farmer");

  /** Job-Kategorien zuerst, dann die eigenen Kategorien der Kisten, alphabetisch. */
  public List<String> categories() {
    java.util.TreeSet<String> own = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    own.addAll(this.activeStorage().getCustomCategories());
    for (StorageChest chest : this.activeStorage().getChests()) {
      if (chest.getCategory() != null) {
        own.add(chest.getCategory());
      }
    }
    List<String> result = new ArrayList<>(JOB_CATEGORIES);
    for (String category : own) {
      if (result.stream().noneMatch(job -> job.equalsIgnoreCase(category))) {
        result.add(category);
      }
    }
    return result;
  }

  /** Farbe einer Kategorie als RGB, oder null für keine. */
  public Integer categoryColor(String category) {
    return category == null ? null
        : this.activeStorage().getCategoryColors().get(category.trim().toLowerCase(Locale.ROOT));
  }

  public void setCategoryColor(String category, Integer rgb) {
    if (category == null || category.isBlank()) {
      return;
    }
    String key = category.trim().toLowerCase(Locale.ROOT);
    if (rgb == null) {
      this.activeStorage().getCategoryColors().remove(key);
    } else {
      this.activeStorage().getCategoryColors().put(key, rgb & 0xFFFFFF);
    }
    this.changed();
  }

  /** Notiz einer Kategorie ("was gehört rein"), oder null. */
  public String categoryNote(String category) {
    return category == null ? null
        : this.activeStorage().getCategoryNotes().get(category.trim().toLowerCase(Locale.ROOT));
  }

  public void setCategoryNote(String category, String note) {
    if (category == null || category.isBlank()) {
      return;
    }
    String key = category.trim().toLowerCase(Locale.ROOT);
    if (note == null || note.isBlank()) {
      this.activeStorage().getCategoryNotes().remove(key);
    } else {
      this.activeStorage().getCategoryNotes().put(key, note.trim());
    }
    this.changed();
  }

  /** Typische Items pro Job, zum Anklicken auf der Seite der Kategorie. */
  public static final Map<String, List<String>> JOB_ITEMS = Map.of(
      "miner", List.of("Stein", "Bruchstein", "Kohle", "Eisenerz", "Golderz", "Diamant",
          "Redstone", "Lapislazuli", "Smaragd", "Tiefenschiefer"),
      "holzfäller", List.of("Eichenstamm", "Fichtenstamm", "Birkenstamm", "Tropenbaumstamm",
          "Akazienstamm", "Schwarzeichenstamm", "Mangrovenstamm", "Kirschstamm"),
      "gräber", List.of("Erde", "Sand", "Kies", "Ton", "Roter Sand", "Seelensand", "Schnee"),
      "fischer", List.of("Roher Kabeljau", "Roher Lachs", "Kugelfisch", "Tropenfisch",
          "Seerosenblatt", "Tintenbeutel"),
      "farmer", List.of("Weizen", "Karotte", "Kartoffel", "Rote Bete", "Kürbis", "Melone",
          "Zuckerrohr", "Kakaobohnen", "Netherwarze"));

  /** Vorschläge zum Anklicken: Job-Items, sonst Items, die schon in der Kategorie liegen. */
  public List<String> categoryItemSuggestions(String category) {
    List<String> preset = JOB_ITEMS.get(category.trim().toLowerCase(Locale.ROOT));
    if (preset != null) {
      return preset;
    }
    List<String> result = new ArrayList<>();
    for (ItemSummary summary : this.summaries("", category)) {
      if (result.size() >= 10) {
        break;
      }
      result.add(summary.label());
    }
    return result;
  }

  public boolean isJobCategory(String category) {
    return JOB_CATEGORIES.stream().anyMatch(job -> job.equalsIgnoreCase(category));
  }

  /** Kisten dieser Kategorie, sortiert wie in der Kisten-Liste. */
  public List<StorageChest> chestsIn(String category) {
    return this.chests("", category);
  }

  /** Eigene Kategorie anlegen. @return false, wenn leer oder schon vorhanden */
  public boolean addCustomCategory(String name) {
    if (name == null || name.isBlank()) {
      return false;
    }
    String clean = name.trim();
    if (this.categories().stream().anyMatch(category -> category.equalsIgnoreCase(clean))) {
      return false;
    }
    this.remember();
    this.activeStorage().getCustomCategories().add(clean);
    this.changed();
    return true;
  }

  /** Eigene Kategorie löschen: Kisten behalten ihren Inhalt, verlieren nur die Kategorie. */
  public void deleteCategory(String category) {
    if (category == null || this.isJobCategory(category)) {
      return;
    }
    this.remember();
    Storage storage = this.activeStorage();
    storage.getCustomCategories().removeIf(own -> own.equalsIgnoreCase(category));
    for (StorageChest chest : storage.getChests()) {
      if (category.equalsIgnoreCase(chest.getCategory())) {
        chest.setCategory(null);
      }
    }
    String key = category.trim().toLowerCase(Locale.ROOT);
    storage.getCategoryColors().remove(key);
    storage.getCategoryNotes().remove(key);
    this.changed();
  }

  /** Kategorie beim Eintragen setzen, ohne eigenen Rückgängig-Schritt. */
  public void assignCategory(StorageChest chest, String category) {
    if (chest != null && category != null && !category.isBlank()) {
      chest.setCategory(category);
      this.changed();
    }
  }

  public void setCategory(StorageChest chest, String category) {
    this.remember();
    chest.setCategory(category);
    this.changed();
  }

  /**
   * Vorschlag für die nächste neue Kiste: dieselbe Reihe wie die zuletzt eingetragene Kiste und
   * die nächste freie Nummer darin.
   *
   * @return {Reihe, Nummer}, oder null, wenn es noch keine Kiste gibt
   */
  public String[] suggestNextChest() {
    StorageChest newest = null;
    for (StorageChest chest : this.activeStorage().getChests()) {
      if (!chest.getRow().isEmpty() && (newest == null
          || chest.getLastChecked() > newest.getLastChecked())) {
        newest = chest;
      }
    }
    if (newest == null) {
      // Noch keine Kiste: mit Reihe 1, Kiste 1 anfangen
      return new String[] {"1", "1"};
    }
    int highest = 0;
    for (StorageChest chest : this.activeStorage().getChests()) {
      if (chest.getRow().equalsIgnoreCase(newest.getRow())) {
        try {
          highest = Math.max(highest, Integer.parseInt(chest.getNumber().trim()));
        } catch (NumberFormatException ignored) {
          // Keine Zahl, zählt nicht mit
        }
      }
    }
    return new String[] {newest.getRow(), String.valueOf(highest + 1)};
  }

  /** Kisten, die seit mindestens so vielen Tagen nicht geprüft wurden, älteste zuerst. */
  public List<StorageChest> staleChests(int days) {
    List<StorageChest> result = new ArrayList<>();
    for (StorageChest chest : this.activeStorage().getChests()) {
      if (chest.ageDays() >= days) {
        result.add(chest);
      }
    }
    result.sort(Comparator.comparingLong(StorageChest::getLastChecked));
    return result;
  }

  /** Alles Knappe als Text zum Einfügen, eine Zeile pro Item. */
  public String missingListText() {
    StringBuilder text = new StringBuilder("Fehlliste " + this.activeStorage().getName() + ":");
    for (ItemSummary summary : this.lowStock()) {
      int missing = Math.max(0, summary.minimum() - summary.total());
      text.append('\n').append("- ").append(summary.label()).append(": ")
          .append(StackFormat.number(summary.total())).append(" / ")
          .append(StackFormat.number(summary.minimum()));
      if (missing > 0) {
        text.append(", es fehlen ").append(StackFormat.number(missing)).append(" (")
            .append(StackFormat.stacks(missing)).append(')');
      }
    }
    return text.toString();
  }

  /** Gesamtmenge pro Summen-Schlüssel in einer Kiste (für den Vergleich beim Neu-Scannen). */
  public static Map<String, Integer> amountsByKey(StorageChest chest) {
    Map<String, Integer> amounts = new LinkedHashMap<>();
    if (chest != null) {
      for (StoredItem item : chest.getItems()) {
        amounts.merge(item.totalKey(), item.getAmount(), Integer::sum);
      }
    }
    return amounts;
  }

  /** Summen-Schlüssel eines gescannten Items, wie {@link StoredItem#totalKey()}. */
  public static String scanKey(String itemId, String name, boolean custom) {
    String clean = StoredItem.normalizeName(name);
    if (itemId == null) {
      return clean;
    }
    return custom ? itemId + "#" + clean : itemId;
  }

  /**
   * Mindestbestand über den Namen setzen (Reiter "Knapp"). 0 entfernt ihn.
   *
   * @return der Summen-Schlüssel, oder null bei leerem Namen
   */
  public String setMinimumByName(String name, int minimum) {
    String clean = StoredItem.normalizeName(name);
    if (clean.isEmpty()) {
      return null;
    }
    String key = null;
    for (ItemSummary summary : this.summaries("")) {
      if (summary.name().equals(clean)
          || StoredItem.normalizeName(summary.label()).equals(clean)) {
        key = summary.key();
        break;
      }
    }
    if (key == null) {
      String itemId = this.resolveId(clean);
      key = itemId != null ? itemId : clean;
    }
    this.setMinimum(key, minimum);
    return key;
  }

  public void setMinimum(String key, int minimum) {
    if (minimum <= 0) {
      this.activeStorage().getMinimums().remove(key);
    } else {
      this.activeStorage().getMinimums().put(key, minimum);
    }
    this.changed();
  }

  // ===== Schilder =====

  /** Kiste im Schilder-Reiter von Hand eintragen oder ändern (ohne Scan). */
  public StorageChest saveSignChest(StorageChest existing, String row, String number,
      ChestPosition position, String block, String category, String name) {
    Storage storage = this.activeStorage();
    StorageChest atPlace = storage.findChest(row, number, position);
    if (existing != null && atPlace != null && atPlace != existing) {
      // Dort steht schon eine andere Kiste: nichts ändern
      return null;
    }
    this.remember();
    StorageChest chest = existing;
    boolean keepOld = false;
    if (chest != null) {
      chest.moveTo(row, number, position);
    } else if (atPlace != null) {
      // Gibt es schon: leere Felder lassen die alten Werte stehen
      chest = atPlace;
      keepOld = true;
    } else {
      chest = new StorageChest(row, number, position);
      chest.touch();
      storage.getChests().add(chest);
    }
    chest.setBlockType(block);
    if (!keepOld || (category != null && !category.isBlank())) {
      chest.setCategory(category);
    }
    if (!keepOld || (name != null && !name.isBlank())) {
      chest.setName(name);
    }
    this.changed();
    return chest;
  }

  public void setSignDone(StorageChest chest, boolean done) {
    chest.setSignDone(done);
    this.changed();
  }

  // ===== Werkzeuge =====

  public static final List<String> TOOL_TYPES = List.of("Spitzhacke", "Axt", "Schaufel",
      "Schwert", "Hacke", "Angel", "Bogen", "Schere", "Anderes");
  public static final List<String> TOOL_MATERIALS = List.of("Holz", "Stein", "Kupfer", "Eisen", "Gold",
      "Diamant", "Netherit", "Opitem", "Casten Item");

  /** Werkzeuge des aktiven Lagers, nach Art und Name sortiert, optional nach Art gefiltert. */
  public List<Tool> tools(String type) {
    List<Tool> result = new ArrayList<>();
    for (Tool tool : this.activeStorage().getTools()) {
      if (type == null || type.equalsIgnoreCase(tool.getType())) {
        result.add(tool);
      }
    }
    result.sort(Comparator.comparingInt((Tool tool) -> {
      int index = TOOL_TYPES.indexOf(tool.getType());
      return index < 0 ? TOOL_TYPES.size() : index;
    }).thenComparing(Tool::displayName, String.CASE_INSENSITIVE_ORDER));
    return result;
  }

  public Tool findTool(String id) {
    for (Tool tool : this.activeStorage().getTools()) {
      if (tool.getId().equals(id)) {
        return tool;
      }
    }
    return null;
  }

  /**
   * Werkzeug eintragen oder ändern.
   *
   * @param existing das gewählte Werkzeug zum Ändern, oder null für neu
   * @return das gespeicherte Werkzeug
   */
  public Tool saveTool(Tool existing, String type, String material, String name,
      String enchantments, String place, int amount) {
    this.remember();
    Tool result;
    if (existing != null) {
      existing.set(type, material, name, enchantments, place, amount);
      result = existing;
    } else {
      Tool fresh = new Tool(type, material, name, enchantments, place, amount);
      result = null;
      for (Tool tool : this.activeStorage().getTools()) {
        if (tool.sameAs(fresh)) {
          tool.setAmount(tool.getAmount() + fresh.getAmount());
          result = tool;
          break;
        }
      }
      if (result == null) {
        this.activeStorage().getTools().add(fresh);
        result = fresh;
      }
    }
    this.changed();
    return result;
  }

  public void deleteTool(Tool tool) {
    this.remember();
    this.activeStorage().getTools().remove(tool);
    this.changed();
  }

  // ===== Bauprojekte =====

  public List<Project> projects() {
    return this.activeStorage().getProjects();
  }

  public Project createProject(String name) {
    this.remember();
    Project project = new Project(name == null || name.isBlank() ? "Projekt" : name.trim());
    this.activeStorage().getProjects().add(project);
    this.changed();
    return project;
  }

  /** Neues Projekt mit fertiger Materialliste, z. B. aus einer Schematic. */
  public Project createProjectFromItems(String name, Map<String, Integer> amounts,
      Map<String, String> labels) {
    this.remember();
    Project project = new Project(name == null || name.isBlank() ? "Projekt" : name.trim());
    for (Map.Entry<String, Integer> entry : amounts.entrySet()) {
      if (entry.getValue() != null && entry.getValue() > 0) {
        project.getEntries().add(new Project.Entry(entry.getKey(),
            labels.getOrDefault(entry.getKey(), entry.getKey()), entry.getValue()));
      }
    }
    this.activeStorage().getProjects().add(project);
    this.changed();
    return project;
  }

  public void renameProject(Project project, String name) {
    this.remember();
    project.setName(name);
    this.changed();
  }

  public void deleteProject(Project project) {
    this.remember();
    this.activeStorage().getProjects().remove(project);
    this.changed();
  }

  /**
   * Trägt ein Item ins Projekt ein. Gibt es das Item schon, wird die Anzahl ersetzt.
   *
   * @return false bei leerem Namen oder ungültiger Anzahl
   */
  public boolean setProjectEntry(Project project, String name, int amount) {
    String clean = StoredItem.normalizeName(name);
    if (clean.isEmpty() || amount <= 0) {
      return false;
    }
    String itemId = this.resolveId(clean);
    String key = itemId != null ? itemId : clean;
    this.remember();
    Project.Entry entry = project.findEntry(key);
    if (entry != null) {
      entry.setAmount(amount);
    } else {
      project.getEntries().add(new Project.Entry(key, name.trim(), amount));
    }
    this.changed();
    return true;
  }

  public void removeProjectEntry(Project project, Project.Entry entry) {
    this.remember();
    project.getEntries().remove(entry);
    this.changed();
  }

  /** Jedes Item des Projekts mit dem Bestand im aktiven Lager. Fehlendes zuerst. */
  public List<Project.Status> projectStatus(Project project) {
    List<ItemSummary> all = this.summaries("");
    List<Project.Status> result = new ArrayList<>();
    for (Project.Entry entry : project.getEntries()) {
      long have = 0;
      String itemName = entry.getKey();
      for (ItemSummary summary : all) {
        if (summary.key().equals(entry.getKey())
            || summary.name().equals(StoredItem.normalizeName(entry.getLabel()))) {
          have += summary.total();
          itemName = summary.name();
        }
      }
      int haveInt = (int) Math.min(Integer.MAX_VALUE, have);
      result.add(new Project.Status(entry, haveInt, Math.max(0, entry.getAmount() - haveInt),
          itemName));
    }
    result.sort(Comparator.comparing((Project.Status status) -> status.enough()));
    return result;
  }

  /** Was dem Projekt noch fehlt, als Text zum Einfügen. */
  public String projectMissingText(Project project) {
    StringBuilder text = new StringBuilder("Projekt " + project.getName() + ", es fehlt:");
    boolean any = false;
    for (Project.Status status : this.projectStatus(project)) {
      if (status.enough()) {
        continue;
      }
      any = true;
      text.append('\n').append("- ").append(capitalizeFirst(status.entry().getLabel()))
          .append(": ").append(StackFormat.number(status.missing())).append(" (")
          .append(StackFormat.stacks(status.missing())).append(')');
    }
    return any ? text.toString() : null;
  }

  private static String capitalizeFirst(String text) {
    return text == null || text.isEmpty() ? ""
        : text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
  }

  // ===== Export und Import =====

  /** Das aktive Lager als JSON-Text, zum Teilen. */
  public String exportActive() {
    return PRETTY.toJson(this.activeStorage());
  }

  /**
   * Fügt ein exportiertes Lager als neues Lager hinzu.
   *
   * @return das neue Lager, oder null bei ungültigem Text
   */
  public Storage importStorage(String json) {
    Storage imported;
    try {
      imported = GSON.fromJson(json, Storage.class);
    } catch (JsonParseException e) {
      return null;
    }
    if (imported == null || imported.getChests() == null) {
      return null;
    }
    this.remember();
    Storage fresh = new Storage((imported.getName() == null ? "Import" : imported.getName())
        + " (Import)");
    fresh.getChests().addAll(imported.getChests());
    if (imported.getPinned() != null) {
      fresh.getPinned().addAll(imported.getPinned());
    }
    if (imported.getMinimums() != null) {
      fresh.getMinimums().putAll(imported.getMinimums());
    }
    this.store.addStorage(fresh);
    this.store.repair();
    this.store.setActiveStorage(fresh.getId());
    this.changed();
    return fresh;
  }

  public void flush() {
    this.repository.flush();
  }

  // ===== Hilfen =====

  private void addTo(StorageChest chest, String name, String itemId, int amount) {
    this.addTo(chest, name, itemId, amount, this.isCustom(name, itemId), false);
  }

  private void addTo(StorageChest chest, String name, String itemId, int amount, boolean custom,
      boolean takeLabel) {
    StoredItem item = chest.findItem(name, itemId, custom);
    if (item == null) {
      chest.getItems().add(new StoredItem(name, itemId, amount, custom));
    } else {
      item.setAmount((int) Math.min(Integer.MAX_VALUE, (long) item.getAmount() + amount));
      if (item.getItemId() == null) {
        item.setItemId(itemId);
      }
      if (takeLabel) {
        item.setLabel(name);
      }
    }
  }

  private void cleanUp(Storage storage, StorageChest chest, StoredItem item) {
    if (item.getAmount() <= 0) {
      chest.getItems().remove(item);
    }
    if (chest.getItems().isEmpty() && chest.getName() == null && chest.getLocation() == null) {
      storage.getChests().remove(chest);
    }
  }

  private static boolean inCategory(StorageChest chest, String category) {
    return category == null || category.isEmpty()
        || (chest.getCategory() != null && chest.getCategory().equalsIgnoreCase(category));
  }

  private static String normalizeQuery(String query) {
    return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
  }

  private static boolean itemMatches(StoredItem item, String query) {
    return item.getName().contains(query)
        || (item.getItemId() != null && item.getItemId().contains(query));
  }

  private static String displayName(String key) {
    int colon = key.indexOf(':');
    return (colon >= 0 ? key.substring(colon + 1) : key).replace('_', ' ');
  }

  /** "2" vor "10": Zahlen werden als Zahlen verglichen. */
  public static int naturalCompare(String a, String b) {
    Integer numberA = parseNumber(a);
    Integer numberB = parseNumber(b);
    if (numberA != null && numberB != null) {
      int result = Integer.compare(numberA, numberB);
      return result != 0 ? result : a.trim().compareToIgnoreCase(b.trim());
    }
    if (numberA != null || numberB != null) {
      // Reine Zahlen zuerst, dann Text: eine feste Reihenfolge, auch bei gemischten Werten
      return numberA != null ? -1 : 1;
    }
    return a.trim().compareToIgnoreCase(b.trim());
  }

  private static Integer parseNumber(String value) {
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** Ein Item mit ID, dessen Name nicht der normale Name dieses Items ist, ist umbenannt. */
  private boolean isCustom(String name, String itemId) {
    if (itemId == null) {
      return false;
    }
    String vanilla = this.resolveId(name);
    return !itemId.equals(vanilla) && !itemId.equals("minecraft:" + name.replace(' ', '_'));
  }

  private StorageChest findChestWith(Storage storage, String name, String itemId) {
    for (StorageChest chest : storage.getChests()) {
      if (chest.findItem(name, itemId, false) != null) {
        return chest;
      }
    }
    return null;
  }

  private String resolveId(String name) {
    try {
      return this.itemIdResolver.apply(name);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** Merkt sich den Stand vor einer Änderung für "Rückgängig". */
  private void remember() {
    this.undoStack.addFirst(GSON.toJson(this.store));
    while (this.undoStack.size() > MAX_UNDO) {
      this.undoStack.removeLast();
    }
  }

  private void changed() {
    this.revision++;
    this.repository.saveAsync(this.store);
  }
}
