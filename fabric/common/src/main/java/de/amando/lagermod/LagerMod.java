package de.amando.lagermod;

import de.amando.lagermod.fabric.LagerRuntime;
import net.fabricmc.api.ClientModInitializer;

/** Einstieg der Fabric-Version von LagerMod. */
public final class LagerMod implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    new LagerRuntime().register();
  }
}
