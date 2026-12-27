package de.amando.lagermod.laby.event.client.render;

import de.amando.lagermod.laby.client.gui.screen.ScreenContext;
import de.amando.lagermod.laby.event.Phase;

/** Ein Fenster wurde gezeichnet. */
public record ScreenRenderEvent(Phase phase, ScreenContext screenContext) {
}
