package de.amando.lagermod.core.schematic;

import java.util.HashMap;
import java.util.Map;

/** Alte Block-Nummern (vor Minecraft 1.13) für MCEdit-Schematics; Untertypen werden ignoriert. */
final class LegacyIds {

  private static final Map<Integer, String> NAMES = new HashMap<>();

  static {
    String[] table = {
        "1 stone", "2 grass_block", "3 dirt", "4 cobblestone", "5 oak_planks", "6 oak_sapling",
        "7 bedrock", "12 sand", "13 gravel", "14 gold_ore", "15 iron_ore", "16 coal_ore",
        "17 oak_log", "18 oak_leaves", "19 sponge", "20 glass", "21 lapis_ore",
        "22 lapis_block", "23 dispenser", "24 sandstone", "25 note_block", "27 powered_rail",
        "28 detector_rail", "29 sticky_piston", "30 cobweb", "33 piston", "35 white_wool",
        "37 dandelion", "38 poppy", "39 brown_mushroom", "40 red_mushroom", "41 gold_block",
        "42 iron_block", "44 smooth_stone_slab", "45 bricks", "46 tnt", "47 bookshelf",
        "48 mossy_cobblestone", "49 obsidian", "50 torch", "53 oak_stairs", "54 chest",
        "55 redstone", "56 diamond_ore", "57 diamond_block", "58 crafting_table",
        "60 dirt", "61 furnace", "62 furnace", "63 oak_sign", "64 oak_door", "65 ladder",
        "66 rail", "67 cobblestone_stairs", "68 oak_sign", "69 lever", "70 stone_pressure_plate",
        "71 iron_door", "72 oak_pressure_plate", "73 redstone_ore", "74 redstone_ore",
        "75 redstone_torch", "76 redstone_torch", "77 stone_button", "78 snow", "79 ice",
        "80 snow_block", "81 cactus", "82 clay", "84 jukebox", "85 oak_fence", "86 pumpkin",
        "87 netherrack", "88 soul_sand", "89 glowstone", "91 jack_o_lantern", "93 repeater",
        "94 repeater", "95 white_stained_glass", "96 oak_trapdoor", "98 stone_bricks",
        "101 iron_bars", "102 glass_pane", "103 melon", "106 vine", "107 oak_fence_gate",
        "108 brick_stairs", "109 stone_brick_stairs", "110 mycelium", "111 lily_pad",
        "112 nether_bricks", "113 nether_brick_fence", "114 nether_brick_stairs",
        "116 enchanting_table", "117 brewing_stand", "118 cauldron", "120 end_portal_frame",
        "121 end_stone", "123 redstone_lamp", "124 redstone_lamp", "126 oak_slab",
        "128 sandstone_stairs", "129 emerald_ore", "130 ender_chest", "131 tripwire_hook",
        "133 emerald_block", "134 spruce_stairs", "135 birch_stairs", "136 jungle_stairs",
        "138 beacon", "139 cobblestone_wall", "140 flower_pot", "143 oak_button", "145 anvil",
        "146 trapped_chest", "147 light_weighted_pressure_plate",
        "148 heavy_weighted_pressure_plate", "149 comparator", "150 comparator",
        "151 daylight_detector", "152 redstone_block", "153 nether_quartz_ore", "154 hopper",
        "155 quartz_block", "156 quartz_stairs", "157 activator_rail", "158 dropper",
        "159 white_terracotta", "160 white_stained_glass_pane", "161 acacia_leaves",
        "162 acacia_log", "163 acacia_stairs", "164 dark_oak_stairs", "165 slime_block",
        "167 iron_trapdoor", "168 prismarine", "169 sea_lantern", "170 hay_block",
        "171 white_carpet", "172 terracotta", "173 coal_block", "174 packed_ice",
        "179 red_sandstone", "180 red_sandstone_stairs", "182 red_sandstone_slab",
        "183 spruce_fence_gate", "184 birch_fence_gate", "185 jungle_fence_gate",
        "186 dark_oak_fence_gate", "187 acacia_fence_gate", "188 spruce_fence",
        "189 birch_fence", "190 jungle_fence", "191 dark_oak_fence", "192 acacia_fence",
        "193 spruce_door", "194 birch_door", "195 jungle_door", "196 acacia_door",
        "197 dark_oak_door", "198 end_rod", "201 purpur_block", "202 purpur_pillar",
        "203 purpur_stairs", "205 purpur_slab", "206 end_stone_bricks", "213 magma_block",
        "214 nether_wart_block", "215 red_nether_bricks", "216 bone_block",
        "251 white_concrete", "252 white_concrete_powder"};
    for (String row : table) {
      int space = row.indexOf(' ');
      NAMES.put(Integer.parseInt(row.substring(0, space)), "minecraft:" + row.substring(space + 1));
    }
  }

  private LegacyIds() {
  }

  /** Name zur Nummer, null für Luft und unbekannte oder nicht baubare Blöcke. */
  static String name(int id) {
    return NAMES.get(id);
  }
}
