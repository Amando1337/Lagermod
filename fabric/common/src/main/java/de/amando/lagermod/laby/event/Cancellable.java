package de.amando.lagermod.laby.event;

/** Ein Ereignis, das man abbrechen kann. */
public abstract class Cancellable {

  private boolean cancelled;

  public boolean isCancelled() {
    return this.cancelled;
  }

  public void setCancelled(boolean cancelled) {
    this.cancelled = cancelled;
  }
}
