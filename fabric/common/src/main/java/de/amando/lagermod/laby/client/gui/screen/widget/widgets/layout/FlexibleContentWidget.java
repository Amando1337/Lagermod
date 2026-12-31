package de.amando.lagermod.laby.client.gui.screen.widget.widgets.layout;

import de.amando.lagermod.laby.client.gui.screen.widget.Widget;

/** Bausteine untereinander, einer davon füllt den Rest. */
public final class FlexibleContentWidget extends VerticalLayout {

  /** Richtung; LagerMod benutzt nur untereinander. */
  public enum FlexibleContentOrientation {
    VERTICAL
  }

  /** Nimmt die Richtung entgegen. */
  public interface Orientation {
    void set(FlexibleContentOrientation orientation);
  }

  public Orientation orientation() {
    return orientation -> { };
  }

  public void addContent(Widget child) {
    this.addChild(child);
  }

  public void addFlexibleContent(Widget child) {
    this.addFlexible(child);
  }
}
