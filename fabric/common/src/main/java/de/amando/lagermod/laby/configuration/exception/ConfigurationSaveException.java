package de.amando.lagermod.laby.configuration.exception;

/** Einstellungen konnten nicht gespeichert werden. */
public class ConfigurationSaveException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public ConfigurationSaveException(Throwable cause) {
    super(cause);
  }
}
