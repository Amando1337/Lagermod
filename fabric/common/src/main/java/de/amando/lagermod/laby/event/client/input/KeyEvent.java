package de.amando.lagermod.laby.event.client.input;

import de.amando.lagermod.laby.client.gui.screen.key.Key;
import de.amando.lagermod.laby.event.Cancellable;

/** Taste gedrückt oder losgelassen. */
public final class KeyEvent extends Cancellable {

  /** Was mit der Taste passiert ist. */
  public enum State {
    PRESS,
    UNPRESSED
  }

  private final State state;
  private final Key key;

  public KeyEvent(State state, Key key) {
    this.state = state;
    this.key = key;
  }

  public State state() {
    return this.state;
  }

  public Key key() {
    return this.key;
  }
}
