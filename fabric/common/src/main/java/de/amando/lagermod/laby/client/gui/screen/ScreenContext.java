package de.amando.lagermod.laby.client.gui.screen;

import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.render.matrix.Stack;

/** Alles, was man beim Zeichnen braucht. */
public record ScreenContext(ScreenCanvas canvas, Stack stack, MutableMouse mouse) {
}
