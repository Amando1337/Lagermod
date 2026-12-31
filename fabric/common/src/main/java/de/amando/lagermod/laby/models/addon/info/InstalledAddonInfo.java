package de.amando.lagermod.laby.models.addon.info;

import net.fabricmc.loader.api.FabricLoader;

/** Angaben zur installierten Mod. */
public final class InstalledAddonInfo {

  /** Die Version aus fabric.mod.json ohne den Minecraft-Teil: aus 1.0.0+26.4 wird 1.0.0. */
  public String getVersion() {
    return FabricLoader.getInstance().getModContainer("lagermod")
        .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
        .map(version -> version.split("\\+", 2)[0]).orElse("");
  }
}
