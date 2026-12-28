package de.amando.lagermod.startbild;

import de.amando.lagermod.fabric.ConfigStore;
import de.amando.lagermod.laby.configuration.loader.property.ConfigProperty;
import java.io.IOException;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Der Schalter für das eigene Ladebild. Er hat eine eigene Datei, weil Minecraft das Ladebild schon
 * braucht, bevor die übrigen Einstellungen gelesen sind.
 */
public final class StartbildSetting {

  private static final Logger LOGGER = LoggerFactory.getLogger("LagerMod");
  private static final Path FILE = Path.of("config", "lagermod", "startbild.json");
  private static final StartbildSetting INSTANCE = load();

  private final ConfigProperty<Boolean> enabled = new ConfigProperty<>(false);

  private StartbildSetting() {
  }

  private static StartbildSetting load() {
    StartbildSetting setting = new StartbildSetting();
    try {
      ConfigStore.load(setting, FILE);
    } catch (IOException | RuntimeException exception) {
      LOGGER.warn("Could not read {}", FILE, exception);
    }
    return setting;
  }

  public static boolean enabled() {
    return INSTANCE.enabled.get();
  }

  public static void setEnabled(boolean enabled) {
    INSTANCE.enabled.set(enabled);
    try {
      ConfigStore.save(INSTANCE, FILE);
    } catch (IOException exception) {
      LOGGER.warn("Could not save {}", FILE, exception);
    }
  }
}
