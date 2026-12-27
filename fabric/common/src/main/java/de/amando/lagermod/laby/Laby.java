package de.amando.lagermod.laby;

import de.amando.lagermod.laby.api.LabyAPI;
import de.amando.lagermod.laby.api.References;

/** Einstieg in die nachgebaute LabyMod-Schnittstelle. */
public final class Laby {

  private static final LabyAPI API = new LabyAPI();
  private static final References REFERENCES = new References();

  private Laby() {
  }

  public static LabyAPI labyAPI() {
    return API;
  }

  public static References references() {
    return REFERENCES;
  }
}
