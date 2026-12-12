package de.amando.lagermod.core.marker;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ChestLocation;
import de.amando.lagermod.core.data.StorageChest;
import de.amando.lagermod.core.scan.ScanController;
import de.amando.lagermod.core.ui.Labels;
import java.util.List;
import java.util.Objects;
import net.labymod.api.client.chat.ActionBar;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextColor;
import net.labymod.api.client.entity.player.ClientPlayer;
import net.labymod.api.event.Phase;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.lifecycle.GameTickEvent;
import net.labymod.api.event.client.render.world.RenderBlockSelectionBoxEvent;
import net.labymod.api.event.client.world.WorldLeaveEvent;
import net.labymod.api.util.Color;
import net.labymod.api.util.math.position.Position;

/**
 * Wegweiser zu einer Kiste: Die Aktionsleiste zeigt Richtung und Entfernung, und schaut man die
 * Kiste an, bekommt ihr Auswahlrahmen die Lila-Farbe von LagerMod. Reine Anzeige, vom
 * OPSUCHT-Support erlaubt. Markiert werden nur Kisten, die man selbst eingetragen hat.
 */
public class MarkerController {

  private static final int MAX_TICKS = 20 * 90;
  private static final double ARRIVED_DISTANCE = 3.5;
  private static final Color LINE = Color.of(0xFFA855F7);
  private static final Color OVERLAY = Color.of(0x40A855F7);
  private static final TextColor ACCENT = TextColor.color(0xA855F7);
  private static final TextColor TEXT = TextColor.color(0xE0E0EA);
  private static final String[] ARROWS = {"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"};

  private final LagerAddon addon;
  private StorageChest target;
  private String targetItem;
  private ActionBar actionBar;
  private int ticks;

  public MarkerController(LagerAddon addon) {
    this.addon = addon;
  }

  /** Ergebnis von {@link #startNearest(List, String)}. */
  public enum StartResult {
    STARTED,
    DISABLED,
    NO_POSITION,
    OTHER_WORLD
  }

  /** Startet den Wegweiser zur nächsten dieser Kisten (nur Kisten mit Position in dieser Welt). */
  public StartResult startNearest(List<StorageChest> chests, String itemName) {
    if (!this.addon.configuration().marker().get()) {
      return StartResult.DISABLED;
    }
    StorageChest nearest = null;
    double nearestDistance = Double.MAX_VALUE;
    boolean anyPosition = false;
    for (StorageChest chest : chests) {
      if (chest.getLocation() != null) {
        anyPosition = true;
      }
      double distance = this.distanceTo(chest);
      if (distance < nearestDistance) {
        nearestDistance = distance;
        nearest = chest;
      }
    }
    if (nearest == null) {
      return anyPosition ? StartResult.OTHER_WORLD : StartResult.NO_POSITION;
    }
    return this.start(nearest, itemName) ? StartResult.STARTED : StartResult.OTHER_WORLD;
  }

  /** Entfernung zur Kiste, oder MAX_VALUE, wenn sie keine Position hat oder woanders liegt. */
  public double distanceTo(StorageChest chest) {
    ClientPlayer player = this.addon.labyAPI().minecraft().getClientPlayer();
    ChestLocation location = chest.getLocation();
    if (player == null || location == null
        || !Objects.equals(location.getServer(), ScanController.currentServer())
        || !Objects.equals(location.getWorld(), ScanController.currentWorld())) {
      return Double.MAX_VALUE;
    }
    Position position = player.position();
    return location.distanceTo(position.getX(), position.getY(), position.getZ());
  }

  /**
   * Startet den Wegweiser.
   *
   * @return false, wenn die Kiste keine Position hat oder in einer anderen Welt liegt
   */
  public boolean start(StorageChest chest, String itemName) {
    ChestLocation location = chest.getLocation();
    if (location == null || !this.addon.configuration().marker().get()
        || !Objects.equals(location.getServer(), ScanController.currentServer())
        || !Objects.equals(location.getWorld(), ScanController.currentWorld())) {
      return false;
    }
    this.stop();
    this.target = chest;
    this.targetItem = itemName;
    this.ticks = 0;
    return true;
  }

  public void stop() {
    this.target = null;
    if (this.actionBar != null) {
      this.actionBar.remove();
      this.actionBar = null;
    }
  }

  @Subscribe
  public void onTick(GameTickEvent event) {
    if (event.phase() != Phase.POST || this.target == null) {
      return;
    }
    ClientPlayer player = this.addon.labyAPI().minecraft().getClientPlayer();
    ChestLocation location = this.target.getLocation();
    if (player == null || location == null || ++this.ticks > MAX_TICKS) {
      this.stop();
      return;
    }

    Position position = player.position();
    double distance = location.distanceTo(position.getX(), position.getY() + 1.6,
        position.getZ());
    Component message;
    if (distance <= ARRIVED_DISTANCE) {
      message = Component.translatable("lagermod.marker.arrived",
          Component.text(this.targetItem), Labels.chest(this.target))
          .color(ACCENT);
      if (this.ticks > 60) {
        // Angekommen: noch kurz anzeigen, dann ausblenden
        this.ticks = Math.max(this.ticks, MAX_TICKS - 60);
      }
    } else {
      double dx = location.getX() + 0.5 - position.getX();
      double dz = location.getZ() + 0.5 - position.getZ();
      double dy = location.getY() + 0.5 - (position.getY() + 1.6);
      // Minecraft: Yaw 0 = Süden (+Z), steigt im Uhrzeigersinn
      double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
      double diff = wrapDegrees(targetYaw - player.getRotationYaw());
      int sector = (int) Math.floorMod(Math.round(diff / 45.0), 8);
      String height = dy > 2.5 ? " ▲" : dy < -2.5 ? " ▼" : "";
      message = Component.translatable("lagermod.marker.way",
          Component.text(ARROWS[sector] + height).color(ACCENT),
          Component.text(this.targetItem), Labels.chest(this.target),
          Component.text(Math.round(distance))).color(TEXT);
    }

    if (!this.addon.configuration().markerActionBar().get()) {
      if (this.actionBar != null) {
        this.actionBar.remove();
        this.actionBar = null;
      }
      return;
    }
    if (this.actionBar == null) {
      this.actionBar = this.addon.labyAPI().minecraft().chatExecutor()
          .displayActionBarContinuous(message);
    } else {
      this.actionBar.setMessage(message);
    }
  }

  /** Schaut man die Zielkiste (oder ihre zweite Hälfte) an, wird ihr Rahmen lila. */
  @Subscribe
  public void onSelectionBox(RenderBlockSelectionBoxEvent event) {
    if (this.target == null || this.target.getLocation() == null
        || !this.addon.configuration().markerFrame().get()) {
      return;
    }
    ChestLocation location = this.target.getLocation();
    ChestLocation looked = new ChestLocation(location.getServer(), location.getWorld(),
        event.getX(), event.getY(), event.getZ());
    if (location.sameBlock(looked) || location.isNeighbour(looked)) {
      event.setLineColor(LINE);
      event.setOverlayColor(OVERLAY);
    }
  }

  @Subscribe
  public void onWorldLeave(WorldLeaveEvent event) {
    this.stop();
  }

  private static double wrapDegrees(double degrees) {
    double wrapped = degrees % 360.0;
    if (wrapped >= 180.0) {
      wrapped -= 360.0;
    }
    if (wrapped < -180.0) {
      wrapped += 360.0;
    }
    return wrapped;
  }
}
