package de.amando.lagermod.laby.event.client.gui.screen;

import de.amando.lagermod.laby.client.gui.screen.ScreenInstance;

/** Ein Fenster wurde geöffnet, oder null: geschlossen. */
public record ScreenDisplayEvent(ScreenInstance getScreen) {
}
