package de.amando.lagermod.fabric;

/** Wie weit das aktuelle Bild zwischen zwei Ticks liegt (0 bis 1). */
public final class FrameTime {

  private static float partialTick = 1.0F;

  private FrameTime() {
  }

  public static float partialTick() {
    return partialTick;
  }

  public static void set(float value) {
    partialTick = value;
  }
}
