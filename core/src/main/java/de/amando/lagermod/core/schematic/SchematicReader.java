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
    } else if (isStructure(root)) {
      // Minecraft-Struktur (.nbt, Konstruktionsblock)
      List<Map<String, Object>> palette = structurePalette(root);
      long[] perIndex = new long[palette.size()];
      for (Object block : (List<?>) root.get("blocks")) {
        if (block instanceof Map<?, ?> map) {
          int state = (int) toLong(map.get("state"));
          if (state >= 0 && state < perIndex.length) {
            perIndex[state]++;
          }
        }
      }
      for (int index = 0; index < palette.size(); index++) {
        if (perIndex[index] == 0) {
          continue;
        }
        Map<String, Object> entry = palette.get(index);
        Map<String, String> properties = new HashMap<>();
        if (entry.get("Properties") instanceof Map<?, ?> props) {
          for (Map.Entry<?, ?> prop : props.entrySet()) {
            properties.put(String.valueOf(prop.getKey()), String.valueOf(prop.getValue()));
          }
        }
        addBlock(String.valueOf(entry.get("Name")), properties, perIndex[index], counts);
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

  /** Alle Blöcke als Gitter (für das 3D-Bild). Index = (y * sizeZ + z) * sizeX + x. */
  public record Grid(int sizeX, int sizeY, int sizeZ, int[] cells, List<String> names,
      int[] preview) {
  }

  /** Höchstens so viele Blöcke werden für das Bild gelesen (sonst zu viel Speicher). */
  private static final long MAX_GRID = 24L * 1024 * 1024;

  /** Liest die Blöcke (nur lesen). Ist ein Litematica-Vorschaubild drin, kommt es mit. */
  public static Grid readGrid(Path file) throws IOException {
    Map<String, Object> root = readNbt(file);
    int[] preview = null;
    if (root.get("Metadata") instanceof Map<?, ?> meta
        && cast(meta).get("PreviewImageData") instanceof int[] pixels && pixels.length > 0) {
      int side = (int) Math.round(Math.sqrt(pixels.length));
      if (side * side == pixels.length) {
        preview = pixels;
      }
    }
    List<String> names = new ArrayList<>();
    names.add("minecraft:air");
    Map<String, Integer> nameIndex = new HashMap<>();
    nameIndex.put("minecraft:air", 0);
    if (root.get("Regions") instanceof Map<?, ?> regions) {
      // Grenzen aller Regionen
      long minX = Long.MAX_VALUE, minY = Long.MAX_VALUE, minZ = Long.MAX_VALUE;
      long maxX = Long.MIN_VALUE, maxY = Long.MIN_VALUE, maxZ = Long.MIN_VALUE;
      List<Map<String, Object>> list = new ArrayList<>();
      for (Object value : regions.values()) {
        if (!(value instanceof Map<?, ?> map) || !(cast(map).get("Size") instanceof Map<?, ?> size)) {
          continue;
        }
        Map<String, Object> region = cast(map);
        list.add(region);
        long[] min = regionMin(position(region), cast(size));
        long[] dim = regionSize(cast(size));
        minX = Math.min(minX, min[0]);
        minY = Math.min(minY, min[1]);
        minZ = Math.min(minZ, min[2]);
        maxX = Math.max(maxX, min[0] + dim[0]);
        maxY = Math.max(maxY, min[1] + dim[1]);
        maxZ = Math.max(maxZ, min[2] + dim[2]);
      }
      if (list.isEmpty()) {
        return new Grid(0, 0, 0, new int[0], names, preview);
      }
      int sx = (int) (maxX - minX), sy = (int) (maxY - minY), sz = (int) (maxZ - minZ);
      if ((long) sx * sy * sz > MAX_GRID) {
        return new Grid(0, 0, 0, new int[0], names, preview);
      }
      int[] cells = new int[sx * sy * sz];
      for (Map<String, Object> region : list) {
        if (!(region.get("BlockStatePalette") instanceof List<?> palette)
            || !(region.get("BlockStates") instanceof long[] states)) {
          continue;
        }
        long[] min = regionMin(position(region), cast((Map<?, ?>) region.get("Size")));
        long[] dim = regionSize(cast((Map<?, ?>) region.get("Size")));
        int[] map = new int[palette.size()];
        for (int i = 0; i < palette.size(); i++) {
          String name = palette.get(i) instanceof Map<?, ?> entry
              ? String.valueOf(entry.get("Name")) : "minecraft:air";
          map[i] = intern(name, names, nameIndex);
        }
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.size() - 1)));
        long mask = (1L << bits) - 1L;
        int rx = (int) dim[0], ry = (int) dim[1], rz = (int) dim[2];
        long volume = (long) rx * ry * rz;
        for (long i = 0; i < volume; i++) {
          long startOffset = i * bits;
          int startIndex = (int) (startOffset >> 6);
          int endIndex = (int) (((i + 1) * bits - 1) >> 6);
          if (endIndex >= states.length) {
            break;
          }
          int startBit = (int) (startOffset & 63);
          long value = startIndex == endIndex ? (states[startIndex] >>> startBit) & mask
              : ((states[startIndex] >>> startBit) | (states[endIndex] << (64 - startBit))) & mask;
          if (value <= 0 || value >= map.length || map[(int) value] == 0) {
            continue;
          }
          int x = (int) (i % rx);
          int z = (int) ((i / rx) % rz);
          int y = (int) (i / ((long) rx * rz));
          int gx = (int) (min[0] - minX) + x;
          int gy = (int) (min[1] - minY) + y;
          int gz = (int) (min[2] - minZ) + z;
          cells[(gy * sz + gz) * sx + gx] = map[(int) value];
        }
      }
      return new Grid(sx, sy, sz, cells, names, preview);
    }
    if (isStructure(root)) {
      List<?> size = (List<?>) root.get("size");
      int sx = (int) toLong(size.get(0));
      int sy = (int) toLong(size.get(1));
      int sz = (int) toLong(size.get(2));
      if (sx <= 0 || sy <= 0 || sz <= 0 || (long) sx * sy * sz > MAX_GRID) {
        return new Grid(0, 0, 0, new int[0], names, preview);
      }
      List<Map<String, Object>> palette = structurePalette(root);
      int[] map = new int[palette.size()];
      for (int i = 0; i < palette.size(); i++) {
        map[i] = intern(String.valueOf(palette.get(i).get("Name")), names, nameIndex);
      }
      int[] cells = new int[sx * sy * sz];
      for (Object block : (List<?>) root.get("blocks")) {
        if (!(block instanceof Map<?, ?> entry) || !(entry.get("pos") instanceof List<?> pos)
            || pos.size() < 3) {
          continue;
        }
        int state = (int) toLong(entry.get("state"));
        int x = (int) toLong(pos.get(0));
        int y = (int) toLong(pos.get(1));
        int z = (int) toLong(pos.get(2));
        if (state < 0 || state >= map.length || x < 0 || y < 0 || z < 0 || x >= sx || y >= sy
            || z >= sz) {
          continue;
        }
        cells[(y * sz + z) * sx + x] = map[state];
      }
      return new Grid(sx, sy, sz, cells, names, preview);
    }
    Map<String, Object> sponge = root.get("Schematic") instanceof Map<?, ?> inner
        ? cast(inner) : root;
    int sx = (int) toLong(sponge.get("Width")) & 0xFFFF;
    int sy = (int) toLong(sponge.get("Height")) & 0xFFFF;
    int sz = (int) toLong(sponge.get("Length")) & 0xFFFF;
    if (sx == 0 || sy == 0 || sz == 0 || (long) sx * sy * sz > MAX_GRID) {
      return new Grid(0, 0, 0, new int[0], names, preview);
    }
    int[] cells = new int[sx * sy * sz];
    Object paletteObject = null;
    Object dataObject = null;
    if (sponge.get("Blocks") instanceof Map<?, ?> blocks) {
      paletteObject = cast(blocks).get("Palette");
      dataObject = cast(blocks).get("Data");
    } else if (sponge.get("Palette") instanceof Map<?, ?>) {
      paletteObject = sponge.get("Palette");
      dataObject = sponge.get("BlockData");
    } else if (sponge.get("Blocks") instanceof byte[] legacy) {
      byte[] add = sponge.get("AddBlocks") instanceof byte[] a ? a : null;
      for (int i = 0; i < legacy.length && i < cells.length; i++) {
        int id = legacy[i] & 0xFF;
        if (add != null && (i >> 1) < add.length) {
          int high = (i & 1) == 0 ? (add[i >> 1] & 0x0F) : ((add[i >> 1] >> 4) & 0x0F);
          id |= high << 8;
        }
        String name = id == 0 ? null : LegacyIds.name(id);
        if (name != null) {
          cells[i] = intern(name, names, nameIndex);
        }
      }
      return new Grid(sx, sy, sz, cells, names, preview);
    }
    if (paletteObject instanceof Map<?, ?> palette && dataObject instanceof byte[] data) {
      Map<Integer, Integer> byIndex = new HashMap<>();
      for (Map.Entry<?, ?> entry : palette.entrySet()) {
        String state = String.valueOf(entry.getKey());
        int bracket = state.indexOf('[');
        byIndex.put((int) toLong(entry.getValue()),
            intern(bracket >= 0 ? state.substring(0, bracket) : state, names, nameIndex));
      }
      int position = 0;
      int cell = 0;
      while (position < data.length && cell < cells.length) {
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
        cells[cell++] = byIndex.getOrDefault(value, 0);
      }
    }
    return new Grid(sx, sy, sz, cells, names, preview);
  }

  private static boolean isStructure(Map<String, Object> root) {
    return root.get("blocks") instanceof List<?> && root.get("size") instanceof List<?> size
        && size.size() >= 3;
  }

  /** Palette einer Struktur (bei mehreren Paletten die erste). */
  private static List<Map<String, Object>> structurePalette(Map<String, Object> root) {
    Object palette = root.get("palette");
    if (!(palette instanceof List<?>) && root.get("palettes") instanceof List<?> palettes
        && !palettes.isEmpty()) {
      palette = palettes.get(0);
    }
    List<Map<String, Object>> result = new ArrayList<>();
    if (palette instanceof List<?> list) {
      for (Object entry : list) {
        result.add(entry instanceof Map<?, ?> map ? cast(map) : Map.of("Name", "minecraft:air"));
      }
    }
    return result;
  }

  private static int intern(String rawName, List<String> names, Map<String, Integer> index) {
    String name = rawName.toLowerCase(Locale.ROOT);
    if (!name.contains(":")) {
      name = "minecraft:" + name;
    }
    String path = name.substring(name.indexOf(':') + 1);
    if (path.equals("air") || path.equals("cave_air") || path.equals("void_air")
        || path.equals("structure_void") || path.equals("barrier") || path.equals("light")) {
      return 0;
    }
    Integer known = index.get(name);
    if (known != null) {
      return known;
    }
    names.add(name);
    index.put(name, names.size() - 1);
    return names.size() - 1;
  }

  private static Map<String, Object> position(Map<String, Object> region) {
    return region.get("Position") instanceof Map<?, ?> pos ? cast(pos) : Map.of();
  }

  private static long[] regionSize(Map<String, Object> size) {
    return new long[] {Math.abs(toLong(size.get("x"))), Math.abs(toLong(size.get("y"))),
        Math.abs(toLong(size.get("z")))};
  }

  private static long[] regionMin(Map<String, Object> pos, Map<String, Object> size) {
    long[] result = new long[3];
    String[] keys = {"x", "y", "z"};
    for (int i = 0; i < 3; i++) {
      long p = toLong(pos.get(keys[i]));
      long s = toLong(size.get(keys[i]));
      result[i] = s < 0 ? p + s + 1 : p;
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
