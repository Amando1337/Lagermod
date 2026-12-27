package de.amando.lagermod.laby.event.client.render.overlay;

import de.amando.lagermod.laby.client.gui.screen.ScreenContext;
import de.amando.lagermod.laby.event.Phase;

/** Das HUD wird gezeichnet. */
public record IngameOverlayRenderEvent(Phase phase, ScreenContext context, boolean isGuiHidden) {
}
