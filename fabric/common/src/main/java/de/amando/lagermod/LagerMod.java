package de.amando.lagermod;

import de.amando.lagermod.core.LagerConfig;
import de.amando.lagermod.core.config.ConfigStore;
import de.amando.lagermod.core.data.LagerRepository;
import de.amando.lagermod.core.data.LagerService;
import java.io.IOException;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fabric-Einstieg von LagerMod. Lädt Einstellungen und Lager; Fenster und HUD folgen. */
public final class LagerMod implements ClientModInitializer {

  private static final Logger LOGGER = LoggerFactory.getLogger("LagerMod");
  private static LagerMod instance;

  private final LagerConfig config = new LagerConfig();
  private Path configFile;
  private LagerService lager;

  public static LagerMod get() {
    return instance;
  }

  @Override
  public void onInitializeClient() {
    instance = this;
    Path directory = FabricLoader.getInstance().getConfigDir().resolve("lagermod");
    this.configFile = directory.resolve("einstellungen.json");
    try {
      ConfigStore.load(this.config, this.configFile);
    } catch (IOException | RuntimeException exception) {
      LOGGER.warn("Einstellungen konnten nicht gelesen werden, Standardwerte gelten", exception);
    }
    // Eigene Lagerdatei: das Lager der LabyMod-Version bleibt unberührt.
    // Item-IDs werden aufgelöst, sobald die Item-Namen für Fabric umgesetzt sind.
    this.lager = new LagerService(new LagerRepository(LOGGER, directory, null), name -> null);
    this.lager.load();
    ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
      this.saveConfig();
      this.lager.flush();
    });
    LOGGER.info("LagerMod geladen");
  }

  public LagerConfig config() {
    return this.config;
  }

  public LagerService lager() {
    return this.lager;
  }

  public void saveConfig() {
    try {
      ConfigStore.save(this.config, this.configFile);
    } catch (IOException exception) {
      LOGGER.warn("Einstellungen konnten nicht gespeichert werden", exception);
    }
  }
}
