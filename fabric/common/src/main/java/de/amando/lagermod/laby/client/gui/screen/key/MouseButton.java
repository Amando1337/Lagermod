package de.amando.lagermod.laby.client.gui.screen.key;

import de.amando.lagermod.version.Keys;

/** Eine Maustaste. */
public record MouseButton(int code) {

  public boolean isLeft() {
    return this.code == Keys.MOUSE_LEFT;
  }
}
