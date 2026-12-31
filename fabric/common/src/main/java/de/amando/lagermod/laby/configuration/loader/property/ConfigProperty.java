package de.amando.lagermod.laby.configuration.loader.property;

/**
 * Eine Einstellung mit Standardwert.
 *
 * @param <T> Typ des Werts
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

  public void reset() {
    this.value = this.defaultValue;
  }
}
