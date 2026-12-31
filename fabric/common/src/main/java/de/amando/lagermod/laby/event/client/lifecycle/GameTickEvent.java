package de.amando.lagermod.laby.event.client.lifecycle;

import de.amando.lagermod.laby.event.Phase;

/** Ein Spiel-Tick (20 pro Sekunde). */
public record GameTickEvent(Phase phase) {
}
