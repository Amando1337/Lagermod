package de.amando.lagermod.core.schematic;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Liest eine .litematic- oder .schematic-Datei (nur lesen) und zählt, wie viele Items man zum
 * Bauen braucht. Luft und Blöcke, die man nicht als Item hat, zählen nicht.
 */
public final class SchematicReader {

  private static final int MAX_BYTES = 64 * 1024 * 1024;

  private SchematicReader() {
  }

  /** Ergebnis: Minecraft-Item-ID → Anzahl, größte zuerst. */
  public static Map<String, Integer> countItems(Path file) throws IOException {
    Map<String, Object> root = readNbt(file);
    Map<String, Long> counts = new HashMap<>();
    if (root.get("Regions") instanceof Map<?, ?> regions) {
      for (Object region : regions.values()) {
        if (region instanceof Map<?, ?> map) {
          countLitematicRegion(cast(map), counts);
        }
      }
    } else {
      Map<String, Object> sponge = root.get("Schematic") instanceof Map<?, ?> inner
          ? cast(inner) : root;
      if (sponge.get("Blocks") instanceof Map<?, ?> blocks) {
        // Sponge Version 3
        countSponge(cast(blocks).get("Palette"), cast(blocks).get("Data"), counts);
      } else if (sponge.get("Palette") instanceof Map<?, ?>) {
        // Sponge Version 1 und 2 (WorldEdit, oft auch als .schematic gespeichert)
        countSponge(sponge.get("Palette"), sponge.get("BlockData"), counts);
      } else if (sponge.get("Blocks") instanceof byte[] legacy) {
        // Alte MCEdit-Schematic (vor Minecraft 1.13)
        countLegacy(legacy, sponge.get("AddBlocks") instanceof byte[] add ? add : null, counts);
      } else {
        throw new IOException("Unbekanntes Schematic-Format");
      }
    }
    List<Map.Entry<String, Long>> sorted = new ArrayList<>(counts.entrySet());
    sorted.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
    Map<String, Integer> result = new LinkedHashMap<>();
    for (Map.Entry<String, Long> entry : sorted) {
      if (entry.getValue() > 0) {
        result.put(entry.getKey(), (int) Math.min(Integer.MAX_VALUE, entry.getValue()));
      }
    }
    return result;
  }

  // ===== Litematica =====

  private static void countLitematicRegion(Map<String, Object> region, Map<String, Long> counts) {
    if (!(region.get("BlockStatePalette") instanceof List<?> palette)
        || !(region.get("BlockStates") instanceof long[] states)
        || !(region.get("Size") instanceof Map<?, ?> size)) {
      return;
    }
    long volume = Math.abs(toLong(cast(size).get("x"))) * Math.abs(toLong(cast(size).get("y")))
        * Math.abs(toLong(cast(size).get("z")));
    int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.size() - 1)));
    long[] perIndex = new long[palette.size()];
    long mask = (1L << bits) - 1L;
    for (long i = 0; i < volume; i++) {
      long startOffset = i * bits;
      int startIndex = (int) (startOffset >> 6);
      int endIndex = (int) (((i + 1) * bits - 1) >> 6);
      if (endIndex >= states.length) {
        break;
      }
      int startBit = (int) (startOffset & 63);
      long value;
      if (startIndex == endIndex) {
        value = (states[startIndex] >>> startBit) & mask;
      } else {
        value = ((states[startIndex] >>> startBit) | (states[endIndex] << (64 - startBit))) & mask;
      }
      if (value < perIndex.length) {
        perIndex[(int) value]++;
      }
    }
    for (int index = 0; index < palette.size(); index++) {
      if (perIndex[index] == 0 || !(palette.get(index) instanceof Map<?, ?> entry)) {
        continue;
      }
      Object name = entry.get("Name");
      Map<String, String> properties = new HashMap<>();
      if (entry.get("Properties") instanceof Map<?, ?> props) {
        for (Map.Entry<?, ?> prop : props.entrySet()) {
          properties.put(String.valueOf(prop.getKey()), String.valueOf(prop.getValue()));
        }
      }
      addBlock(String.valueOf(name), properties, perIndex[index], counts);
    }
  }

  // ===== Sponge / WorldEdit =====

  private static void countSponge(Object paletteObject, Object dataObject,
      Map<String, Long> counts) {
    if (!(paletteObject instanceof Map<?, ?> palette) || !(dataObject instanceof byte[] data)) {
      return;
    }
    Map<Integer, String> byIndex = new HashMap<>();
    for (Map.Entry<?, ?> entry : palette.entrySet()) {
      byIndex.put((int) toLong(entry.getValue()), String.valueOf(entry.getKey()));
    }
    Map<Integer, Long> perIndex = new HashMap<>();
    int position = 0;
    while (position < data.length) {
      int value = 0;
      int shift = 0;
      while (position < data.length) {
        int b = data[position++];
        value |= (b & 0x7F) << shift;
        if ((b & 0x80) == 0) {
          break;
        }
        shift += 7;
      }
      perIndex.merge(value, 1L, Long::sum);
    }
    for (Map.Entry<Integer, Long> entry : perIndex.entrySet()) {
      String state = byIndex.get(entry.getKey());
      if (state == null) {
        continue;
      }
      String name = state;
      Map<String, String> properties = new HashMap<>();
      int bracket = state.indexOf('[');
      if (bracket >= 0) {
        name = state.substring(0, bracket);
        String inside = state.substring(bracket + 1, state.endsWith("]")
            ? state.length() - 1 : state.length());
        for (String pair : inside.split(",")) {
          int eq = pair.indexOf('=');
          if (eq > 0) {
            properties.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
          }
        }
      }
      addBlock(name, properties, entry.getValue(), counts);
    }
  }

  // ===== Alte MCEdit-Schematic =====

  private static void countLegacy(byte[] blocks, byte[] add, Map<String, Long> counts) {
    Map<Integer, Long> perId = new HashMap<>();
    for (int i = 0; i < blocks.length; i++) {
      int id = blocks[i] & 0xFF;
      if (add != null && (i >> 1) < add.length) {
        int high = (i & 1) == 0 ? (add[i >> 1] & 0x0F) : ((add[i >> 1] >> 4) & 0x0F);
        id |= high << 8;
      }
      perId.merge(id, 1L, Long::sum);
    }
    for (Map.Entry<Integer, Long> entry : perId.entrySet()) {
      String name = LegacyIds.name(entry.getKey());
      if (name != null) {
        addBlock(name, Map.of(), entry.getValue(), counts);
      }
    }
  }

  // ===== Block → Item =====

  private static void addBlock(String rawName, Map<String, String> properties, long amount,
      Map<String, Long> counts) {
    String name = rawName.toLowerCase(Locale.ROOT);
    if (!name.contains(":")) {
      name = "minecraft:" + name;
    }
    String path = name.substring(name.indexOf(':') + 1);
    String namespace = name.substring(0, name.indexOf(':'));

    if (SKIP.contains(path)) {
      return;
    }
    // Obere Hälften von Türen, Pflanzen usw. und Bett-Köpfe nicht doppelt zählen
    if ("upper".equals(properties.get("half")) && (path.endsWith("_door")
        || TALL.contains(path))) {
      return;
    }
    if ("head".equals(properties.get("part")) && path.endsWith("_bed")) {
      return;
    }
    long each = 1;
    if (path.endsWith("_slab") && "double".equals(properties.get("type"))) {
      each = 2;
    }
    each *= countProperty(properties, "candles");
    each *= countProperty(properties, "pickles");
    each *= countProperty(properties, "eggs");
    each *= countProperty(properties, "layers");
    each *= countProperty(properties, "flower_amount");
    each *= countProperty(properties, "segment_amount");

    if (path.startsWith("potted_")) {
      add(counts, namespace + ":flower_pot", amount);
      path = path.substring("potted_".length());
      if (path.equals("azalea_bush")) {
        path = "azalea";
      } else if (path.equals("flowering_azalea_bush")) {
        path = "flowering_azalea";
      }
    }
    String mapped = RENAME.get(path);
    if (mapped != null) {
      path = mapped;
    } else {
      path = path.replace("_wall_torch", "_torch").replace("wall_torch", "torch")
          .replace("_wall_hanging_sign", "_hanging_sign").replace("_wall_sign", "_sign")
          .replace("_wall_banner", "_banner").replace("_wall_head", "_head")
          .replace("_wall_skull", "_skull").replace("_wall_fan", "_fan");
    }
    if (path.isEmpty()) {
      return;
    }
    add(counts, namespace + ":" + path, amount * each);
  }

  private static long countProperty(Map<String, String> properties, String key) {
    String value = properties.get(key);
    if (value == null) {
      return 1;
    }
    try {
      return Math.max(1, Long.parseLong(value));
    } catch (NumberFormatException e) {
      return 1;
    }
  }

  private static void add(Map<String, Long> counts, String id, long amount) {
    counts.merge(id, amount, Long::sum);
  }

  private static final java.util.Set<String> SKIP = java.util.Set.of(
      "air", "cave_air", "void_air", "structure_void", "piston_head", "moving_piston", "fire",
      "soul_fire", "nether_portal", "end_portal", "end_gateway", "bubble_column", "water",
      "lava", "frosted_ice", "barrier", "light", "tripwire_hook_attached");

  private static final java.util.Set<String> TALL = java.util.Set.of(
      "tall_grass", "large_fern", "sunflower", "lilac", "rose_bush", "peony", "tall_seagrass",
      "pitcher_plant", "small_dripleaf");

  private static final Map<String, String> RENAME = Map.ofEntries(
      Map.entry("redstone_wire", "redstone"),
      Map.entry("tripwire", "string"),
      Map.entry("potatoes", "potato"),
      Map.entry("carrots", "carrot"),
      Map.entry("beetroots", "beetroot_seeds"),
      Map.entry("wheat", "wheat_seeds"),
      Map.entry("cocoa", "cocoa_beans"),
      Map.entry("sweet_berry_bush", "sweet_berries"),
      Map.entry("melon_stem", "melon_seeds"),
      Map.entry("attached_melon_stem", "melon_seeds"),
      Map.entry("pumpkin_stem", "pumpkin_seeds"),
      Map.entry("attached_pumpkin_stem", "pumpkin_seeds"),
      Map.entry("bamboo_sapling", "bamboo"),
      Map.entry("kelp_plant", "kelp"),
      Map.entry("cave_vines", "glow_berries"),
      Map.entry("cave_vines_plant", "glow_berries"),
      Map.entry("twisting_vines_plant", "twisting_vines"),
      Map.entry("weeping_vines_plant", "weeping_vines"),
      Map.entry("big_dripleaf_stem", "big_dripleaf"),
      Map.entry("torchflower_crop", "torchflower_seeds"),
      Map.entry("pitcher_crop", "pitcher_pod"),
      Map.entry("farmland", "dirt"),
      Map.entry("dirt_path", "dirt"),
      Map.entry("powder_snow", "powder_snow_bucket"),
      Map.entry("water_cauldron", "cauldron"),
      Map.entry("lava_cauldron", "cauldron"),
      Map.entry("powder_snow_cauldron", "cauldron"),
      Map.entry("snow", "snow"));

  // ===== NBT lesen =====

  private static Map<String, Object> readNbt(Path file) throws IOException {
    if (Files.size(file) > MAX_BYTES) {
      throw new IOException("Datei zu groß");
    }
    byte[] raw = Files.readAllBytes(file);
    InputStream in = new java.io.ByteArrayInputStream(raw);
    if (raw.length > 2 && (raw[0] & 0xFF) == 0x1F && (raw[1] & 0xFF) == 0x8B) {
      in = new GZIPInputStream(in);
    }
    try (DataInputStream data = new DataInputStream(new BufferedInputStream(in))) {
      int type = data.readByte();
      if (type != 10) {
        throw new IOException("Keine NBT-Datei");
      }
      data.readUTF();
      return readCompound(data, 0);
    } catch (EOFException e) {
      throw new IOException("Datei unvollständig", e);
    }
  }

  private static Map<String, Object> readCompound(DataInputStream in, int depth)
      throws IOException {
    Map<String, Object> map = new LinkedHashMap<>();
    while (true) {
      int type = in.readByte();
      if (type == 0) {
        return map;
      }
      String name = in.readUTF();
      map.put(name, readValue(in, type, depth + 1));
    }
  }

  private static Object readValue(DataInputStream in, int type, int depth) throws IOException {
    if (depth > 64) {
      throw new IOException("NBT zu tief");
    }
    switch (type) {
      case 1:
        return in.readByte();
      case 2:
        return in.readShort();
      case 3:
        return in.readInt();
      case 4:
        return in.readLong();
      case 5:
        return in.readFloat();
      case 6:
        return in.readDouble();
      case 7: {
        byte[] bytes = new byte[checkLength(in.readInt())];
        in.readFully(bytes);
        return bytes;
      }
      case 8:
        return in.readUTF();
      case 9: {
        int elementType = in.readByte();
        int length = checkLength(in.readInt());
        List<Object> list = new ArrayList<>(Math.min(length, 4096));
        for (int i = 0; i < length; i++) {
          list.add(readValue(in, elementType, depth + 1));
        }
        return list;
      }
      case 10:
        return readCompound(in, depth);
      case 11: {
        int length = checkLength(in.readInt());
        int[] ints = new int[length];
        for (int i = 0; i < length; i++) {
          ints[i] = in.readInt();
        }
        return ints;
      }
      case 12: {
        int length = checkLength(in.readInt());
        long[] longs = new long[length];
        for (int i = 0; i < length; i++) {
          longs[i] = in.readLong();
        }
        return longs;
      }
      default:
        throw new IOException("Unbekannter NBT-Typ " + type);
    }
  }

  private static int checkLength(int length) throws IOException {
    if (length < 0 || length > MAX_BYTES) {
      throw new IOException("NBT-Länge ungültig");
    }
    return length;
  }

  private static long toLong(Object value) {
    return value instanceof Number number ? number.longValue() : 0L;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> cast(Map<?, ?> map) {
    return (Map<String, Object>) map;
  }
}
