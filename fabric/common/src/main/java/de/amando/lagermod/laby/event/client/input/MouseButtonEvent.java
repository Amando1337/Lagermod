package de.amando.lagermod.laby.event.client.input;

import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.key.MouseButton;
import de.amando.lagermod.laby.event.Cancellable;

/** Maustaste in einem Fenster. */
public final class MouseButtonEvent extends Cancellable {

  /** Was mit der Maustaste passiert ist. */
  public enum Action {
    CLICK,
    RELEASE
  }

  private final Action action;
  private final MouseButton button;
  private final MutableMouse mouse;

  public MouseButtonEvent(Action action, MouseButton button, MutableMouse mouse) {
    this.action = action;
    this.button = button;
    this.mouse = mouse;
  }

  public Action action() {
    return this.action;
  }

  public MouseButton button() {
    return this.button;
  }

  public MutableMouse mouse() {
    return this.mouse;
  }
}
