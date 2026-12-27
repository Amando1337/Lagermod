package de.amando.lagermod.core.item;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.labymod.api.Laby;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.TranslatableComponent;
import net.labymod.api.client.component.serializer.plain.PlainTextComponentSerializer;
import net.labymod.api.client.resources.ResourceLocation;
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.client.world.item.ItemStackFactory;
import net.labymod.api.client.world.item.VanillaItem;
import net.labymod.api.client.world.item.VanillaItems;
import net.labymod.api.util.I18n;

/**
 * Löst freitextliche Itemnamen zu Minecraft-ItemStacks auf.
 * Indexiert alle Vanilla-Items der aktuellen Version inkl. lokalisierter Namen
 * (DE/EN über item.minecraft.* / block.minecraft.*).
 */
public final class ItemNames {

  private static final String ALIAS_FILE = "/assets/kistenlagermod/item_aliases.txt";

  private static final Map<String, VanillaItem> BY_PATH = new HashMap<>();
  private static final Map<String, String> LOOKUP = new HashMap<>();
  private static final Map<String, Integer> LOOKUP_PRIORITY = new HashMap<>();
  private static final Map<String, ItemStack> CACHE = new HashMap<>();
  private static long lastTranslationTry;

  private static volatile boolean pathIndexReady;
  private static volatile boolean translationIndexReady;

  private ItemNames() {
  }

  public static ItemStack resolve(String rawName) {
    ensureIndex();
    String key = rawName == null ? "" : rawName.trim().toLowerCase(Locale.ROOT);
    if (key.isEmpty()) {
      return placeholder();
    }

    ItemStack cached = CACHE.get(key);
    if (cached != null) {
      return cached;
    }

    ItemStack resolved = resolveUncached(key);
    CACHE.put(key, resolved);
    return resolved;
  }

  private static void ensureIndex() {
    if (!pathIndexReady) {
      synchronized (ItemNames.class) {
        if (!pathIndexReady) {
          buildPathIndex();
          loadAliases();
          pathIndexReady = true;
        }
      }
    }
    // Übersetzungen erst wenn Language geladen ist – ggf. mehrfach versuchen
    // Nicht bei jedem Aufruf neu versuchen: das liest alle Items und macht große Listen langsam
    long now = System.currentTimeMillis();
    if (!translationIndexReady && now - lastTranslationTry > 5000L) {
      synchronized (ItemNames.class) {
        if (!translationIndexReady) {
          lastTranslationTry = now;
          int added = indexLocalizedNames();
          if (added >= 50) {
            translationIndexReady = true;
            CACHE.clear();
          }
        }
      }
    }
  }

  private static void buildPathIndex() {
    // Alle für die aktuelle Version verfügbaren Vanilla-Items
    List<VanillaItem> items = VanillaItems.findItems(VanillaItem::isAvailable);
    if (items.isEmpty()) {
      items = VanillaItems.findItems(item -> true);
    }

    for (VanillaItem item : items) {
      ResourceLocation id = item.identifier();
      if (id == null) {
        continue;
      }
      String namespace = id.getNamespace();
      String path = id.getPath();
      if (path == null || path.isEmpty() || "air".equals(path)) {
        continue;
      }
      // Fokus Minecraft; andere Namespaces trotzdem per ID erreichbar
      if ("minecraft".equals(namespace)) {
        BY_PATH.put(path, item);
      }

      int prio = priorityFor(path);
      putLookup(path, path, prio);
      putLookup(path.replace("_", ""), path, prio);
      putLookup(namespace + ":" + path, path, prio + 5);

      String shortName = stripKnownSuffix(path);
      if (shortName != null && !shortName.equals(path)) {
        putLookup(shortName, path, prio);
        putLookup(shortName.replace("_", ""), path, prio);
      }
    }
  }

  /**
   * Indexiert Anzeigenamen aus der aktiven Minecraft-Sprache
   * (z.B. "Goldbarren", "Diamond Sword", …).
   *
   * @return Anzahl neu indexierter Namen
   */
  private static int indexLocalizedNames() {
    int added = 0;
    ItemStackFactory factory = null;
    try {
      factory = Laby.references().itemStackFactory();
    } catch (Exception ignored) {
    }

    for (Map.Entry<String, VanillaItem> entry : BY_PATH.entrySet()) {
      String path = entry.getKey();
      int prio = 185;

      // Aktive Spiele-Sprache (DE oder EN) über I18n
      if (indexTranslationKey("item.minecraft." + path, path, prio)) {
        added++;
      }
      if (indexTranslationKey("block.minecraft." + path, path, prio)) {
        added++;
      }
      // Ältere / alternative Keys
      if (indexTranslationKey("item.minecraft." + path + ".name", path, prio - 5)) {
        added++;
      }
      if (indexTranslationKey("tile.minecraft." + path + ".name", path, prio - 5)) {
        added++;
      }
      // EN-Anzeigename aus Registry-Pfad (z.B. gold_ingot → "Gold Ingot")
      if (indexNormalizedName(pathToEnglishDisplay(path), path, 160)) {
        added++;
      }

      // Fallback: DisplayName vom ItemStack (falls i18n-Key anders lautet)
      if (factory != null) {
        try {
          ItemStack stack = factory.create(entry.getValue());
          if (isValid(stack)) {
            Component component = stack.getDisplayName();
            if (component != null) {
              String plain = readableName(stack);
              if (indexNormalizedName(plain, path, 175)) {
                added++;
              }
            }
          }
        } catch (Exception ignored) {
        }
      }
    }
    return added;
  }

  private static boolean indexTranslationKey(String key, String path, int priority) {
    try {
      if (!I18n.has(key)) {
        return false;
      }
      String translation = I18n.getTranslation(key);
      if (translation == null || translation.isEmpty() || translation.equals(key)) {
        return false;
      }
      return indexNormalizedName(translation, path, priority);
    } catch (Exception ignored) {
      return false;
    }
  }

  private static boolean indexNormalizedName(String name, String path, int priority) {
    String normalized = normalizeLookup(name);
    if (normalized.isEmpty() || normalized.equals(path)) {
      return false;
    }
    boolean wasNew = !LOOKUP.containsKey(normalized);
    putLookup(normalized, path, priority);
    putLookup(normalized.replace("_", ""), path, priority);
    // auch Variante mit Leerzeichen entfernt bereits in normalizeLookup
    return wasNew;
  }

  /** gold_ingot → "Gold Ingot" für EN-Freitext-Suche */
  private static String pathToEnglishDisplay(String path) {
    if (path == null || path.isEmpty()) {
      return "";
    }
    String[] parts = path.split("_");
    StringBuilder sb = new StringBuilder(path.length() + 8);
    for (String part : parts) {
      if (part.isEmpty()) {
        continue;
      }
      if (sb.length() > 0) {
        sb.append(' ');
      }
      sb.append(Character.toUpperCase(part.charAt(0)));
      if (part.length() > 1) {
        sb.append(part.substring(1));
      }
    }
    return sb.toString();
  }

  private static String normalizeLookup(String value) {
    if (value == null) {
      return "";
    }
    String s = stripFormatting(value).toLowerCase(Locale.ROOT).trim();
    // Deutsche Umlaute vor dem Strippen umschreiben, sonst gehen Treffer verloren
    s = s
        .replace("ä", "ae")
        .replace("ö", "oe")
        .replace("ü", "ue")
        .replace("ß", "ss")
        .replace("æ", "ae")
        .replace("ø", "oe");
    s = s.replace(' ', '_').replace('-', '_');
    // Klammern/Sonderzeichen aus Anzeigenamen entfernen
    s = s.replaceAll("[^a-z0-9_:]", "");
    return s;
  }

  private static String stripFormatting(String value) {
    if (value == null) {
      return "";
    }
    // §-Farbcodes und Ampersand-Codes
    return value.replaceAll("§.", "").replaceAll("&[0-9a-fk-or]", "");
  }

  private static int priorityFor(String path) {
    if (path.endsWith("_ingot")) {
      return 100;
    }
    if (!path.contains("_")) {
      return 90;
    }
    if (path.endsWith("_block")) {
      return 70;
    }
    if (path.endsWith("_ore")) {
      return 60;
    }
    if (path.endsWith("_nugget")) {
      return 40;
    }
    if (path.endsWith("_log") || path.endsWith("_planks")) {
      return 50;
    }
    return 30;
  }

  private static String stripKnownSuffix(String path) {
    String[] suffixes = {
        "_ingot", "_nugget", "_block", "_ore", "_log", "_planks", "_slab", "_stairs",
        "_wall", "_fence", "_door", "_trapdoor", "_button", "_pressure_plate",
        "_boat", "_chest_boat", "_sign", "_hanging_sign", "_sapling", "_leaves",
        "_spawn_egg", "_bucket", "_sword", "_pickaxe", "_axe", "_shovel", "_hoe",
        "_helmet", "_chestplate", "_leggings", "_boots", "_horse_armor"
    };
    for (String suffix : suffixes) {
      if (path.endsWith(suffix) && path.length() > suffix.length()) {
        return path.substring(0, path.length() - suffix.length());
      }
    }
    return null;
  }

  private static void putLookup(String key, String path, int priority) {
    if (key == null || key.isEmpty() || path == null || path.isEmpty()) {
      return;
    }
    Integer existing = LOOKUP_PRIORITY.get(key);
    if (existing != null && existing >= priority) {
      return;
    }
    LOOKUP.put(key, path);
    LOOKUP_PRIORITY.put(key, priority);
  }

  private static void alias(String from, String toPath) {
    String key = normalizeLookup(from);
    putLookup(key, toPath, 200);
    putLookup(key.replace("_", ""), toPath, 200);
  }

  /**
   * Lädt die Kurznamen (DE/EN, alte IDs) aus {@code assets/kistenlagermod/item_aliases.txt}.
   * Format: eine Zeile pro Alias, {@code name=minecraft_pfad}, # leitet Kommentare ein.
   */
  private static void loadAliases() {
    try (InputStream stream = ItemNames.class.getResourceAsStream(ALIAS_FILE)) {
      if (stream == null) {
        return;
      }
      BufferedReader reader = new BufferedReader(
          new InputStreamReader(stream, StandardCharsets.UTF_8));
      String line;
      while ((line = reader.readLine()) != null) {
        line = line.trim();
        if (line.isEmpty() || line.startsWith("#")) {
          continue;
        }
        int split = line.indexOf('=');
        if (split > 0 && split < line.length() - 1) {
          alias(line.substring(0, split), line.substring(split + 1));
        }
      }
    } catch (IOException ignored) {
      // Ohne Aliase funktionieren Registry- und Sprachnamen weiterhin
    }
  }

  /**
   * Liefert die Minecraft-ID ("minecraft:diamond") nur bei einem eindeutigen Treffer.
   * Anders als {@link #resolve(String)} wird hier nicht unscharf gesucht, damit eigene
   * Servernamen nicht versehentlich mit einem Vanilla-Item zusammengelegt werden.
   */
  public static String resolveExactId(String rawName) {
    ensureIndex();
    String key = normalizeLookup(rawName);
    if (key.isEmpty()) {
      return null;
    }
    String namespace = "minecraft";
    if (key.contains(":")) {
      String[] parts = key.split(":", 2);
      namespace = parts[0];
      key = parts[1];
    }
    String path = firstNonNull(
        LOOKUP.get(key),
        LOOKUP.get(key.replace("_", "")),
        BY_PATH.containsKey(key) ? key : null
    );
    return path == null ? null : namespace + ":" + path;
  }

  private static ItemStack resolveUncached(String key) {
    ItemStackFactory factory = Laby.references().itemStackFactory();

    String path = key;
    String namespace = "minecraft";
    if (path.contains(":")) {
      String[] parts = path.split(":", 2);
      namespace = parts[0];
      path = parts[1];
    }

    // Lookup-Keys: mit _ und ohne, sowie normalisierte Form (inkl. Umlaute→ae/oe/ue)
    String underscored = path.replace(' ', '_').replace('-', '_').toLowerCase(Locale.ROOT);
    String compact = underscored.replace("_", "");
    String normalized = normalizeLookup(path);
    String normalizedCompact = normalized.replace("_", "");

    String mapped = firstNonNull(
        LOOKUP.get(underscored),
        LOOKUP.get(compact),
        LOOKUP.get(normalized),
        LOOKUP.get(normalizedCompact),
        LOOKUP.get(normalizeLookup(underscored)),
        BY_PATH.containsKey(underscored) ? underscored : null,
        BY_PATH.containsKey(normalized) ? normalized : null
    );

    if (mapped != null) {
      ItemStack stack = createFromPath(factory, namespace, mapped);
      if (isValid(stack)) {
        return stack;
      }
    }

    ItemStack stack = tryCreate(factory, namespace, underscored);
    if (isValid(stack)) {
      return stack;
    }

    String[] suffixes = {
        "_ingot", "_block", "_ore", "_nugget", "_log", "_planks", "_dust",
        "_shard", "_scrap", "_seeds", "_bucket", "_spawn_egg"
    };
    for (String suffix : suffixes) {
      if (underscored.endsWith(suffix)) {
        continue;
      }
      stack = createFromPath(factory, namespace, underscored + suffix);
      if (isValid(stack)) {
        return stack;
      }
    }

    String fuzzy = fuzzyFindPath(underscored);
    if (fuzzy != null) {
      stack = createFromPath(factory, namespace, fuzzy);
      if (isValid(stack)) {
        return stack;
      }
    }

    return placeholder();
  }

  @SafeVarargs
  private static <T> T firstNonNull(T... values) {
    for (T value : values) {
      if (value != null) {
        return value;
      }
    }
    return null;
  }

  private static String fuzzyFindPath(String query) {
    String compact = query.replace("_", "");
    String best = null;
    int bestScore = Integer.MIN_VALUE;

    for (String path : BY_PATH.keySet()) {
      int score = scoreMatch(query, compact, path);
      if (score > bestScore) {
        bestScore = score;
        best = path;
      }
    }

    // Auch lokalisierte Lookup-Keys durchsuchen
    for (Map.Entry<String, String> entry : LOOKUP.entrySet()) {
      int score = scoreMatch(query, compact, entry.getKey());
      if (score > bestScore) {
        bestScore = score;
        best = entry.getValue();
      }
    }

    return bestScore >= 50 ? best : null;
  }

  private static int scoreMatch(String query, String compactQuery, String path) {
    String compactPath = path.replace("_", "");
    if (path.equals(query)) {
      return 1000 + priorityFor(path);
    }
    if (compactPath.equals(compactQuery)) {
      return 900 + priorityFor(path);
    }
    if (path.startsWith(query + "_") || path.endsWith("_" + query)) {
      return 200 + priorityFor(path) - Math.min(path.length(), 80);
    }
    if (compactPath.startsWith(compactQuery) || compactPath.endsWith(compactQuery)) {
      return 150 + priorityFor(path) - Math.min(path.length(), 80);
    }
    if (query.length() >= 4 && path.contains(query)) {
      return 80 + priorityFor(path) - Math.min(path.length(), 80);
    }
    if (compactQuery.length() >= 4 && compactPath.contains(compactQuery)) {
      return 60 + priorityFor(path) - Math.min(path.length(), 80);
    }
    return Integer.MIN_VALUE;
  }

  private static ItemStack createFromPath(ItemStackFactory factory, String namespace, String path) {
    VanillaItem vanilla = BY_PATH.get(path);
    if (vanilla == null) {
      try {
        vanilla = VanillaItems.findItem(ResourceLocation.create(namespace, path));
      } catch (Exception ignored) {
      }
    }
    if (vanilla != null) {
      try {
        ItemStack stack = factory.create(vanilla);
        if (isValid(stack)) {
          return stack;
        }
      } catch (Exception ignored) {
      }
    }
    return tryCreate(factory, namespace, path);
  }

  private static ItemStack tryCreate(ItemStackFactory factory, String namespace, String path) {
    try {
      return factory.create(namespace, path);
    } catch (Exception ignored) {
      return null;
    }
  }

  private static boolean isValid(ItemStack stack) {
    return stack != null && !stack.isAir();
  }

  /** Übersetzungsschlüssel wie "block.minecraft.glass" statt eines lesbaren Namens. */
  private static final java.util.regex.Pattern KEY_PATTERN =
      java.util.regex.Pattern.compile("^[a-z0-9_]+\\.[a-z0-9_]+\\.[a-z0-9_./]+$");

  /**
   * Der Name, den Minecraft für das Item anzeigt, also z. B. "Glas" statt
   * "block.minecraft.glass". Groß- und Kleinschreibung bleiben erhalten.
   */
  public static String readableName(ItemStack stack) {
    if (stack == null) {
      return "";
    }
    Component component = stack.getDisplayName();
    String text = "";
    if (component != null) {
      try {
        text = Laby.labyAPI().renderPipeline().componentRenderer().plainSerializer()
            .serialize(component);
      } catch (Exception ignored) {
        text = PlainTextComponentSerializer.plainText().serialize(component);
      }
    }
    text = stripFormatting(text == null ? "" : text).trim();
    if (!text.isEmpty() && !KEY_PATTERN.matcher(text).matches()) {
      return text;
    }
    String key = component instanceof TranslatableComponent translatable
        ? translatable.getKey() : text;
    try {
      if (key != null && !key.isEmpty() && I18n.has(key)) {
        String translation = I18n.getTranslation(key);
        if (translation != null && !translation.isBlank() && !translation.equals(key)) {
          return translation;
        }
      }
    } catch (Exception ignored) {
    }
    try {
      return pathToEnglishDisplay(stack.getAsItem().getIdentifier().getPath());
    } catch (Exception ignored) {
      return text;
    }
  }

  /** Hat das Item einen eigenen Namen (z. B. vom Server), statt des normalen Minecraft-Namens? */
  public static boolean hasCustomName(ItemStack stack) {
    if (stack == null || stack.getDisplayName() == null) {
      return false;
    }
    return !(stack.getDisplayName() instanceof TranslatableComponent);
  }

  public static ItemStack placeholder() {
    ensureIndex();
    try {
      ItemStack chest = Laby.references().itemStackFactory().create(VanillaItems.CHEST);
      if (isValid(chest)) {
        return chest;
      }
    } catch (Exception ignored) {
    }
    return Laby.references().itemStackFactory().create("minecraft", "chest");
  }
}
