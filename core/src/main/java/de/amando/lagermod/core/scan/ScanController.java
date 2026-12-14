package de.amando.lagermod.core.scan;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ChestLocation;
import de.amando.lagermod.core.data.StorageChest;
import de.amando.lagermod.core.data.StoredItem;
import de.amando.lagermod.core.item.ItemNames;
import de.amando.lagermod.core.ui.LagerScreen;
import de.amando.lagermod.core.ui.Labels;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.labymod.api.Laby;
import net.labymod.api.client.Minecraft;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.gfx.pipeline.renderer.text.TextRenderingOptions;
import net.labymod.api.client.gui.mouse.MutableMouse;
import net.labymod.api.client.gui.screen.ScreenInstance;
import net.labymod.api.client.gui.screen.container.ContainerScreenView;
import net.labymod.api.client.gui.screen.container.ContainerSlotView;
import net.labymod.api.client.gui.screen.key.Key;
import net.labymod.api.client.gui.screen.state.RoundedData;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.network.server.ServerData;
import net.labymod.api.client.resources.ResourceLocation;
import net.labymod.api.client.world.ClientWorld;
import net.labymod.api.client.world.item.Item;
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.client.world.phys.hit.BlockHitResult;
import net.labymod.api.client.world.phys.hit.HitResult;
import net.labymod.api.event.Phase;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.gui.screen.ScreenDisplayEvent;
import net.labymod.api.event.client.input.KeyEvent;
import net.labymod.api.event.client.input.MouseButtonEvent;
import net.labymod.api.event.client.render.ScreenRenderEvent;
import net.labymod.api.util.math.vector.IntVector3;

/**
 * Kisten-Scan: Ist eine Kiste offen, zeigt eine kleine Leiste über der Kiste
 * "Ins Lager übernehmen". Ein Klick darauf (oder die Lager-Taste) liest den sichtbaren Inhalt und
 * öffnet das Lagerfenster zum Bestätigen.
 *
 * <p>Regelkonform: Es wird nur gelesen, was ohnehin angezeigt wird. Es wird nie ein Slot
 * geklickt, nichts verschoben und nichts an den Server gesendet.</p>
 */
public class ScanController {

  private static final int BAR_BACKGROUND = 0xEB120E1C;
  private static final int BAR_BACKGROUND_HOVER = 0xF0221C30;
  private static final int BAR_ACCENT = 0xFFA855F7;
  private static final int BAR_UPDATE = 0xFF22D3EE;
  private static final int TEXT_COLOR = 0xFFFFFFFF;
  private static final float BAR_HEIGHT = 14.0F;
  private static final float BAR_GAP = 3.0F;
  private static final RoundedData BAR_SHAPE = RoundedData.builder().setRadius(4.0F).build();

  private final LagerAddon addon;

  /** Die gerade offene Kiste, oder null. */
  private ContainerScreenView view;
  /** Block, auf den beim Öffnen gezielt wurde. Menüs ohne Block bekommen keine Leiste. */
  private ChestLocation openedAt;
  /** Die offene Kiste ist eine Endertruhe (und sie soll ins eigene Lager). */
  private boolean ender;
  /** Art des geöffneten Blocks (Kiste, Fass, ...), null = unbekannt. */
  private String blockKind;
  private float barX;
  private float barY;
  private float barWidth;
  private boolean consumedPress;

  public ScanController(LagerAddon addon) {
    this.addon = addon;
  }

  @Subscribe
  public void onScreenDisplay(ScreenDisplayEvent event) {
    this.view = null;
    this.openedAt = null;
    this.ender = false;
    ScreenInstance screen = event.getScreen();
    if (screen == null) {
      return;
    }
    try {
      ContainerScreenView candidate = ContainerScreenView.of(screen);
      if (candidate != null && isStorageContainer(this.containerSlotCount(candidate))) {
        this.view = candidate;
        this.openedAt = this.lookedAtBlock();
        this.blockKind = this.openedAt == null ? null : blockKind(this.openedAt);
        if (this.openedAt != null && !isStorageBlock(this.openedAt)) {
          // Menü (z. B. /jobs) beim Anschauen eines anderen Blocks: keine Kiste
          this.openedAt = null;
        }
        this.ender = this.openedAt != null
            && this.addon.configuration().enderStorage().get()
            && isEnderChest(this.openedAt);
      }
    } catch (RuntimeException ignored) {
      // Kein Container-Bildschirm
    }
  }

  @Subscribe
  public void onScreenRender(ScreenRenderEvent event) {
    if (event.phase() != Phase.POST || !this.isBarVisible()) {
      return;
    }
    ContainerScreenView current = this.view;
    StorageChest known = this.knownChest();
    Component label = this.ender ? Component.translatable("lagermod.scan.bar_ender")
        : known != null
            ? Component.translatable("lagermod.scan.bar_update", Labels.chest(known))
            : Component.translatable("lagermod.scan.bar_new");

    ScreenCanvas canvas = event.screenContext().canvas();
    float textWidth = canvas.getTextWidth(label);
    this.barWidth = Math.max(textWidth + 16.0F, 120.0F);
    this.barX = current.left() + (current.width() - this.barWidth) / 2.0F;
    this.barY = current.top() - BAR_HEIGHT - BAR_GAP;
    if (this.barY < 2.0F) {
      this.barY = 2.0F;
    }

    MutableMouse mouse = event.screenContext().mouse();
    boolean hover = mouse != null && this.isOverBar(mouse.getXDouble(), mouse.getYDouble());
    canvas.submitRelativeRoundedRect(this.barX, this.barY, this.barWidth, BAR_HEIGHT,
        hover ? BAR_BACKGROUND_HOVER : BAR_BACKGROUND, BAR_SHAPE);
    canvas.submitRelativeRect(this.barX + 4.0F, this.barY + BAR_HEIGHT - 2.0F,
        this.barWidth - 8.0F, 1.0F, known != null ? BAR_UPDATE : BAR_ACCENT);
    canvas.submitComponent(label, this.barX + (this.barWidth - textWidth) / 2.0F,
        this.barY + (BAR_HEIGHT - canvas.getLineHeight()) / 2.0F, TEXT_COLOR,
        TextRenderingOptions.SHADOW);
  }

  @Subscribe
  public void onMouseButton(MouseButtonEvent event) {
    if (event.action() == MouseButtonEvent.Action.RELEASE) {
      if (this.consumedPress) {
        this.consumedPress = false;
        event.setCancelled(true);
      }
      return;
    }
    if (!this.isBarVisible() || !event.button().isLeft()) {
      return;
    }
    MutableMouse mouse = event.mouse();
    if (this.isOverBar(mouse.getXDouble(), mouse.getYDouble())) {
      this.consumedPress = true;
      event.setCancelled(true);
      this.scan();
    }
  }

  /** Die Lager-Taste (Standard F8) scannt, solange eine Kiste offen ist. */
  @Subscribe
  public void onKey(KeyEvent event) {
    if (event.state() != KeyEvent.State.PRESS || this.view == null || this.openedAt == null
        || !this.addon.configuration().enabled().get()) {
      return;
    }
    Key key = this.addon.configuration().openKey().get();
    if (key != null && event.key() == key) {
      event.setCancelled(true);
      this.scan();
    }
  }

  private boolean isBarVisible() {
    return this.view != null && this.openedAt != null
        && this.addon.configuration().enabled().get()
        && this.addon.configuration().scanBar().get();
  }

  private boolean isOverBar(double x, double y) {
    return x >= this.barX && x <= this.barX + this.barWidth
        && y >= this.barY && y <= this.barY + BAR_HEIGHT;
  }

  private StorageChest knownChest() {
    if (this.ender) {
      return this.addon.lager().enderChest();
    }
    return this.addon.lager().scanStorage().findChestAt(this.openedAt);
  }

  /** Liest die Kiste und öffnet das Lagerfenster zum Bestätigen. Es wird nichts geklickt. */
  private void scan() {
    ContainerScreenView current = this.view;
    if (current == null) {
      return;
    }
    Map<String, ScanSession.ScannedStack> merged = new LinkedHashMap<>();
    int slots = 0;
    int usedSlots = 0;
    boolean countShulkers = this.addon.configuration().countShulkers().get();
    for (int index = 0; index < current.slotCount(); index++) {
      ContainerSlotView slot = current.slot(index);
      if (slot == null || slot.isPlayerInventory()) {
        continue;
      }
      slots++;
      ItemStack stack = slot.itemStack();
      if (stack == null || stack.isAir() || stack.getSize() <= 0) {
        continue;
      }
      usedSlots++;
      add(merged, stack, stack.getSize(), false);
      if (countShulkers) {
        // Inhalt von Shulkerboxen mitzählen: wird nur aus den Item-Daten gelesen
        for (ItemStack inner : ShulkerContents.read(stack)) {
          add(merged, inner, inner.getSize(), true);
        }
      }
    }

    List<ScanSession.ScannedStack> items = new ArrayList<>(merged.values());
    items.sort((a, b) -> Integer.compare(b.amount(), a.amount()));
    ScanSession session = new ScanSession(items, this.ender ? null : this.openedAt,
        this.knownChest(), slots, usedSlots, this.ender, this.blockKind);
    this.view = null;
    this.addon.labyAPI().minecraft().executeOnRenderThread(() ->
        this.addon.labyAPI().minecraft().minecraftWindow()
            .displayScreen(new LagerScreen(this.addon, session)));
  }

  private static void add(Map<String, ScanSession.ScannedStack> merged, ItemStack stack,
      int amount, boolean inShulker) {
    if (stack == null || stack.isAir() || amount <= 0) {
      return;
    }
    String itemId = itemId(stack);
    String name = ItemNames.readableName(stack);
    boolean custom = ItemNames.hasCustomName(stack);
    String key = itemId + "|" + StoredItem.normalizeName(name);
    ScanSession.ScannedStack existing = merged.get(key);
    merged.put(key, new ScanSession.ScannedStack(itemId, name,
        (existing == null ? 0 : existing.amount()) + amount,
        existing == null ? stack : existing.icon(), custom,
        (existing == null ? 0 : existing.inShulker()) + (inShulker ? amount : 0)));
  }

  /**
   * Nur echte Lager-Behälter: Kisten, Fässer, Shulkerboxen und Endertruhen haben 27 oder 54
   * eigene Slots (immer ganze Reihen zu 9). Das eigene Inventar (Handwerk, Rüstung), Werkbank,
   * Öfen und ähnliche Fenster fallen damit raus.
   */
  private static boolean isStorageContainer(int slots) {
    return slots >= 27 && slots <= 54 && slots % 9 == 0;
  }

  private int containerSlotCount(ContainerScreenView candidate) {
    int count = 0;
    for (int index = 0; index < candidate.slotCount(); index++) {
      ContainerSlotView slot = candidate.slot(index);
      if (slot != null && !slot.isPlayerInventory()) {
        count++;
      }
    }
    return count;
  }

  static String itemId(ItemStack stack) {
    Item item = stack.getAsItem();
    ResourceLocation id = item == null ? null : item.getIdentifier();
    return id == null ? "unknown" : id.getNamespace() + ":" + id.getPath();
  }

  /** Ist an dieser Stelle eine Endertruhe? Wird nur aus der Welt gelesen. */
  /**
   * Ist der Block eine Kiste, Fass, Shulkerbox oder Endertruhe? Kann die ID nicht gelesen werden,
   * zählt er als Kiste (wie früher).
   */
  private static boolean isStorageBlock(ChestLocation location) {
    try {
      ClientWorld world = Laby.labyAPI().minecraft().clientWorld();
      if (world == null) {
        return true;
      }
      ResourceLocation id = world.getBlockState(location.getX(), location.getY(), location.getZ())
          .block().id();
      if (id == null) {
        return true;
      }
      String path = id.getPath();
      return path.endsWith("chest") || path.equals("barrel") || path.endsWith("shulker_box");
    } catch (RuntimeException e) {
      return true;
    }
  }

  /** "Kiste", "Fass", "Shulkerbox", ... aus der Block-ID, nur gelesen. */
  private static String blockKind(ChestLocation location) {
    try {
      ClientWorld world = Laby.labyAPI().minecraft().clientWorld();
      if (world == null) {
        return null;
      }
      ResourceLocation id = world.getBlockState(location.getX(), location.getY(), location.getZ())
          .block().id();
      if (id == null) {
        return null;
      }
      String path = id.getPath();
      if (path.endsWith("shulker_box")) {
        return "Shulkerbox";
      }
      if (path.equals("barrel")) {
        return "Fass";
      }
      if (path.equals("ender_chest")) {
        return "Endertruhe";
      }
      if (path.equals("trapped_chest")) {
        return "Redstone-Kiste";
      }
      if (path.contains("copper_chest")) {
        return "Kupferkiste";
      }
      return path.endsWith("chest") ? "Kiste" : null;
    } catch (RuntimeException e) {
      return null;
    }
  }

  private static boolean isEnderChest(ChestLocation location) {
    try {
      ClientWorld world = Laby.labyAPI().minecraft().clientWorld();
      if (world == null) {
        return false;
      }
      ResourceLocation id = world.getBlockState(location.getX(), location.getY(), location.getZ())
          .block().id();
      return id != null && "ender_chest".equals(id.getPath());
    } catch (RuntimeException e) {
      return false;
    }
  }

  private ChestLocation lookedAtBlock() {
    Minecraft minecraft = this.addon.labyAPI().minecraft();
    HitResult hit = minecraft.getHitResult();
    if (!(hit instanceof BlockHitResult blockHit)) {
      return null;
    }
    IntVector3 position = blockHit.getBlockPosition();
    if (position == null) {
      return null;
    }
    return new ChestLocation(currentServer(), currentWorld(), position.getX(), position.getY(),
        position.getZ());
  }

  /** Server-Adresse, damit gleiche Koordinaten auf anderen Servern nicht verwechselt werden. */
  public static String currentServer() {
    try {
      ServerData data = Laby.labyAPI().serverController().getCurrentServerData();
      return data == null || data.address() == null ? "local"
          : data.address().getHost().toLowerCase(Locale.ROOT);
    } catch (RuntimeException e) {
      return "unknown";
    }
  }

  public static String currentWorld() {
    try {
      ClientWorld world = Laby.labyAPI().minecraft().clientWorld();
      ResourceLocation dimension = world == null ? null : world.dimension();
      return dimension == null ? "unknown" : dimension.getNamespace() + ":" + dimension.getPath();
    } catch (RuntimeException e) {
      return "unknown";
    }
  }
}
