package de.amando.lagermod.core.listener;

import de.amando.lagermod.core.LagerAddon;
import java.util.Locale;
import net.labymod.api.event.Priority;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.chat.ChatMessageSendEvent;

/**
 * Sicherheitsnetz für {@code /lager}: Falls der LabyMod-Befehl einmal nicht greift, wird die
 * Nachricht hier abgefangen, damit sie nie an den Server geht.
 */
public class LagerChatListener {

  private final LagerAddon addon;

  public LagerChatListener(LagerAddon addon) {
    this.addon = addon;
  }

  @Subscribe(Priority.FIRST)
  public void onChatSend(ChatMessageSendEvent event) {
    if (!this.addon.configuration().enabled().get()) {
      return;
    }

    String message = event.getMessage().trim().toLowerCase(Locale.ROOT);
    if (message.equals("/lager") || message.startsWith("/lager ")) {
      event.setCancelled(true);
      this.addon.openLagerScreen();
    }
  }
}
