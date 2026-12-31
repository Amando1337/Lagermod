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

  public static final List<String> EXTENSIONS = List.of(".litematic", ".schematic", ".schem", ".nbt");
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

  /** Endung des Bildes, das LagerMod selbst macht (ProSchematicTool nimmt nur "<name>.png"). */
  public static final String OWN_IMAGE = ".lagermod.png";

  /** Woher das Bild kommt. */
  public enum ImageSource { OWN, LAGERMOD, PRO_SCHEMATIC_TOOL }

  /**
   * Bild mit gleichem Namen neben der Datei, oder null. Ein eigenes oder von ProSchematicTool
   * gespeichertes Bild ("name.png") hat Vorrang vor dem Bild von LagerMod ("name.lagermod.png").
   */
  public static Path imageFor(Path file) {
    Path image = userImageFor(file);
    return image != null ? image : ownImageFor(file);
  }

  /** Das Bild, das LagerMod gemacht hat, oder null. */
  public static Path ownImageFor(Path file) {
    Path parent = file.getParent();
    if (parent == null) {
      return null;
    }
    Path own = parent.resolve(file.getFileName() + OWN_IMAGE);
    return Files.isRegularFile(own) ? own : null;
  }

  /**
   * Woher das Bild kommt: von LagerMod, von ProSchematicTool (speichert Datei und Bild zusammen,
   * also fast zur selben Zeit) oder ein eigenes. Null ohne Bild.
   */
  public static ImageSource imageSource(Path file) {
    Path image = imageFor(file);
    if (image == null) {
      return null;
    }
    if (image.getFileName().toString().endsWith(OWN_IMAGE)) {
      return ImageSource.LAGERMOD;
    }
    if (Math.abs(modified(image) - modified(file)) <= 60_000L || looksLikeProSchematicTool(image)) {
      return ImageSource.PRO_SCHEMATIC_TOOL;
    }
    return ImageSource.OWN;
  }

  private static final Map<String, Boolean> PRO_CHECK = new HashMap<>();

  /**
   * ProSchematicTool speichert sein Bild auch beim Ansehen, also oft lange nach der Datei.
   * Seine Bilder haben oben links immer denselben lila Verlauf (0x3B2A5C): daran erkennen.
   */
  private static synchronized boolean looksLikeProSchematicTool(Path image) {
    String key = image.toAbsolutePath() + "@" + modified(image);
    Boolean known = PRO_CHECK.get(key);
    if (known != null) {
      return known;
    }
    boolean result = false;
    try {
      java.awt.image.BufferedImage read = javax.imageio.ImageIO.read(image.toFile());
      if (read != null) {
        int rgb = read.getRGB(0, 0);
        result = Math.abs(((rgb >> 16) & 0xFF) - 0x3B) <= 3
            && Math.abs(((rgb >> 8) & 0xFF) - 0x2A) <= 3 && Math.abs((rgb & 0xFF) - 0x5C) <= 3;
      }
    } catch (Exception | LinkageError ignored) {
      // nicht lesbar: dann eben "eigenes Bild"
    }
    PRO_CHECK.put(key, result);
    return result;
  }

  private static Path userImageFor(Path file) {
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

  /** Kopiert eine gewählte Schematic (und ein Bild mit gleichem Namen daneben) in den Ordner. */
  public static Path importSchematic(Path source) throws IOException {
    if (!isSchematic(source)) {
      throw new IOException("Nur .litematic, .schematic, .schem und .nbt");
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
    // Liegt beim Original ein Bild mit gleichem Namen, kommt es mit
    Path image = imageFor(source);
    if (image != null) {
      String imageName = image.getFileName().toString();
      Path imageTarget = folder().resolve(baseName(target)
          + imageName.substring(baseName(image).length()));
      if (!Files.exists(imageTarget)) {
        Files.copy(image, imageTarget);
      }
    }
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

  /** Ordner für gespeicherte Schematics: Downloads\LagerMod-Schematics. */
  public static Path exportFolder() {
    Path home = Paths.get(System.getProperty("user.home", "."));
    Path downloads = home.resolve("Downloads");
    return (Files.isDirectory(downloads) ? downloads : home).resolve("LagerMod-Schematics");
  }

  /** Kopiert die Schematic (und ihr Bild) in den Speichern-Ordner. Nichts wird überschrieben. */
  public static Path export(Path schematic) throws IOException {
    Path folder = exportFolder();
    Files.createDirectories(folder);
    String base = baseName(schematic);
    String extension = schematic.getFileName().toString().substring(base.length());
    Path image = imageFor(schematic);
    String imageExtension = image == null ? "" : image.getFileName().toString()
        .substring(baseName(image).length());
    String name = base;
    for (int i = 2; (Files.exists(folder.resolve(name + extension))
        || (image != null && Files.exists(folder.resolve(name + imageExtension)))) && i < 1000;
        i++) {
      name = base + "_" + i;
    }
    Path target = folder.resolve(name + extension);
    Files.copy(schematic, target);
    if (image != null) {
      Files.copy(image, folder.resolve(name + imageExtension));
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
