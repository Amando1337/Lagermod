package de.amando.lagermod.laby.addon;

import de.amando.lagermod.laby.configuration.loader.property.ConfigProperty;

/** Basis der Einstellungen. */
public abstract class AddonConfig {

  public abstract ConfigProperty<Boolean> enabled();
}
