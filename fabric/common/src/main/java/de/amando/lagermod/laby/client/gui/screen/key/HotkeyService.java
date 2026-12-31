package de.amando.lagermod.laby.client.gui.screen.key;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Tasten, die im Spiel etwas öffnen. */
public final class HotkeyService {

  /** Art der Taste. */
  public enum Type {
    TOGGLE
  }

  private final List<Hotkey> hotkeys = new ArrayList<>();

  public void register(String id, BooleanSupplier active, Supplier<Key> key, Supplier<Type> type,
      Consumer<Boolean> action) {
    this.hotkeys.add(new Hotkey(active, key, action));
  }

  /** @return true, wenn die Taste zu LagerMod gehört */
  public boolean press(Key pressed) {
    boolean used = false;
    for (Hotkey hotkey : this.hotkeys) {
      if (pressed != Key.NONE && hotkey.key.get() == pressed && hotkey.active.getAsBoolean()) {
        hotkey.action.accept(true);
        used = true;
      }
    }
    return used;
  }

  private record Hotkey(BooleanSupplier active, Supplier<Key> key, Consumer<Boolean> action) {
  }
}
