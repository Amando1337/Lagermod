package de.amando.lagermod.test;

import de.amando.lagermod.core.schematic.SchematicLibrary;
import de.amando.lagermod.core.data.ChestLocation;
import de.amando.lagermod.core.data.ChestPosition;
import de.amando.lagermod.core.data.LagerStore;
import de.amando.lagermod.core.data.Storage;
import de.amando.lagermod.core.data.StorageChest;
import de.amando.lagermod.core.update.UpdateCheck;
import de.amando.lagermod.fabric.ActivityScreen;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;
import de.amando.lagermod.laby.util.I18n;
import de.amando.lagermod.core.startbild.Startbild;
import de.amando.lagermod.core.startbild.StartbildSetting;
import de.amando.lagermod.version.Compat;
import de.amando.lagermod.version.Keys;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.packs.resources.ReloadInstance;

/**
 * Startet ein echtes Minecraft, scannt eine Kiste und macht von jedem Fenster ein Bild. Die Bilder
 * liegen danach in {@code build/run/clientGameTest/screenshots}.
 */
public final class LagerGameTest implements FabricClientGameTest {

  private static final int GUI_SCALE = 2;
  /** de_de oder en_us, damit beide Sprachen geprüft werden. */
  private static final String LANGUAGE =
      Objects.requireNonNullElse(System.getenv("LAGERMOD_TEST_LANGUAGE"), "de_de");
  private static final Path STORAGE = Path.of("config", "lagermod", "lager.json");

  private static final Path SCHEMATICS = Path.of("schematics");

  private ClientGameTestContext game;

  @Override
  public void runTest(ClientGameTestContext context) {
    this.game = context;
    this.prepareWindow();
    try (TestSingleplayerContext world = context.worldBuilder().create()) {
      this.buildChests(world);
      // Erst jetzt groß stellen: mit kleinem Fenster lädt die Welt ohne Grafikkarte viel schneller
      context.getInput().resizeWindow(1280, 720);
      context.waitTicks(60);
      this.picture("01-hud");

      this.firstStartHelp();
      this.scanChests(world);
      this.addSchematic();
      this.everyTab();
      this.search();
      this.guide(world);
      this.hudEditor();
      this.command();
      this.updateNotice();
      this.updateColor();
      oldStorages();
      this.serverStorages();
      this.schematicImages();
      this.startScreen();
    } catch (ReflectiveOperationException | IOException exception) {
      throw new AssertionError(exception);
    }
  }

  // ----- Vorbereitung -----

  private void prepareWindow() {
    this.game.runOnClient(client -> {
      client.options.guiScale().set(GUI_SCALE);
      client.options.renderDistance().set(3);
      client.options.simulationDistance().set(5);
      client.options.languageCode = LANGUAGE;
      client.getLanguageManager().setSelected(LANGUAGE);
    });
    this.game.getInput().resizeWindow(320, 240);
    var reload = this.game.computeOnClient(client -> client.reloadResourcePacks());
    this.game.waitFor(client -> reload.isDone(), 2400);
    this.game.waitTicks(40);
  }

  private void buildChests(TestSingleplayerContext world) {
    var server = world.getServer();
    server.runCommand("gamerule doDaylightCycle false");
    server.runCommand("time set noon");
    server.runCommand("fill -8 99 -8 8 99 8 minecraft:grass_block");
    server.runCommand("fill -8 100 -8 8 106 8 minecraft:air");
    server.runCommand("setblock 0 100 3 minecraft:chest[facing=north]{Items:["
        + "{Slot:0b,id:\"minecraft:diamond\",count:64},"
        + "{Slot:1b,id:\"minecraft:diamond\",count:23},"
        + "{Slot:2b,id:\"minecraft:oak_log\",count:64},"
        + "{Slot:3b,id:\"minecraft:iron_ingot\",count:41},"
        + "{Slot:4b,id:\"minecraft:cooked_beef\",count:17},"
        + "{Slot:5b,id:\"minecraft:shulker_box\",count:1,components:{\"minecraft:container\":["
        + "{slot:0,item:{id:\"minecraft:emerald\",count:12}}]}}]}");
    server.runCommand("setblock -4 100 0 minecraft:barrel[facing=up]{Items:["
        + "{Slot:0b,id:\"minecraft:cobblestone\",count:64},"
        + "{Slot:1b,id:\"minecraft:diamond\",count:5}]}");
    this.stand(world, 0.5, 0.5, 0, 24);
  }

  private void stand(TestSingleplayerContext world, double x, double z, int yaw, int pitch) {
    world.getServer().runCommand(
        "tp @a " + x + " 100 " + z + " " + yaw + " " + pitch);
    this.game.waitTicks(20);
  }

  // ----- Schritte -----

  private void firstStartHelp() {
    this.press(Keys.F8);
    this.expectWindow(true);
    this.picture("02-hilfe");
    this.clickText("lagermod.help.skip");
    this.picture("03-leeres-lager");
    this.press(Keys.ESCAPE);
    this.expectWindow(false);
  }

  private void scanChests(TestSingleplayerContext world) {
    // Erste Kiste über die Leiste oben
    this.openChest();
    this.moveMouse(320.0F, this.game.computeOnClient(client -> client.getWindow()
        .getGuiScaledHeight() / 2.0F) - 83.0F - 9.0F);
    this.game.waitTicks(3);
    this.picture("04-kiste-mit-leiste");
    this.game.getInput().pressMouse(Keys.MOUSE_LEFT);
    this.expectWindow(true);
    this.picture("05-kiste-speichern");
    this.clickText("lagermod.btn.save_scan");
    this.press(Keys.ESCAPE);
    this.expectWindow(false);

    // Nochmal öffnen: jetzt kennt LagerMod die Kiste, und der Tooltip zeigt den Bestand
    this.openChest();
    this.moveMouse(320.0F - 88.0F + 16.0F, 180.0F - 83.0F + 26.0F);
    this.picture("06-tooltip");
    this.press(Keys.ESCAPE);

    // Zweite Kiste mit F8
    this.stand(world, -2.0, 0.5, 90, 40);
    this.openChest();
    this.press(Keys.F8);
    this.expectWindow(true);
    this.clickText("lagermod.btn.save_scan");
    this.press(Keys.ESCAPE);
    this.expectWindow(false);

    this.game.waitTicks(80);
    this.check(Files.isRegularFile(STORAGE), "Der Lager-Speicher fehlt: " + STORAGE);
  }

  private void openChest() {
    this.game.getInput().pressKey(options -> options.keyUse);
    this.game.waitFor(client -> Compat.currentScreen() instanceof AbstractContainerScreen<?>);
    this.game.waitTicks(5);
  }

  /** Eine kleine Schematic mit Bild, damit auch das Laden von Bildern geprüft wird. */
  private void addSchematic() {
    CompoundTag palette = new CompoundTag();
    palette.putInt("minecraft:oak_planks", 0);
    CompoundTag root = new CompoundTag();
    root.putShort("Width", (short) 2);
    root.putShort("Height", (short) 2);
    root.putShort("Length", (short) 2);
    root.put("Palette", palette);
    root.putByteArray("BlockData", new byte[8]);
    BufferedImage image = new BufferedImage(192, 108, BufferedImage.TYPE_INT_RGB);
    for (int x = 0; x < 192; x++) {
      for (int y = 0; y < 108; y++) {
        // Rot nach rechts, Blau nach unten: vertauschte Farben oder Seiten fallen sofort auf
        image.setRGB(x, y, x * 255 / 191 << 16 | y * 255 / 107);
      }
    }
    try {
      Files.createDirectories(SCHEMATICS);
      NbtIo.writeCompressed(root, SCHEMATICS.resolve("haus.schem"));
      ImageIO.write(image, "png", SCHEMATICS.resolve("haus.png").toFile());
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  /** Schematics ohne Bild bekommen von selbst ein 3D-Bild, vorhandene Bilder bleiben. */
  private void schematicImages() throws IOException {
    byte[] own = Files.readAllBytes(SCHEMATICS.resolve("haus.png"));
    writeHut();
    this.press(Keys.F8);
    this.clickText("lagermod.tab.schematics");
    Path hut = SCHEMATICS.resolve("huette.schem.lagermod.png");
    Path tower = SCHEMATICS.resolve("turm.nbt.lagermod.png");
    this.game.waitFor(client -> Files.isRegularFile(hut) && Files.isRegularFile(tower), 200);
    this.game.waitTicks(20);
    this.picture("75-schematic-bilder");
    float[] row = this.game.computeOnClient(client -> allWidgets().stream()
        .filter(widget -> widget.plainText().startsWith("Huette")).findFirst()
        .map(widget -> new float[] {widget.left() + 5, (widget.top() + widget.bottom()) / 2})
        .orElse(null));
    this.check(row != null, "Die Hütte fehlt in der Liste");
    this.moveMouse(row[0], row[1]);
    this.game.getInput().pressMouse(Keys.MOUSE_LEFT);
    this.game.waitTicks(5);
    this.picture("76-schematic-offen");
    this.press(Keys.F8);
    this.expectWindow(false);
    this.check(java.util.Arrays.equals(own, Files.readAllBytes(SCHEMATICS.resolve("haus.png"))),
        "Das eigene Bild wurde geändert");
    this.check(Files.notExists(SCHEMATICS.resolve("haus.schem.lagermod.png")),
        "Trotz eigenem Bild wurde ein zweites gemacht");
    BufferedImage image = ImageIO.read(hut.toFile());
    this.check(image.getWidth() >= 160 && image.getHeight() >= 90, "Das 3D-Bild ist zu klein");
    this.imageSources();
  }

  /** ProSchematicTool speichert sein Bild auch lange nach der Datei: am lila Rand erkennbar. */
  private void imageSources() throws IOException {
    Path folder = Files.createTempDirectory("lagermod-bild");
    for (boolean purple : new boolean[] {true, false}) {
      Path file = Files.write(folder.resolve(purple ? "lila.schem" : "rot.schem"), new byte[1]);
      Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(1_000_000L));
      BufferedImage image = new BufferedImage(16, 9, BufferedImage.TYPE_INT_RGB);
      image.setRGB(0, 0, purple ? 0x3B2A5C : 0xFF0000);
      ImageIO.write(image, "png", folder.resolve(purple ? "lila.png" : "rot.png").toFile());
      SchematicLibrary.ImageSource source = SchematicLibrary.imageSource(file);
      this.check(source == (purple ? SchematicLibrary.ImageSource.PRO_SCHEMATIC_TOOL
          : SchematicLibrary.ImageSource.OWN), "Falsche Herkunft vom Bild: " + source);
    }
  }

  /** Eine Hütte als .schem und ein Turm als .nbt, beide ohne Bild. */
  private static void writeHut() throws IOException {
    String[] blocks = {"air", "stone_bricks", "oak_planks", "spruce_planks", "glass", "oak_log"};
    CompoundTag palette = new CompoundTag();
    for (int i = 0; i < blocks.length; i++) {
      palette.putInt("minecraft:" + blocks[i], i);
    }
    int size = 9;
    int height = 8;
    byte[] data = new byte[size * size * height];
    for (int y = 0; y < height; y++) {
      for (int z = 0; z < size; z++) {
        for (int x = 0; x < size; x++) {
          int edge = Math.min(Math.min(x, size - 1 - x), Math.min(z, size - 1 - z));
          int block = 0;
          if (y == 0) {
            block = 1;
          } else if (y < 4 && edge == 0) {
            boolean corner = (x == 0 || x == size - 1) && (z == 0 || z == size - 1);
            block = corner ? 5 : y == 2 && (x + z) % 3 == 0 ? 4 : 2;
          } else if (y >= 4 && edge >= y - 4) {
            block = 3;
          }
          data[(y * size + z) * size + x] = (byte) block;
        }
      }
    }
    CompoundTag hut = new CompoundTag();
    hut.putShort("Width", (short) size);
    hut.putShort("Height", (short) height);
    hut.putShort("Length", (short) size);
    hut.put("Palette", palette);
    hut.putByteArray("BlockData", data);
    NbtIo.writeCompressed(hut, SCHEMATICS.resolve("huette.schem"));

    ListTag states = new ListTag();
    for (String name : List.of("stone_bricks", "red_wool")) {
      CompoundTag state = new CompoundTag();
      state.putString("Name", "minecraft:" + name);
      states.add(state);
    }
    ListTag placed = new ListTag();
    for (int y = 0; y < 10; y++) {
      for (int i = 0; i < 9; i++) {
        CompoundTag block = new CompoundTag();
        block.put("pos", numbers(i % 3, y, i / 3));
        block.putInt("state", y == 9 ? 1 : 0);
        placed.add(block);
      }
    }
    CompoundTag tower = new CompoundTag();
    tower.put("size", numbers(3, 10, 3));
    tower.put("palette", states);
    tower.put("blocks", placed);
    NbtIo.writeCompressed(tower, SCHEMATICS.resolve("turm.nbt"));
  }

  private static ListTag numbers(int... values) {
    ListTag list = new ListTag();
    for (int value : values) {
      list.add(IntTag.valueOf(value));
    }
    return list;
  }

  private void everyTab() {
    this.press(Keys.F8);
    this.expectWindow(true);
    List<String> tabs = this.game.computeOnClient(client -> {
      List<String> names = new ArrayList<>();
      for (Widget widget : allWidgets()) {
        if (widget.hasId("lager-tab") || widget.hasId("lager-tab-active")) {
          names.add(widget.plainText());
        }
      }
      return names;
    });
    this.check(tabs.size() == 9, "Reiter: " + tabs);
    int number = 10;
    for (String tab : tabs) {
      this.click(tab);
      this.picture(number++ + "-reiter");
    }
  }

  private void search() {
    this.clickText("lagermod.tab.items");
    this.clickId("lager-search");
    this.game.getInput().typeChars("diam");
    // Die Suche wartet kurz, bis man fertig getippt hat
    this.game.waitTicks(15);
    this.picture("20-suche");
    this.clickId("lager-card");
    this.picture("21-item-gewaehlt");
    this.clickText("lagermod.btn.pin");
  }

  private void guide(TestSingleplayerContext world) {
    this.clickText("lagermod.btn.guide");
    this.expectWindow(false);
    // Wand vor das Fass: der Rahmen muss trotzdem zu sehen sein
    world.getServer().runCommand("fill -2 100 -5 -2 102 3 minecraft:stone_bricks");
    this.stand(world, 2.5, -4.0, 53, 10);
    this.picture("30-wegweiser");
    world.getServer().runCommand("fill -2 100 -5 -2 102 3 minecraft:air");
    this.stand(world, -2.0, 0.5, 90, 40);
    this.picture("31-angekommen");
  }

  private void hudEditor() {
    this.press(Keys.F9);
    this.expectWindow(true);
    this.picture("40-hud-editor");
    this.press(Keys.F9);
    this.expectWindow(false);
    this.picture("41-hud-nach-editor");
  }

  private void command() {
    this.game.runOnClient(client -> client.player.connection.sendCommand("lager diam"));
    this.game.waitTicks(5);
    this.picture("50-befehl");
    this.game.runOnClient(client -> client.player.connection.sendCommand("lager"));
    this.game.waitTicks(5);
    this.expectWindow(true);
    this.press(Keys.F8);
    this.expectWindow(false);
  }

  /** Zuerst, was die Mod selbst von GitHub gelesen hat, danach eine erfundene neue Version. */
  private void updateNotice() {
    // Die Neuigkeiten richten sich nach der Sprache des Computers
    this.game.runOnClient(client ->
        Locale.setDefault(LANGUAGE.startsWith("de") ? Locale.GERMANY : Locale.US));
    boolean online = this.game.computeOnClient(client -> UpdateCheck.available());
    this.press(Keys.F8);
    this.expectWindow(true);
    this.check(this.hasId("lager-upd-pill") == online,
        "Update-Hinweis passt nicht, online gibt es ein Update: " + online);
    if (online) {
      this.picture("58-update-von-github");
      this.clickId("lager-upd-pill");
      this.picture("59-update-box-von-github");
      this.clickText("lagermod.update.later");
    }
    this.press(Keys.F8);
    this.game.runOnClient(client -> {
      setUpdate("changesDe", List.of("Hinweis im Lager (F8), wenn ein neues Update da ist",
          "Der Knopf führt direkt zu CurseForge"));
      setUpdate("changesEn", List.of("Notice in the storage (F8) when a new update is out",
          "The button takes you straight to CurseForge"));
      setUpdate("fabricUrl", "https://www.curseforge.com/minecraft/mc-mods/lagermod");
      setUpdate("latest", "1.1.0");
    });
    this.press(Keys.F8);
    this.expectWindow(true);
    this.picture("60-update-knopf");
    this.clickId("lager-upd-pill");
    String version = this.game.computeOnClient(client -> UpdateCheck.current());
    this.check(version.matches("[0-9.]+(-beta\\.[0-9]+)?"), "Falsche Version: " + version);
    this.check(this.hasId("lager-btn-update-open"), "Der Knopf zu CurseForge fehlt");
    this.picture("61-update-box");
    this.clickText("lagermod.update.later");
    this.check(!this.hasId("lager-btn-update-open"), "Die Update-Box ist noch offen");
    this.press(Keys.F8);
    this.expectWindow(false);
  }

  /** Farbe vom Update-Knopf im HUD-Editor auf Türkis stellen und im Lager ansehen. */
  private void updateColor() throws ReflectiveOperationException, IOException {
    this.press(Keys.F9);
    this.expectWindow(true);
    this.game.runOnClient(client -> {
      Object editor = editor();
      float y = (float) field(colorRow(editor), "y").get(colorRow(editor));
      field(editor, "scroll").set(editor, y - (float) field(editor, "contentTop").get(editor) - 60);
    });
    this.game.waitTicks(3);
    this.picture("62-farbe-orange");
    // Zweites Farbfeld: Türkis
    float[] place = this.game.computeOnClient(client -> {
      Object editor = editor();
      var rowX = editor.getClass().getDeclaredMethod("rowX");
      rowX.setAccessible(true);
      Object row = colorRow(editor);
      return new float[] {(float) rowX.invoke(editor) + 19, (float) field(row, "y").get(row) + 5};
    });
    this.moveMouse(place[0], place[1]);
    this.game.getInput().pressMouse(Keys.MOUSE_LEFT);
    this.game.waitTicks(3);
    this.picture("63-farbe-tuerkis");
    this.press(Keys.F9);
    this.expectWindow(false);
    this.press(Keys.F8);
    this.expectWindow(true);
    this.check(this.hasId("lager-upd-pill-c1"), "Der Update-Knopf hat nicht die neue Farbe");
    this.picture("64-update-knopf-tuerkis");
    this.press(Keys.F8);
    this.expectWindow(false);
    String saved = Files.readString(Path.of("config", "lagermod", "einstellungen.json"));
    this.check(saved.contains(String.valueOf(0x22D3EE)), "Die Farbe wurde nicht gespeichert");
  }

  /** Lager aus älteren Versionen: jede Kiste kommt zu dem Server, auf dem sie gescannt wurde. */
  private static void oldStorages() {
    Storage old = new Storage("Mein Lager");
    String[] servers = {"mc.opsucht.net", "OPSUCHT.net", "tom.aternos.me", "max.aternos.me", null};
    for (int i = 0; i < servers.length; i++) {
      StorageChest chest = new StorageChest("1", String.valueOf(i + 1), ChestPosition.values()[0]);
      if (servers[i] != null) {
        chest.setLocation(new ChestLocation(servers[i], "overworld", i, 64, 0));
      }
      old.getChests().add(chest);
    }
    LagerStore store = new LagerStore();
    store.allStorages().add(old);
    store.repair();
    int opsucht = 0;
    int tom = 0;
    for (Storage storage : store.allStorages()) {
      if ("opsucht.net".equals(storage.getServer())) {
        opsucht += storage.getChests().size();
      } else if ("tom.aternos.me".equals(storage.getServer())) {
        tom += storage.getChests().size();
      }
    }
    if (opsucht != 3 || tom != 1) {
      throw new AssertionError("Alte Kisten falsch verteilt: OPSUCHT " + opsucht + ", Tom " + tom);
    }
  }

  /** Jeder Server hat sein eigenes Lager: Einzelspieler, Tom-Server (leer) und wieder zurück. */
  private void serverStorages() throws ReflectiveOperationException, IOException {
    var supplier = LagerStore.class.getDeclaredField("serverSupplier");
    supplier.setAccessible(true);
    @SuppressWarnings("unchecked")
    var real = (java.util.function.Supplier<String>) supplier.get(null);
    this.check("local".equals(this.game.computeOnClient(client -> real.get())),
        "Der Einzelspieler wird nicht erkannt");
    this.press(Keys.F8);
    this.check(this.hasId("lager-card"), "Das Lager im Einzelspieler ist leer");
    this.picture("65-lager-einzelspieler");
    this.press(Keys.F8);

    this.game.runOnClient(client -> LagerStore.setServerSupplier(() -> "tom-server.de"));
    this.press(Keys.F8);
    this.check(!this.hasId("lager-card"), "Auf dem neuen Server sind fremde Items zu sehen");
    this.picture("66-lager-anderer-server");
    this.serverName();
    this.press(Keys.F8);

    this.game.runOnClient(client -> LagerStore.setServerSupplier(real));
    this.press(Keys.F8);
    this.check(this.hasId("lager-card"), "Die Items sind nach der Rückkehr weg");
    this.picture("67-lager-wieder-zurueck");
    this.press(Keys.F8);
    this.expectWindow(false);
  }

  /** Eigenen Namen für den Server eintippen, speichern und wieder wegnehmen. */
  private void serverName() {
    this.clickText("lagermod.tab.storages");
    Widget field = this.game.computeOnClient(client -> {
      List<Widget> fields = new ArrayList<>(allWidgets());
      fields.removeIf(widget -> !widget.hasId("lager-field"));
      // 0 = Name vom Lager, 1 = Name vom Server, danach die Kategorie
      return fields.get(1);
    });
    this.clickFirst("Feld für den Server-Namen", widget -> widget == field);
    this.game.getInput().typeChars("Tom-Server");
    this.game.waitTicks(3);
    this.clickText("lagermod.btn.save");
    this.check(this.subtitle().contains("Tom-Server"), "Der Name fehlt: " + this.subtitle());
    this.picture("68-server-name");
    this.clickText("lagermod.btn.reset_name");
    this.check(this.subtitle().contains("tom-server.de"),
        "Die Adresse ist nicht zurück: " + this.subtitle());
    this.clickText("lagermod.tab.items");
  }

  /** Die Zeile oben im Fenster mit Lager und Server. */
  private String subtitle() {
    String start = this.game.computeOnClient(client -> I18n.translate(
        "lagermod.gui.subtitle_server", "Mein Lager", ""));
    return this.game.computeOnClient(client -> allWidgets().stream().map(Widget::plainText)
        .filter(text -> text.startsWith(start.strip())).findFirst().orElse(""));
  }

  private static Object editor() {
    return ((ActivityScreen) Compat.currentScreen()).activity();
  }

  /** Die Zeile mit den Farbfeldern steht direkt unter ihrer Überschrift. */
  private static Object colorRow(Object editor) throws ReflectiveOperationException {
    List<?> rows = (List<?>) field(editor, "rows").get(editor);
    for (int i = 0; i < rows.size(); i++) {
      if (rows.get(i).getClass().getSimpleName().equals("HintRow")
          && field(rows.get(i), "key").get(rows.get(i)).equals("lagermod.editor.updateColor")) {
        return rows.get(i + 1);
      }
    }
    throw new AssertionError("Die Farbe vom Update-Knopf fehlt im HUD-Editor");
  }

  private static java.lang.reflect.Field field(Object target, String name)
      throws NoSuchFieldException {
    for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
      try {
        java.lang.reflect.Field found = type.getDeclaredField(name);
        found.setAccessible(true);
        return found;
      } catch (NoSuchFieldException exception) {
        // In der Oberklasse weitersuchen
      }
    }
    throw new NoSuchFieldException(name);
  }

  /** Eigenes Ladebild: am Anfang aus, im HUD-Editor einschalten, neu laden und ansehen. */
  private void startScreen() {
    this.check(!StartbildSetting.enabled() && !Startbild.active(), "Das Ladebild ist schon an");
    this.loadingPicture("70-ladebild-aus");
    this.press(Keys.F9);
    this.expectWindow(true);
    this.picture("71-schalter-aus");
    // Der Schalter in der ersten Zeile des Abschnitts "Startbild"
    this.moveMouse(218, 190);
    this.game.getInput().pressMouse(Keys.MOUSE_LEFT);
    this.game.waitTicks(3);
    this.check(StartbildSetting.enabled(), "Der Schalter lässt sich nicht einschalten");
    this.check(Files.isRegularFile(Path.of("config", "lagermod", "startbild.json")),
        "Der Schalter wurde nicht gespeichert");
    this.picture("72-schalter-an");
    this.press(Keys.F9);
    this.expectWindow(false);
    this.check(!Startbild.active(), "Das Ladebild gilt schon vor dem Neuladen");

    this.reload();
    this.check(Startbild.active(), "Das Ladebild gilt nach dem Neuladen nicht");
    this.loadingPicture("73-ladebild-an");

    this.game.runOnClient(client -> StartbildSetting.setEnabled(false));
    this.reload();
    this.check(!Startbild.active(), "Das Ladebild ist nach dem Ausschalten noch an");
    this.loadingPicture("74-ladebild-wieder-aus");
  }

  private void reload() {
    var reload = this.game.computeOnClient(client -> client.reloadResourcePacks());
    this.game.waitFor(client -> reload.isDone(), 2400);
    this.game.waitTicks(60);
  }

  /** Das Ladebild bleibt bei 62 % stehen, damit das Bild in Ruhe entstehen kann. */
  private void loadingPicture(String name) {
    ReloadInstance loading = new ReloadInstance() {
      @Override
      public CompletableFuture<?> done() {
        return new CompletableFuture<>();
      }

      @Override
      public float getActualProgress() {
        return 0.62F;
      }
    };
    this.game.runOnClient(client -> Overlays.show(client,
        new LoadingOverlay(client, loading, error -> { }, false)));
    this.game.waitTicks(60);
    this.picture(name);
    this.game.runOnClient(client -> Overlays.show(client, null));
    this.game.waitTicks(5);
  }

  private static void setUpdate(String field, Object value) {
    try {
      var target = UpdateCheck.class.getDeclaredField(field);
      target.setAccessible(true);
      target.set(null, value);
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError(exception);
    }
  }

  // ----- Hilfen -----

  private boolean hasId(String id) {
    return this.game.computeOnClient(
        client -> allWidgets().stream().anyMatch(widget -> widget.hasId(id)));
  }

  private void press(int key) {
    this.game.getInput().pressKey(key);
    this.game.waitTicks(5);
  }

  private void picture(String name) {
    this.game.waitTicks(2);
    this.game.takeScreenshot(name);
  }

  private void check(boolean good, String message) {
    if (!good) {
      this.picture("99-fehler");
      throw new AssertionError(message);
    }
  }

  private void expectWindow(boolean open) {
    boolean found = this.game.computeOnClient(
        client -> Compat.currentScreen() instanceof ActivityScreen);
    this.check(found == open, open ? "Das Fenster ist nicht offen" : "Das Fenster ist noch offen");
  }

  private static List<Widget> allWidgets() {
    List<Widget> found = new ArrayList<>();
    if (Compat.currentScreen() instanceof ActivityScreen screen) {
      collect(screen.activity().root(), found);
    }
    return found;
  }

  private static void collect(Widget widget, List<Widget> found) {
    found.add(widget);
    widget.getChildren().forEach(child -> collect(child, found));
  }

  private void clickText(String translationKey) {
    this.click(this.game.computeOnClient(client -> I18n.translate(translationKey)));
  }

  private void click(String text) {
    this.clickFirst(text, widget -> widget.plainText().contains(text));
  }

  private void clickId(String id) {
    this.clickFirst(id, widget -> widget.hasId(id));
  }

  private void clickFirst(String name, java.util.function.Predicate<Widget> wanted) {
    float[] position = this.game.computeOnClient(client -> {
      for (Widget widget : allWidgets()) {
        if (wanted.test(widget)) {
          float x = (widget.left() + widget.right()) / 2.0F;
          float y = (widget.top() + widget.bottom()) / 2.0F;
          // Nur was man wirklich anklicken kann, keine Überschrift mit demselben Text
          if (Compat.currentScreen() instanceof ActivityScreen screen
              && screen.activity().root().pressableAt(x, y) == widget) {
            return new float[] {x, y};
          }
        }
      }
      return null;
    });
    this.check(position != null, "Nicht gefunden: " + name);
    this.moveMouse(position[0], position[1]);
    this.game.getInput().pressMouse(Keys.MOUSE_LEFT);
    this.game.waitTicks(3);
  }

  private void moveMouse(float x, float y) {
    this.game.getInput().setCursorPos(x * GUI_SCALE, y * GUI_SCALE);
  }
}
