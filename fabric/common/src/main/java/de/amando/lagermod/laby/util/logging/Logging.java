package de.amando.lagermod.laby.util.logging;

import org.slf4j.Logger;

/** Schreibt ins Minecraft-Log. */
public final class Logging {

  private final Logger logger;

  public Logging(Logger logger) {
    this.logger = logger;
  }

  public void info(String message) {
    this.logger.info(message);
  }

  public void warn(String message) {
    this.logger.warn(message);
  }

  public void warn(String message, Throwable error) {
    this.logger.warn(message, error);
  }

  public void error(String message, Throwable error) {
    this.logger.error(message, error);
  }
}
