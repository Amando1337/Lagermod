package de.amando.lagermod.laby.client.gui.screen.key;

import de.amando.lagermod.version.Keys;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Eine Taste. Pro Nummer gibt es genau ein Objekt, deshalb geht der Vergleich mit ==. */
public final class Key {

  private static final Map<Integer, Key> KEYS = new ConcurrentHashMap<>();

  public static final Key NONE = of(Keys.UNKNOWN, "-");
  public static final Key ESCAPE = of(Keys.ESCAPE, "ESC");
  public static final Key ENTER = of(Keys.ENTER, "ENTER");
  public static final Key BACK = of(Keys.BACKSPACE, "BACKSPACE");
  public static final Key F8 = of(Keys.F8, "F8");
  public static final Key F9 = of(Keys.F9, "F9");

  private final int code;
  private String name;

  private Key(int code) {
    this.code = code;
  }

  public static Key of(int code) {
    return KEYS.computeIfAbsent(code, Key::new);
  }

  /** Mit dem Namen, der in den Steuerungs-Einstellungen steht. */
  public static Key of(int code, String name) {
    Key key = of(code);
    key.name = name;
    return key;
  }

  public int code() {
    return this.code;
  }

  public String getName() {
    return this.name == null ? String.valueOf(this.code) : this.name;
  }
}
