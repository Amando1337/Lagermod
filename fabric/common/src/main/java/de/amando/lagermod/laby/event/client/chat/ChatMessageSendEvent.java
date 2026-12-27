package de.amando.lagermod.laby.event.client.chat;

import de.amando.lagermod.laby.event.Cancellable;

/** Der Spieler schickt eine Nachricht ab. */
public final class ChatMessageSendEvent extends Cancellable {

  private final String message;

  public ChatMessageSendEvent(String message) {
    this.message = message;
  }

  public String getMessage() {
    return this.message;
  }
}
