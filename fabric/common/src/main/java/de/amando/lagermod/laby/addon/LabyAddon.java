package de.amando.lagermod.laby.addon;

import de.amando.lagermod.fabric.ConfigStore;
import de.amando.lagermod.laby.Laby;
import de.amando.lagermod.laby.api.LabyAPI;
import de.amando.lagermod.laby.client.chat.command.Command;
import de.amando.lagermod.laby.configuration.exception.ConfigurationSaveException;
import de.amando.lagermod.laby.event.EventBus;
import de.amando.lagermod.laby.models.addon.info.InstalledAddonInfo;
import de.amando.lagermod.laby.util.logging.Logging;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.LoggerFactory;

/** Basis des Addons: Einstellungen, Ereignisse und Befehle. */
public abstract class LabyAddon<T extends AddonConfig> {

  private final Logging logger = new Logging(LoggerFactory.getLogger("LagerMod"));
  private final List<Command> commands = new ArrayList<>();
  private Path configFile;
  private T configuration;

  protected abstract void enable();

  protected abstract Class<T> configurationClass();

  /** Liest die Einstellungen und startet das Addon. */
  public final void start(Path configFile) {
    this.configFile = configFile;
    try {
      this.configuration = this.configurationClass().getDeclaredConstructor().newInstance();
    } catch (ReflectiveOperationException exception) {
      throw new IllegalStateException(exception);
    }
    try {
      ConfigStore.load(this.configuration, configFile);
    } catch (IOException | RuntimeException exception) {
      this.logger.warn("Einstellungen konnten nicht gelesen werden, Standardwerte gelten",
          exception);
    }
    this.enable();
  }

  public T configuration() {
    return this.configuration;
  }

  public Logging logger() {
    return this.logger;
  }

  public InstalledAddonInfo addonInfo() {
    return new InstalledAddonInfo();
  }

  public LabyAPI labyAPI() {
    return Laby.labyAPI();
  }

  public void saveConfiguration() {
    try {
      ConfigStore.save(this.configuration, this.configFile);
    } catch (IOException exception) {
      throw new ConfigurationSaveException(exception);
    }
  }

  /** Fabric hat keine eigene Einstellungsliste: alles steht im HUD-Editor. */
  protected void registerSettingCategory() {
  }

  protected void registerCommand(Command command) {
    this.commands.add(command);
  }

  public List<Command> commands() {
    return this.commands;
  }

  protected void registerListener(Object listener) {
    EventBus.register(listener);
  }
}
