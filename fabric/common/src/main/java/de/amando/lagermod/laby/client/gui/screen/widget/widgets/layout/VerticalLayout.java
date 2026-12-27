package de.amando.lagermod.laby.client.gui.screen.widget.widgets.layout;

import de.amando.lagermod.laby.client.gui.screen.widget.Widget;
import java.util.HashSet;
import java.util.Set;

/** Bausteine untereinander. Biegsame Bausteine teilen sich die übrige Höhe. */
public abstract class VerticalLayout extends Widget {

  private final Set<Widget> flexible = new HashSet<>();

  protected void addFlexible(Widget child) {
    this.flexible.add(child);
    this.addChild(child);
  }

  private float spaces() {
    return Math.max(0, this.getChildren().size() - 1) * this.style().space;
  }

  @Override
  protected float contentWidth() {
    float width = 0.0F;
    for (Widget child : this.getChildren()) {
      width = Math.max(width, child.naturalWidth());
    }
    return width;
  }

  @Override
  protected float contentHeight(float innerWidth) {
    float height = this.spaces();
    for (Widget child : this.getChildren()) {
      height += child.naturalHeight(child.widthIn(innerWidth));
    }
    return height;
  }

  @Override
  protected void arrange(float left, float top, float innerWidth, float innerHeight) {
    float rest = innerHeight - this.spaces();
    for (Widget child : this.getChildren()) {
      if (!this.flexible.contains(child)) {
        rest -= child.heightIn(child.widthIn(innerWidth), innerHeight);
      }
    }
    float y = top;
    for (Widget child : this.getChildren()) {
      float width = child.widthIn(innerWidth);
      float height = this.flexible.contains(child)
          ? Math.max(0.0F, rest / this.flexible.size())
          : child.heightIn(width, innerHeight);
      child.place(left, y, width, height);
      y += height + this.style().space;
    }
  }
}
