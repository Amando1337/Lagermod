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
import net.labymod.api.Laby;
import net.labymod.api.client.gfx.pipeline.renderer.text.TextRenderingOptions;
import net.labymod.api.client.gui.screen.state.RoundedData;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.gui.window.Window;
import net.labymod.api.event.client.render.overlay.IngameOverlayRenderEvent;

/**
 * Wegweiser zu einer Kiste: Die Aktionsleiste zeigt Richtung und Entfernung, und schaut man die
 * Kiste an, bekommt ihr Auswahlrahmen die Lila-Farbe von LagerMod. Reine Anzeige, vom
 * OPSUCHT-Support erlaubt. Markiert werden nur Kisten, die man selbst eingetragen hat.
 */
public class MarkerController {

  private static final int MAX_TICKS = 20 * 90;
  private static final double ARRIVED_DISTANCE = 3.5;
  private static final RoundedData BOX_SHAPE = RoundedData.builder().setRadius(5.0F).build();

  /** Gewählte Wegweiser-Farbe (HUD-Editor), Standard Lila. */
  private int rgb() {
    return this.addon.configuration().markerColor().get() & 0xFFFFFF;
  }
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
          .color(TextColor.color(this.rgb()));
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
          Component.text(ARROWS[sector] + height).color(TextColor.color(this.rgb())),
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
      event.setLineColor(Color.of(0xFF000000 | this.rgb()));
      event.setOverlayColor(Color.of(0x40000000 | this.rgb()));
    }
  }

  /**
   * Zeichnet auf dem Bildschirm: oben einen Pfeil mit Abstand und Höhe, und um die Zielkiste einen
   * leuchtenden Rahmen (auch hinter Wänden). Reine Anzeige, es wird nichts angeklickt.
   */
  @Subscribe
  public void onOverlay(IngameOverlayRenderEvent event) {
    if (event.phase() != Phase.POST || event.isGuiHidden() || this.target == null
        || this.target.getLocation() == null) {
      return;
    }
    boolean glow = this.addon.configuration().markerGlow().get();
    boolean top = this.addon.configuration().markerTopBox().get();
    if (!glow && !top) {
      return;
    }
    ClientPlayer player = this.addon.labyAPI().minecraft().getClientPlayer();
    if (player == null) {
      return;
    }
    ChestLocation location = this.target.getLocation();
    Position position = player.position();
    double eyeY = position.getY() + player.getEyeHeight();
    double dx = location.getX() + 0.5 - position.getX();
    double dy = location.getY() + 0.5 - eyeY;
    double dz = location.getZ() + 0.5 - position.getZ();
    double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
    ScreenCanvas canvas = event.context().canvas();
    Window window = Laby.labyAPI().minecraft().minecraftWindow();
    float width = window.getScaledWidth();
    float height = window.getScaledHeight();
    int color = this.rgb();

    if (glow) {
      double yaw = Math.toRadians(player.getRotationYaw());
      double pitch = Math.toRadians(player.getRotationPitch());
      // Blickrichtung, rechts und oben (Minecraft: Yaw 0 = +Z, im Uhrzeigersinn)
      double fx = -Math.sin(yaw) * Math.cos(pitch);
      double fy = -Math.sin(pitch);
      double fz = Math.cos(yaw) * Math.cos(pitch);
      double rx = -Math.cos(yaw);
      double rz = -Math.sin(yaw);
      double ux = 0.0 * fz - rz * fy;
      double uy = rz * fx - rx * fz;
      double uz = rx * fy - 0.0 * fx;
      double depth = dx * fx + dy * fy + dz * fz;
      double side = dx * rx + dz * rz;
      double up = dx * ux + dy * uy + dz * uz;
      if (depth > 0.3) {
        double fov = 70.0;
        try {
          fov = Laby.labyAPI().minecraft().options().getFov();
        } catch (RuntimeException ignored) {
          // Standard-Sicht
        }
        double focal = (height / 2.0) / Math.tan(Math.toRadians(fov) / 2.0);
        float sx = (float) (width / 2.0 + side / depth * focal);
        float sy = (float) (height / 2.0 - up / depth * focal);
        float size = (float) Math.max(10.0, Math.min(80.0, focal / depth));
        if (sx > -size && sx < width + size && sy > -size && sy < height + size) {
          float half = size / 2.0F;
          // Weicher Schein, dann ein heller Rahmen
          canvas.submitRelativeRoundedRect(sx - half - 4, sy - half - 4, size + 8, size + 8,
              0x30000000 | color, BOX_SHAPE);
          canvas.submitRelativeRoundedRect(sx - half - 2, sy - half - 2, size + 4, size + 4,
              0x40000000 | color, BOX_SHAPE);
          float line = 1.5F;
          canvas.submitRelativeRect(sx - half, sy - half, size, line, 0xFF000000 | color);
          canvas.submitRelativeRect(sx - half, sy + half - line, size, line, 0xFF000000 | color);
          canvas.submitRelativeRect(sx - half, sy - half, line, size, 0xFF000000 | color);
          canvas.submitRelativeRect(sx + half - line, sy - half, line, size, 0xFF000000 | color);
          String label = Math.round(distance) + " m";
          canvas.submitText(label, sx - canvas.getTextWidth(label) / 2.0F, sy + half + 3,
              0xFF000000 | color, TextRenderingOptions.SHADOW);
        }
      }
    }

    if (top) {
      Component line1;
      Component line2;
      if (distance <= ARRIVED_DISTANCE) {
        line1 = Component.translatable("lagermod.marker.top_arrived", Labels.chest(this.target));
        line2 = Component.text(this.targetItem);
      } else {
        double flat = Math.sqrt(dx * dx + dz * dz);
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double diff = wrapDegrees(targetYaw - player.getRotationYaw());
        int sector = (int) Math.floorMod(Math.round(diff / 45.0), 8);
        line1 = Component.text(ARROWS[sector] + "  ").color(TextColor.color(color))
            .append(Component.text(this.targetItem + " · ").color(TextColor.color(0xFFFFFF)))
            .append(Labels.chest(this.target));
        long rise = Math.round(dy);
        line2 = rise > 1 ? Component.translatable("lagermod.marker.top_up",
                Component.text(Math.round(flat)), Component.text(rise))
            : rise < -1 ? Component.translatable("lagermod.marker.top_down",
                Component.text(Math.round(flat)), Component.text(-rise))
            : Component.translatable("lagermod.marker.top_way", Component.text(Math.round(flat)));
      }
      float w1 = canvas.getTextWidth(line1);
      float w2 = canvas.getTextWidth(line2);
      float boxW = Math.max(w1, w2) + 16;
      float boxX = (width - boxW) / 2.0F;
      float boxY = 6.0F;
      canvas.submitRelativeRoundedRect(boxX, boxY, boxW, 26, 0xD0120E1C, BOX_SHAPE);
      canvas.submitRelativeRect(boxX + 4, boxY + 25, boxW - 8, 1, 0xFF000000 | color);
      canvas.submitComponent(line1, (width - w1) / 2.0F, boxY + 4, 0xFFFFFFFF,
          TextRenderingOptions.SHADOW);
      canvas.submitComponent(line2, (width - w2) / 2.0F, boxY + 15,
          distance <= ARRIVED_DISTANCE ? 0xFF22C55E : 0xFF22D3EE, TextRenderingOptions.SHADOW);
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
