package de.amando.lagermod.laby.client.gui.screen.widget.widgets.layout.list;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;
import java.util.List;

/** Bausteine nebeneinander. */
public final class HorizontalListWidget extends Widget {

  public void addEntry(Widget child) {
    this.addChild(child);
  }

  private float spaces() {
    return Math.max(0, this.getChildren().size() - 1) * this.style().space;
  }

  @Override
  protected float contentWidth() {
    float width = this.spaces();
    for (Widget child : this.getChildren()) {
      width += child.naturalWidth();
    }
    return width;
  }

  @Override
  protected float contentHeight(float innerWidth) {
    float[] widths = this.widths(innerWidth);
    float height = 0.0F;
    for (int i = 0; i < widths.length; i++) {
      height = Math.max(height, this.getChildren().get(i).naturalHeight(widths[i]));
    }
    return height;
  }

  /** Gleich breit bei "fill"; sonst bekommt ein 100-%-Baustein den Rest der Zeile. */
  private float[] widths(float innerWidth) {
    List<Widget> children = this.getChildren();
    float[] widths = new float[children.size()];
    float rest = innerWidth - this.spaces();
    if (this.style().layout == Style.Layout.FILL) {
      java.util.Arrays.fill(widths, Math.max(0.0F, rest / Math.max(1, children.size())));
      return widths;
    }
    int filling = 0;
    for (int i = 0; i < widths.length; i++) {
      if (children.get(i).fillsWidth()) {
        filling++;
      } else {
        widths[i] = children.get(i).naturalWidth();
        rest -= widths[i];
      }
    }
    for (int i = 0; i < widths.length; i++) {
      if (children.get(i).fillsWidth()) {
        widths[i] = Math.max(0.0F, rest / filling);
      }
    }
    if (rest < 0.0F && this.style().layout == Style.Layout.SPREAD) {
      // Zu wenig Platz: der Text links wird gekürzt, die Knöpfe rechts bleiben ganz
      widths[0] = Math.max(0.0F, widths[0] + rest);
    }
    return widths;
  }

  @Override
  protected void arrange(float left, float top, float innerWidth, float innerHeight) {
    List<Widget> children = this.getChildren();
    float[] widths = this.widths(innerWidth);
    float gap = this.style().space;
    if (this.style().layout == Style.Layout.SPREAD && widths.length > 1) {
      float used = 0.0F;
      for (float width : widths) {
        used += width;
      }
      gap = Math.max(gap, (innerWidth - used) / (widths.length - 1));
    }
    float x = left;
    for (int i = 0; i < widths.length; i++) {
      Widget child = children.get(i);
      child.place(x, top, widths[i], child.heightIn(widths[i], innerHeight));
      x += widths[i] + gap;
    }
  }
}
