package de.amando.lagermod.core.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.labymod.api.util.logging.Logging;

/**
 * Liest und schreibt die Lagerdatei.
 *
 * <ul>
 *   <li>Schreibt erst in eine Temp-Datei und benennt sie dann um. Ein Absturz beim Schreiben
 *   kann die Lagerdatei so nicht zerstören.</li>
 *   <li>Legt bei jedem Spielstart ein Backup an und behält die letzten 5.</li>
 *   <li>Übernimmt beim ersten Start die alte Datei {@code config/labymod/kistenlager.json}.</li>
 * </ul>
 */
public final class LagerRepository {

  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
  private static final int MAX_BACKUPS = 5;
  private static final String FILE_NAME = "lager.json";

  private final Logging logger;
  private final Path directory;
  private final Path dataFile;
  private final Path backupDirectory;
  private final Path legacyFile;

  private final Object writeLock = new Object();
  private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(runnable -> {
    Thread thread = new Thread(runnable, "LagerMod-IO");
    thread.setDaemon(true);
    return thread;
  });

  /** Neuester noch nicht geschriebener Stand, oder null. */
  private volatile String pendingJson;

  public LagerRepository(Logging logger, Path directory, Path legacyFile) {
    this.logger = logger;
    this.directory = directory;
    this.dataFile = directory.resolve(FILE_NAME);
    this.backupDirectory = directory.resolve("backups");
    this.legacyFile = legacyFile;
  }

  /** Lädt synchron. Wird beim Start aufgerufen, bevor Fenster oder HUD Daten lesen. */
  public LagerStore load() {
    try {
      Files.createDirectories(this.directory);
    } catch (IOException e) {
      this.logger.error("Lager-Ordner konnte nicht angelegt werden: " + this.directory, e);
    }

    if (Files.exists(this.dataFile)) {
      LagerStore store = this.read(this.dataFile);
      if (store != null) {
        this.createBackup();
        store.repair();
        return store;
      }
      this.quarantineBrokenFile();
      LagerStore fromBackup = this.loadNewestBackup();
      if (fromBackup != null) {
        fromBackup.repair();
        this.saveNow(fromBackup);
        return fromBackup;
      }
    }

    LagerStore store = new LagerStore();
    if (this.legacyFile != null && Files.exists(this.legacyFile)) {
      int migrated = this.migrateLegacy(store);
      this.logger.info("Alte Lagerdatei übernommen: " + migrated + " Einträge");
    }
    store.repair();
    this.saveNow(store);
    return store;
  }

  /** Speichert im Hintergrund. Die Daten werden sofort hier im Aufrufer-Thread kopiert. */
  public void saveAsync(LagerStore store) {
    this.pendingJson = GSON.toJson(store);
    this.ioExecutor.execute(this::writePending);
  }

  /** Speichert sofort im aufrufenden Thread. */
  public void saveNow(LagerStore store) {
    this.pendingJson = GSON.toJson(store);
    this.writePending();
  }

  /** Schreibt einen evtl. noch offenen Stand. Für das Beenden des Spiels. */
  public void flush() {
    this.ioExecutor.shutdown();
    try {
      this.ioExecutor.awaitTermination(2, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    this.writePending();
  }

  private void writePending() {
    synchronized (this.writeLock) {
      String json = this.pendingJson;
      if (json == null) {
        return;
      }
      this.pendingJson = null;
      try {
        Files.createDirectories(this.directory);
        Path temp = this.directory.resolve(FILE_NAME + ".tmp");
        Files.writeString(temp, json, StandardCharsets.UTF_8);
        try {
          Files.move(temp, this.dataFile, StandardCopyOption.REPLACE_EXISTING,
              StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
          Files.move(temp, this.dataFile, StandardCopyOption.REPLACE_EXISTING);
        }
      } catch (IOException e) {
        this.logger.error("Lager konnte nicht gespeichert werden", e);
      }
    }
  }

  private LagerStore read(Path file) {
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      LagerStore store = GSON.fromJson(reader, LagerStore.class);
      if (store == null || store.getStorages() == null) {
        return null;
      }
      return store;
    } catch (IOException | JsonParseException e) {
      this.logger.error("Lagerdatei ist beschädigt: " + file, e);
      return null;
    }
  }

  private void createBackup() {
    try {
      Files.createDirectories(this.backupDirectory);
      String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
      Files.copy(this.dataFile, this.backupDirectory.resolve("lager-" + stamp + ".json"),
          StandardCopyOption.REPLACE_EXISTING);

      List<Path> backups = this.listBackups();
      for (int i = MAX_BACKUPS; i < backups.size(); i++) {
        Files.deleteIfExists(backups.get(i));
      }
    } catch (IOException e) {
      this.logger.error("Backup der Lagerdatei fehlgeschlagen", e);
    }
  }

  /** Backups, neuestes zuerst. */
  private List<Path> listBackups() throws IOException {
    if (!Files.isDirectory(this.backupDirectory)) {
      return new ArrayList<>();
    }
    try (Stream<Path> files = Files.list(this.backupDirectory)) {
      List<Path> backups = new ArrayList<>(files
          .filter(path -> path.getFileName().toString().startsWith("lager-"))
          .filter(path -> path.getFileName().toString().endsWith(".json"))
          .toList());
      backups.sort(Comparator.comparing((Path path) -> path.getFileName().toString()).reversed());
      return backups;
    }
  }

  private LagerStore loadNewestBackup() {
    try {
      for (Path backup : this.listBackups()) {
        LagerStore store = this.read(backup);
        if (store != null) {
          this.logger.warn("Lager aus Backup wiederhergestellt: " + backup.getFileName());
          return store;
        }
      }
    } catch (IOException e) {
      this.logger.error("Backups konnten nicht gelesen werden", e);
    }
    return null;
  }

  private void quarantineBrokenFile() {
    try {
      String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
      Files.move(this.dataFile, this.directory.resolve("lager-kaputt-" + stamp + ".json"),
          StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      this.logger.error("Beschädigte Lagerdatei konnte nicht beiseitegelegt werden", e);
    }
  }

  /** Übernimmt das Format von Version 1.0.0. Die alte Datei bleibt unverändert liegen. */
  private int migrateLegacy(LagerStore store) {
    Type type = new TypeToken<Map<String, LegacyEntry>>() {}.getType();
    Map<String, LegacyEntry> entries;
    try (Reader reader = Files.newBufferedReader(this.legacyFile, StandardCharsets.UTF_8)) {
      entries = GSON.fromJson(reader, type);
    } catch (IOException | JsonParseException e) {
      this.logger.error("Alte Lagerdatei konnte nicht gelesen werden", e);
      return 0;
    }
    if (entries == null) {
      return 0;
    }

    store.repair();
    Storage storage = store.getActiveStorage();
    int count = 0;
    for (LegacyEntry entry : entries.values()) {
      if (entry == null || entry.item == null || entry.item.isBlank() || entry.amount <= 0) {
        continue;
      }
      ChestPosition position = ChestPosition.parse(entry.position);
      StorageChest chest = storage.findChest(entry.row, entry.chest, position);
      if (chest == null) {
        chest = new StorageChest(entry.row, entry.chest, position);
        storage.getChests().add(chest);
      }
      StoredItem item = chest.findItem(entry.item, null, false);
      if (item == null) {
        chest.getItems().add(new StoredItem(entry.item, null, entry.amount, false));
      } else {
        item.setAmount(item.getAmount() + entry.amount);
      }
      count++;
    }
    return count;
  }

  /** Ein Eintrag aus der alten Datei kistenlager.json. */
  private static final class LegacyEntry {
    String item;
    int amount;
    String row;
    String chest;
    String position;
  }
}
