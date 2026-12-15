package de.amando.lagermod.core.schematic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Die Schematics im "schematics"-Ordner von Minecraft (dort speichert auch Litematica).
 * Es zählen nur .litematic und .schematic. Ein Bild mit gleichem Namen (.png/.jpg) ist das
 * Vorschaubild.
 */
public final class SchematicLibrary {

  public static final List<String> EXTENSIONS = List.of(".litematic", ".schematic", ".schem");
  private static final List<String> IMAGE_EXTENSIONS = List.of(".png", ".jpg", ".jpeg");

  private static final Path FOLDER = Paths.get("schematics");
  private static final Map<String, Cached> COUNTS = new HashMap<>();

  private SchematicLibrary() {
  }

  public static Path folder() {
    return FOLDER.toAbsolutePath().normalize();
  }

  /** Alle Schematics, neueste zuerst. Unterordner werden mit durchsucht (max. 3 tief). */
  public static List<Path> list() {
    List<Path> result = new ArrayList<>();
    Path folder = folder();
    if (!Files.isDirectory(folder)) {
      return result;
    }
    try (Stream<Path> files = Files.walk(folder, 3)) {
      files.filter(Files::isRegularFile).filter(SchematicLibrary::isSchematic)
          .forEach(result::add);
    } catch (IOException | RuntimeException ignored) {
      // Ordner nicht lesbar: leere Liste
    }
    result.sort(Comparator.comparingLong(SchematicLibrary::modified).reversed());
    return result;
  }

  public static boolean isSchematic(Path file) {
    String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
    return EXTENSIONS.stream().anyMatch(name::endsWith);
  }

  /** Name ohne Endung, z. B. "villa". */
  public static String baseName(Path file) {
    String name = file.getFileName().toString();
    int dot = name.lastIndexOf('.');
    return dot > 0 ? name.substring(0, dot) : name;
  }

  /** Anzeigename: "villa" → "Villa". */
  public static String displayName(Path file) {
    String base = baseName(file).replace('_', ' ').replace('-', ' ').trim();
    return base.isEmpty() ? base : base.substring(0, 1).toUpperCase(Locale.ROOT)
        + base.substring(1);
  }

  /** Bild mit gleichem Namen neben der Datei, oder null. */
  public static Path imageFor(Path file) {
    Path parent = file.getParent();
    if (parent == null) {
      return null;
    }
    String base = baseName(file);
    for (String extension : IMAGE_EXTENSIONS) {
      for (String candidate : new String[] {base + extension,
          base + extension.toUpperCase(Locale.ROOT)}) {
        Path image = parent.resolve(candidate);
        if (Files.isRegularFile(image)) {
          return image;
        }
      }
    }
    return null;
  }

  public static long modified(Path file) {
    try {
      return Files.getLastModifiedTime(file).toMillis();
    } catch (IOException e) {
      return 0L;
    }
  }

  public static long size(Path file) {
    try {
      return Files.size(file);
    } catch (IOException e) {
      return 0L;
    }
  }

  /** Materialliste der Datei; wird nur neu gezählt, wenn sich die Datei geändert hat. */
  public static synchronized Map<String, Integer> counts(Path file) throws IOException {
    String key = file.toAbsolutePath().toString();
    long modified = modified(file);
    Cached cached = COUNTS.get(key);
    if (cached != null && cached.modified == modified) {
      return cached.counts;
    }
    Map<String, Integer> counts = SchematicReader.countItems(file);
    COUNTS.put(key, new Cached(modified, counts));
    return counts;
  }

  /** Kopiert eine gewählte Schematic in den Ordner. Gibt die neue Datei zurück. */
  public static Path importSchematic(Path source) throws IOException {
    if (!isSchematic(source)) {
      throw new IOException("Nur .litematic und .schematic");
    }
    Files.createDirectories(folder());
    Path target = folder().resolve(source.getFileName().toString());
    if (source.toAbsolutePath().normalize().equals(target)) {
      return target;
    }
    // Gleicher Name schon da: nicht überschreiben, sondern "_2", "_3" ... anhängen
    String base = baseName(source);
    String name = source.getFileName().toString();
    String extension = name.substring(base.length());
    for (int i = 2; Files.exists(target) && i < 1000; i++) {
      target = folder().resolve(base + "_" + i + extension);
    }
    Files.copy(source, target);
    return target;
  }

  /** Kopiert ein gewähltes Bild als Vorschaubild neben die Schematic. */
  public static Path setImage(Path schematic, Path image) throws IOException {
    String name = image.getFileName().toString().toLowerCase(Locale.ROOT);
    String extension = IMAGE_EXTENSIONS.stream().filter(name::endsWith).findFirst()
        .orElseThrow(() -> new IOException("Nur .png oder .jpg"));
    Path old = imageFor(schematic);
    Path target = schematic.getParent().resolve(baseName(schematic)
        + (extension.equals(".jpeg") ? ".jpg" : extension));
    Files.copy(image, target, StandardCopyOption.REPLACE_EXISTING);
    if (old != null && !old.equals(target)) {
      Files.deleteIfExists(old);
    }
    return target;
  }

  /** Öffnet den Ordner im Explorer (Windows), Finder (Mac) oder Dateimanager (Linux). */
  public static void openFolder() throws IOException {
    Files.createDirectories(folder());
    String path = folder().toString();
    String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    ProcessBuilder builder;
    if (os.contains("win")) {
      builder = new ProcessBuilder("explorer.exe", path);
    } else if (os.contains("mac")) {
      builder = new ProcessBuilder("open", path);
    } else {
      builder = new ProcessBuilder("xdg-open", path);
    }
    builder.start();
  }

  private record Cached(long modified, Map<String, Integer> counts) {
  }
}
