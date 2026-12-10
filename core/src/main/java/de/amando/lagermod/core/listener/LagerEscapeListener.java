package de.amando.lagermod.core.listener;

import de.amando.lagermod.core.LagerAddon;

import net.labymod.api.client.gui.screen.key.Key;
import net.labymod.api.event.Priority;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.input.KeyEvent;

/**
 * Verhindert, dass Escape nach dem Schließen des Lager-UIs das Minecraft-Pausenmenü öffnet.
 */
public class LagerEscapeListener {

  private final LagerAddon addon;

  public LagerEscapeListener(LagerAddon addon) {
    this.addon = addon;
  }

  @Subscribe(Priority.FIRST)
  public void onKey(KeyEvent event) {
    if (event.key() != Key.ESCAPE) {
      return;
    }
    if (this.addon.shouldSuppressEscape()) {
      event.setCancelled(true);
    }
  }
}
