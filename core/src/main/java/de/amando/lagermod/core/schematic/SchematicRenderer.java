package de.amando.lagermod.core.schematic;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Macht aus einer Schematic ein schräges 3D-Bild (von oben rechts vorne, jeder Block in seiner
 * Farbe) und speichert es als PNG neben der Datei. Nur lesen und malen, nichts im Spiel.
 * Steckt in der .litematic schon ein Vorschaubild von Litematica, wird das genommen.
 */
public final class SchematicRenderer {

  private static final int MAX_WIDTH = 480;
  private static final int MAX_HEIGHT = 360;
  private static final int PADDING = 16;
  private static final int BG_TOP = 0x3A285C;
  private static final int BG_BOTTOM = 0x161022;

  private SchematicRenderer() {
  }

  /**
   * Erzeugt das Bild und speichert es als "<datei>.lagermod.png" (eigener Name, damit
   * ProSchematicTool sein eigenes Bild weiter zeigt). Gibt die Datei zurück oder null.
   */
  public static Path createImage(Path schematic) throws IOException {
    SchematicReader.Grid grid = SchematicReader.readGrid(schematic);
    BufferedImage image;
    if (grid.preview() != null) {
      int side = (int) Math.round(Math.sqrt(grid.preview().length));
      image = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
      image.setRGB(0, 0, side, side, grid.preview(), 0, side);
    } else {
      image = render(grid);
    }
    if (image == null) {
      return null;
    }
    // Ganzer Dateiname, damit "2630.litematic" und "2630.schematic" je ein eigenes Bild haben
    Path target = schematic.getParent().resolve(schematic.getFileName()
        + SchematicLibrary.OWN_IMAGE);
    if (Files.exists(target)) {
      return target;
    }
    Path temp = schematic.getParent().resolve(schematic.getFileName() + ".lagermod-tmp");
    ImageIO.write(image, "png", temp.toFile());
    try {
      Files.move(temp, target);
    } catch (IOException e) {
      Files.deleteIfExists(temp);
      throw e;
    }
    return target;
  }

  /** Malt das Gitter. Null, wenn nichts drin ist. */
  static BufferedImage render(SchematicReader.Grid grid) {
    int sx = grid.sizeX();
    int sy = grid.sizeY();
    int sz = grid.sizeZ();
    int[] cells = grid.cells();
    if (sx == 0 || sy == 0 || sz == 0) {
      return null;
    }
    List<String> names = grid.names();
    int[] top = new int[names.size()];
    int[] side = new int[names.size()];
    boolean[] solid = new boolean[names.size()];
    for (int i = 1; i < names.size(); i++) {
      int[] colors = BlockColors.of(names.get(i));
      top[i] = colors[0];
      side[i] = colors[1];
      solid[i] = colors[2] != 0;
    }

    // Größe eines Blocks: 2*s breit, s hoch (Deckel), h hoch (Seite)
    int span = sx + sz;
    int s = 8;
    while (s > 1 && (span * s > MAX_WIDTH - 2 * PADDING
        || span * s / 2 + sy * height(s) > MAX_HEIGHT - 2 * PADDING)) {
      s--;
    }
    int h = height(s);
    int width = span * s;
    int heightPx = span * s / 2 + sy * h + s;
    int downscale = 1;
    while (width / downscale > MAX_WIDTH - 2 * PADDING
        || heightPx / downscale > MAX_HEIGHT - 2 * PADDING) {
      downscale++;
    }
    int[] canvas = new int[width * heightPx];
    byte[][] mask = mask(s, h);

    // Von hinten nach vorne malen: was weiter vorne liegt, kommt später
    int originX = sz * s;
    int originY = sy * h;
    boolean any = false;
    for (int sum = 0; sum <= sx + sy + sz - 3; sum++) {
      for (int y = Math.max(0, sum - (sx - 1) - (sz - 1)); y <= Math.min(sy - 1, sum); y++) {
        int rest = sum - y;
        for (int x = Math.max(0, rest - (sz - 1)); x <= Math.min(sx - 1, rest); x++) {
          int z = rest - x;
          int block = cells[(y * sz + z) * sx + x];
          if (block == 0) {
            continue;
          }
          // Ganz verdeckte Blöcke überspringen (oben, vorne links, vorne rechts voll)
          if (solid[block] && covered(cells, solid, sx, sy, sz, x, y, z)) {
            continue;
          }
          any = true;
          int px = originX + (x - z) * s - s;
          int py = originY + (x + z) * s / 2 - y * h;
          draw(canvas, width, heightPx, mask, px, py, top[block], side[block], solid[block]);
        }
      }
    }
    if (!any) {
      return null;
    }

    int outW = Math.max(1, width / downscale);
    int outH = Math.max(1, heightPx / downscale);
    int imageW = Math.min(MAX_WIDTH, Math.max(outW + 2 * PADDING, 160));
    int imageH = Math.min(MAX_HEIGHT, Math.max(outH + 2 * PADDING, 90));
    BufferedImage image = new BufferedImage(imageW, imageH, BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < imageH; y++) {
      int color = mix(BG_TOP, BG_BOTTOM, y / (float) Math.max(1, imageH - 1));
      for (int x = 0; x < imageW; x++) {
        image.setRGB(x, y, 0xFF000000 | color);
      }
    }
    int offX = (imageW - outW) / 2;
    int offY = (imageH - outH) / 2;
    for (int y = 0; y < outH; y++) {
      for (int x = 0; x < outW; x++) {
        int pixel = downscale == 1 ? canvas[y * width + x]
            : average(canvas, width, x * downscale, y * downscale, downscale);
        int alpha = pixel >>> 24;
        if (alpha == 0) {
          continue;
        }
        int under = image.getRGB(offX + x, offY + y);
        image.setRGB(offX + x, offY + y, 0xFF000000 | blend(under, pixel, alpha / 255f));
      }
    }
    return image;
  }

  private static int height(int s) {
    return Math.max(1, Math.round(s * 1.15f));
  }

  private static boolean covered(int[] cells, boolean[] solid, int sx, int sy, int sz, int x,
      int y, int z) {
    return y + 1 < sy && x + 1 < sx && z + 1 < sz
        && solid[cells[((y + 1) * sz + z) * sx + x]]
        && solid[cells[(y * sz + z) * sx + x + 1]]
        && solid[cells[(y * sz + z + 1) * sx + x]];
  }

  /** Form eines Blocks: 1 = Deckel, 2 = linke Seite, 3 = rechte Seite, 4 = Kante. */
  private static byte[][] mask(int s, int h) {
    int w = 2 * s;
    int total = s + h;
    byte[][] mask = new byte[total][w];
    float half = s / 2f;
    for (int v = 0; v < total; v++) {
      for (int u = 0; u < w; u++) {
        float cu = u + 0.5f;
        float cv = v + 0.5f;
        float d = Math.abs(cu - s) / s + Math.abs(cv - half) / half;
        if (d <= 1f) {
          mask[v][u] = (byte) (d > 1f - 1.5f / s && s >= 4 ? 4 : 1);
        } else if (u < s && cv >= half + cu / 2f && cv <= half + cu / 2f + h) {
          mask[v][u] = (byte) (s >= 4 && (u == 0 || cv > half + cu / 2f + h - 1f) ? 5 : 2);
        } else if (u >= s && cv >= s - (cu - s) / 2f && cv <= s - (cu - s) / 2f + h) {
          mask[v][u] = (byte) (s >= 4 && (u == w - 1 || cv > s - (cu - s) / 2f + h - 1f)
              ? 6 : 3);
        }
      }
    }
    return mask;
  }

  private static void draw(int[] canvas, int width, int height, byte[][] mask, int px, int py,
      int top, int side, boolean solid) {
    int topColor = top;
    int left = shade(side, 0.80f);
    int right = shade(side, 0.62f);
    int[] colors = {0, topColor, left, right, shade(topColor, 0.88f), shade(left, 0.88f),
        shade(right, 0.88f)};
    float alpha = solid ? 1f : 0.45f;
    for (int v = 0; v < mask.length; v++) {
      int y = py + v;
      if (y < 0 || y >= height) {
        continue;
      }
      for (int u = 0; u < mask[v].length; u++) {
        int face = mask[v][u];
        int x = px + u;
        if (face == 0 || x < 0 || x >= width) {
          continue;
        }
        int index = y * width + x;
        if (alpha >= 1f || (canvas[index] >>> 24) == 0) {
          canvas[index] = ((int) (alpha * 255) << 24) | colors[face];
        } else {
          canvas[index] = 0xFF000000 | blend(canvas[index], colors[face], alpha);
        }
      }
    }
  }

  private static int average(int[] canvas, int width, int x0, int y0, int n) {
    int a = 0, r = 0, g = 0, b = 0, count = 0;
    int height = canvas.length / width;
    for (int y = y0; y < Math.min(height, y0 + n); y++) {
      for (int x = x0; x < Math.min(width, x0 + n); x++) {
        int p = canvas[y * width + x];
        int pa = p >>> 24;
        a += pa;
        r += ((p >> 16) & 0xFF) * pa;
        g += ((p >> 8) & 0xFF) * pa;
        b += (p & 0xFF) * pa;
        count++;
      }
    }
    if (a == 0) {
      return 0;
    }
    return ((a / Math.max(1, count)) << 24) | ((r / a) << 16) | ((g / a) << 8) | (b / a);
  }

  private static int shade(int color, float factor) {
    int r = Math.min(255, Math.round(((color >> 16) & 0xFF) * factor));
    int g = Math.min(255, Math.round(((color >> 8) & 0xFF) * factor));
    int b = Math.min(255, Math.round((color & 0xFF) * factor));
    return (r << 16) | (g << 8) | b;
  }

  private static int blend(int under, int over, float alpha) {
    return mix(under & 0xFFFFFF, over & 0xFFFFFF, alpha);
  }

  private static int mix(int a, int b, float t) {
    int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
    int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
    int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
    return (r << 16) | (g << 8) | bl;
  }

  /** Farben der Blöcke nach Namen: {Deckel, Seite, fest (1) oder durchsichtig (0)}. */
  static final class BlockColors {

    private static final Map<String, Integer> DYES = Map.ofEntries(
        Map.entry("white", 0xE9ECEC), Map.entry("orange", 0xF07613),
        Map.entry("magenta", 0xBD44B3), Map.entry("light_blue", 0x3AAFD9),
        Map.entry("yellow", 0xF8C527), Map.entry("lime", 0x70B919),
        Map.entry("pink", 0xED8DAC), Map.entry("gray", 0x3E4447),
        Map.entry("light_gray", 0x8E8E86), Map.entry("cyan", 0x158991),
        Map.entry("purple", 0x792AAC), Map.entry("blue", 0x35399D),
        Map.entry("brown", 0x724728), Map.entry("green", 0x546D1B),
        Map.entry("red", 0xA12722), Map.entry("black", 0x141519));

    private static final String[] DYE_ORDER = {"light_blue", "light_gray", "white", "orange",
        "magenta", "yellow", "lime", "pink", "gray", "cyan", "purple", "blue", "brown", "green",
        "red", "black"};

    private static final Map<String, Integer> WOOD = Map.ofEntries(
        Map.entry("dark_oak", 0x42291A), Map.entry("pale_oak", 0xE3D9D6),
        Map.entry("oak", 0xA2834F), Map.entry("spruce", 0x735531),
        Map.entry("birch", 0xC0AF79), Map.entry("jungle", 0xA07351),
        Map.entry("acacia", 0xA85A32), Map.entry("mangrove", 0x763631),
        Map.entry("cherry", 0xE2B2AC), Map.entry("bamboo", 0xC4AE52),
        Map.entry("crimson", 0x653047), Map.entry("warped", 0x2B6863));

    private static final String[] WOOD_ORDER = {"dark_oak", "pale_oak", "oak", "spruce",
        "birch", "jungle", "acacia", "mangrove", "cherry", "bamboo", "crimson", "warped"};

    private static final String[][] KEYWORDS = {
        {"grass_block", "5F9F35", "866043"}, {"podzol", "5B3F18", "866043"},
        {"mycelium", "6F6265", "866043"}, {"dirt_path", "947A41", "866043"},
        {"farmland", "54341C", "866043"}, {"rooted_dirt", "90674C", ""},
        {"coarse_dirt", "77553B", ""}, {"mud_brick", "8C6A4F", ""}, {"mud", "3C393D", ""},
        {"dirt", "866043", ""}, {"red_sand", "BE6621", ""}, {"suspicious_sand", "DBCFA3", ""},
        {"sandstone", "D8CB9B", ""}, {"sand", "DBCFA3", ""}, {"gravel", "837F7E", ""},
        {"clay", "A0A6B3", ""}, {"snow", "F9FEFE", ""}, {"packed_ice", "8DB4FA", ""},
        {"blue_ice", "74A8FD", ""}, {"ice", "91B7FD", "-"}, {"water", "3F76E4", "-"},
        {"lava", "D4580E", ""}, {"glass", "C0E2EA", "-"}, {"leaves", "48A12E", ""},
        {"azalea", "5E7A2A", ""}, {"moss", "596E2D", ""}, {"vine", "4C8A2A", "-"},
        {"short_grass", "5F9F35", "-"}, {"tall_grass", "5F9F35", "-"}, {"fern", "507A32", "-"},
        {"flower", "D6C44A", "-"}, {"sapling", "4F7F28", "-"}, {"kelp", "4F7F28", "-"},
        {"seagrass", "3B7A2E", "-"}, {"cactus", "5A8A2A", ""}, {"pumpkin", "C77018", ""},
        {"melon", "6E9A21", ""}, {"hay_block", "A88B13", ""}, {"bookshelf", "6B5130", ""},
        {"crafting_table", "7A5A35", ""}, {"chest", "A2732F", ""}, {"barrel", "866440", ""},
        {"furnace", "6E6E6E", ""}, {"smoker", "5A5248", ""}, {"blast_furnace", "5C5C5E", ""},
        {"deepslate_tiles", "363637", ""}, {"deepslate_brick", "474747", ""},
        {"deepslate", "4D4D51", ""}, {"cobbled_deepslate", "4D4D51", ""},
        {"mossy_cobblestone", "6E775F", ""}, {"cobblestone", "7F7F7F", ""},
        {"mossy_stone_brick", "73795F", ""}, {"stone_brick", "7A7A7A", ""},
        {"smooth_stone", "9E9E9E", ""}, {"blackstone", "2A2328", ""},
        {"polished_granite", "9A6A59", ""}, {"granite", "956756", ""},
        {"diorite", "BCBCBC", ""}, {"andesite", "888889", ""}, {"tuff", "6C6D66", ""},
        {"calcite", "DFE0DC", ""}, {"dripstone", "866C5D", ""}, {"basalt", "515156", ""},
        {"netherrack", "6F3534", ""}, {"nether_brick", "2C1619", ""},
        {"nether_wart_block", "722A2A", ""}, {"soul_sand", "513E32", ""},
        {"soul_soil", "4B3A2F", ""}, {"glowstone", "ABB06A", ""},
        {"sea_lantern", "ACC7BE", ""}, {"shroomlight", "F19346", ""},
        {"end_stone", "DBDE9E", ""}, {"purpur", "A97DA9", ""},
        {"prismarine_brick", "63AB9E", ""}, {"dark_prismarine", "335B4B", ""},
        {"prismarine", "63A194", ""}, {"quartz", "EBE5DE", ""}, {"bricks", "976253", ""},
        {"brick", "976253", ""}, {"obsidian", "0F0A18", ""}, {"bedrock", "555555", ""},
        {"iron", "D8D8D8", ""}, {"gold", "F6D03D", ""}, {"diamond", "62EDE4", ""},
        {"emerald", "2AC154", ""}, {"lapis", "1F43A4", ""}, {"redstone_block", "AF1805", ""},
        {"redstone", "A01004", "-"}, {"coal_block", "101010", ""},
        {"netherite", "433D40", ""}, {"amethyst", "8561BF", ""},
        {"weathered_copper", "6C9F8A", ""}, {"oxidized_copper", "52A285", ""},
        {"exposed_copper", "A17E68", ""}, {"copper", "C06B4F", ""},
        {"resin", "D9631A", ""}, {"terracotta", "985E43", ""}, {"torch", "FFD25A", "-"},
        {"lantern", "C8A25A", "-"}, {"rail", "8A7A66", "-"}, {"carpet", "", ""},
        {"slime", "6FC05B", "-"}, {"honey", "F9BC3C", "-"}, {"tnt", "C0392B", ""},
        {"sponge", "C3C04A", ""}, {"bone_block", "E1DDC9", ""}, {"stone", "7E7E7E", ""}};

    private BlockColors() {
    }

    static int[] of(String fullName) {
      String path = fullName.substring(fullName.indexOf(':') + 1).toLowerCase(Locale.ROOT);
      boolean thin = path.contains("glass") || path.endsWith("_pane") || path.contains("fence")
          || path.endsWith("_door") || path.endsWith("_trapdoor") || path.endsWith("_sign")
          || path.endsWith("_button") || path.endsWith("pressure_plate")
          || path.endsWith("_carpet") || path.contains("flower") || path.endsWith("_bars")
          || path.endsWith("_wall") || path.contains("torch") || path.contains("lantern")
          || path.contains("rail") || path.endsWith("_slab") || path.endsWith("_stairs")
          || path.endsWith("_bed") || path.endsWith("_banner") || path.contains("candle");
      // Gefärbte Blöcke (Wolle, Beton, Terrakotta, Glas ...)
      for (String dye : DYE_ORDER) {
        if (path.startsWith(dye + "_")) {
          int color = DYES.get(dye);
          if (path.contains("terracotta")) {
            color = mix(color, 0x985E43, 0.45f);
          } else if (path.contains("concrete_powder")) {
            color = mix(color, 0xFFFFFF, 0.12f);
          }
          boolean glass = path.contains("glass");
          return new int[] {color, color, glass || thin ? 0 : 1};
        }
      }
      // Holz
      boolean woodish = path.contains("planks") || path.contains("log") || path.contains("wood")
          || path.contains("stem") || path.contains("hyphae") || path.contains("_stairs")
          || path.contains("_slab") || path.contains("fence") || path.contains("door")
          || path.contains("_sign") || path.contains("bamboo_block") || path.contains("mosaic");
      if (woodish && !path.contains("leaves")) {
        for (String wood : WOOD_ORDER) {
          if (path.startsWith(wood + "_") || path.startsWith("stripped_" + wood + "_")) {
            int color = WOOD.get(wood);
            if ((path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_stem")
                || path.endsWith("_hyphae")) && !path.startsWith("stripped_")) {
              int bark = mix(color, 0x3B2A1A, 0.45f);
              return new int[] {path.endsWith("_log") || path.endsWith("_stem") ? color : bark,
                  bark, 1};
            }
            return new int[] {color, color, thin ? 0 : 1};
          }
        }
      }
      for (String[] entry : KEYWORDS) {
        if (path.contains(entry[0])) {
          if (entry[1].isEmpty()) {
            break;
          }
          int topColor = Integer.parseInt(entry[1], 16);
          int sideColor = entry[2].isEmpty() || entry[2].equals("-") ? topColor
              : Integer.parseInt(entry[2], 16);
          boolean solid = !entry[2].equals("-") && !thin;
          if (path.contains("leaves")) {
            solid = true;
          }
          return new int[] {topColor, sideColor, solid ? 1 : 0};
        }
      }
      return new int[] {0x8A8A8A, 0x8A8A8A, thin ? 0 : 1};
    }
  }
}
