package de.amando.lagermod.laby.models;

import net.minecraft.util.Util;

/** Das Betriebssystem des Spielers, nur zum Öffnen einer Internetseite. */
public final class OperatingSystem {

  private static final OperatingSystem CURRENT = new OperatingSystem();

  private OperatingSystem() {
  }

  public static OperatingSystem getPlatform() {
    return CURRENT;
  }

  /** Öffnet die Adresse im Browser. */
  public void openUrl(String url) {
    Util.getPlatform().openUri(url);
  }
}
