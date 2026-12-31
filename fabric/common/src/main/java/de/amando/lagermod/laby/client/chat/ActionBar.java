package de.amando.lagermod.laby.client.chat;

import de.amando.lagermod.version.Compat;
import de.amando.lagermod.laby.client.component.Component;

/** Text über der Schnellleiste, der stehen bleibt, bis er entfernt wird. */
public final class ActionBar {

  private static ActionBar current;
  private Component message;

  public ActionBar(Component message) {
    this.message = message;
    current = this;
  }

  public void setMessage(Component message) {
    this.message = message;
  }

  public void remove() {
    if (current == this) {
      current = null;
      Compat.setOverlayMessage(net.minecraft.network.chat.Component.empty());
    }
  }

  /** Jeden Tick: Minecraft blendet den Text sonst nach 3 Sekunden aus. */
  public static void tick() {
    if (current != null) {
      Compat.setOverlayMessage(current.message.toMinecraft());
    }
  }
}
