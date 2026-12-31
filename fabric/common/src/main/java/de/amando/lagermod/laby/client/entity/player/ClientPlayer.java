package de.amando.lagermod.laby.client.entity.player;

import de.amando.lagermod.fabric.FrameTime;
import de.amando.lagermod.laby.util.math.position.Position;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Der eigene Spieler, nur lesen. */
public record ClientPlayer(LocalPlayer player) {

  /** Fuß-Position, zwischen zwei Ticks weich berechnet. */
  public Position position() {
    Vec3 position = this.player.getPosition(FrameTime.partialTick());
    return new Position(position.x, position.y, position.z);
  }

  public float getEyeHeight() {
    return this.player.getEyeHeight();
  }

  public float getRotationYaw() {
    return this.player.getViewYRot(FrameTime.partialTick());
  }

  public float getRotationPitch() {
    return this.player.getViewXRot(FrameTime.partialTick());
  }
}
