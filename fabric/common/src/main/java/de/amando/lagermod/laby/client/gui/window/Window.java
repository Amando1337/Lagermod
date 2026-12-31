package de.amando.lagermod.laby.client.gui.window;

import de.amando.lagermod.fabric.ActivityScreen;
import de.amando.lagermod.version.Compat;
import de.amando.lagermod.laby.client.gui.screen.LabyScreen;
import de.amando.lagermod.laby.client.gui.screen.activity.Activity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Das Spielfenster. */
public final class Window {

  public float getScaledWidth() {
    return Minecraft.getInstance().getWindow().getGuiScaledWidth();
  }

  public float getScaledHeight() {
    return Minecraft.getInstance().getWindow().getGuiScaledHeight();
  }

  public LabyScreen currentLabyScreen() {
    return Compat.currentScreen() instanceof ActivityScreen screen ? screen.activity() : null;
  }

  public void displayScreen(Activity activity) {
    Screen current = Compat.currentScreen();
    if (current instanceof AbstractContainerScreen<?> && Minecraft.getInstance().player != null) {
      // Kiste normal schließen, wie mit ESC. Sonst bliebe sie für den Server offen.
      Minecraft.getInstance().player.closeContainer();
    }
    Compat.setScreen(Compat.activityScreen(activity));
  }

  /** Nur zum Schließen gedacht: {@code null} führt zurück ins Spiel. */
  public void displayScreenRaw(Object nothing) {
    Compat.setScreen(null);
  }
}
