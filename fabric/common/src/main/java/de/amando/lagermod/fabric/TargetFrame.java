package de.amando.lagermod.fabric;

import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Zeichnet die Kanten eines Blocks auf den Bildschirm. Reine Anzeige. */
final class TargetFrame {

  /** Alles, was näher am Auge ist, würde riesig gezeichnet. */
  private static final double NEAR = 0.05;

  private TargetFrame() {
  }

  static void draw(ScreenCanvas canvas, int blockX, int blockY, int blockZ, int color) {
    Minecraft minecraft = Minecraft.getInstance();
    LocalPlayer player = minecraft.player;
    if (player == null || !minecraft.options.getCameraType().isFirstPerson()) {
      return;
    }
    float partialTick = FrameTime.partialTick();
    Vec3 eye = player.getEyePosition(partialTick);
    Vec3 forward = player.getViewVector(partialTick);
    double yaw = Math.toRadians(player.getViewYRot(partialTick));
    Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
    Vec3 up = right.cross(forward);
    float centerX = minecraft.getWindow().getGuiScaledWidth() / 2.0F;
    float centerY = minecraft.getWindow().getGuiScaledHeight() / 2.0F;
    double focal = centerY / Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2.0);

    float[][] corners = new float[8][];
    for (int i = 0; i < 8; i++) {
      Vec3 corner = new Vec3(blockX + (i & 1), blockY + (i >> 1 & 1), blockZ + (i >> 2 & 1))
          .subtract(eye);
      double depth = corner.dot(forward);
      if (depth > NEAR) {
        corners[i] = new float[] {(float) (centerX + corner.dot(right) / depth * focal),
            (float) (centerY - corner.dot(up) / depth * focal)};
      }
    }
    for (int from = 0; from < 8; from++) {
      for (int axis = 1; axis < 8; axis <<= 1) {
        int to = from | axis;
        if (to != from && corners[from] != null && corners[to] != null) {
          canvas.line(corners[from][0], corners[from][1], corners[to][0], corners[to][1], 1.5F,
              color);
        }
      }
    }
  }
}
