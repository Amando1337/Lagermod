package de.amando.lagermod.fabric;

import java.util.ArrayDeque;
import java.util.Queue;

/** Aufgaben, die im nächsten Tick auf dem Spiel-Thread laufen. */
public final class Tasks {

  private static final Queue<Runnable> QUEUE = new ArrayDeque<>();

  private Tasks() {
  }

  public static void nextTick(Runnable task) {
    synchronized (QUEUE) {
      QUEUE.add(task);
    }
  }

  static void run() {
    int count;
    synchronized (QUEUE) {
      count = QUEUE.size();
    }
    for (int i = 0; i < count; i++) {
      Runnable task;
      synchronized (QUEUE) {
        task = QUEUE.remove();
      }
      try {
        task.run();
      } catch (RuntimeException exception) {
        LagerRuntime.LOGGER.error("Aufgabe fehlgeschlagen", exception);
      }
    }
  }
}
