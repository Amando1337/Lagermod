package de.amando.lagermod.laby.client.chat.command;

/** Ein Befehl, der nur auf dem eigenen PC läuft. */
public abstract class Command {

  private final String name;

  protected Command(String name) {
    this.name = name;
  }

  public String name() {
    return this.name;
  }

  public abstract boolean execute(String prefix, String[] arguments);
}
