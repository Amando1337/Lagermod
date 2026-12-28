package de.amando.lagermod.laby.models.addon.info;

import net.fabricmc.loader.api.FabricLoader;

/** Angaben zur installierten Mod. */
public final class InstalledAddonInfo {

  /** Die Version aus fabric.mod.json, zum Beispiel 1.0.0-beta.1. */
  public String getVersion() {
    return FabricLoader.getInstance().getModContainer("lagermod")
        .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
  }
}
