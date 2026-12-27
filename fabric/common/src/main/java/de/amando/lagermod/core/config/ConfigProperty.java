package de.amando.lagermod.core.config;

/**
 * One setting with its default value. Same shape as the setting objects of the LabyMod version,
 * so the shared code reads and writes settings the same way.
 *
 * @param <T> the value type
 */
public final class ConfigProperty<T> {

  private final T defaultValue;
  private T value;

  public ConfigProperty(T defaultValue) {
    this.defaultValue = defaultValue;
    this.value = defaultValue;
  }

  public T get() {
    return this.value;
  }

  public void set(T value) {
    this.value = value;
  }

  public T defaultValue() {
    return this.defaultValue;
  }

  /** Back to the default value. */
  public void reset() {
    this.value = this.defaultValue;
  }
}
