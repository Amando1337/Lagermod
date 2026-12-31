package de.amando.lagermod.laby.client.gui.screen.widget.widgets;

import de.amando.lagermod.laby.client.gui.screen.widget.Widget;

/** Kasten, in dem jeder Baustein seine eigene Stelle hat (links, rechts, oben, unten). */
public class DivWidget extends Widget {

  private static final float TEXT_GAP = 4.0F;

  @Override
  protected float contentWidth() {
    return 0.0F;
  }

  @Override
  protected float contentHeight(float innerWidth) {
    return 0.0F;
  }

  @Override
  protected void arrange(float left, float top, float innerWidth, float innerHeight) {
    for (Widget child : this.getChildren()) {
      child.placeIn(left, top, innerWidth, innerHeight);
    }
    // Lange Texte links enden vor dem, was rechts steht
    for (Widget child : this.getChildren()) {
      if (child instanceof ComponentWidget text && !text.isRightAligned()) {
        float limit = left + innerWidth;
        for (Widget other : this.getChildren()) {
          if (other != child && other.left() > child.left() && other.top() < child.bottom()
              && other.bottom() > child.top()) {
            limit = Math.min(limit, other.left() - TEXT_GAP);
          }
        }
        text.limitRight(limit);
      }
    }
  }
}
