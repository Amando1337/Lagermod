package de.amando.lagermod.core.command;

import de.amando.lagermod.core.LagerAddon;
import net.labymod.api.client.chat.command.Command;

/**
 * {@code /lager} öffnet das Lagerfenster. Läuft nur lokal, nichts geht an den Server.
 */
public class LagerCommand extends Command {

  private final LagerAddon addon;

  public LagerCommand(LagerAddon addon) {
    super("lager");
    this.addon = addon;
  }

  @Override
  public boolean execute(String prefix, String[] arguments) {
    this.addon.openLagerScreen();
    return true;
  }
}
