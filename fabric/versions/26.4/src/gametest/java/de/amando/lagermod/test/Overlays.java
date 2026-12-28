package de.amando.lagermod.test;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;

/** Zeigt ein Ladebild an, je nach Minecraft-Version. */
final class Overlays {

  private Overlays() {
  }

  static void show(Minecraft client, Overlay overlay) {
    client.gui.setOverlay(overlay);
  }
}
