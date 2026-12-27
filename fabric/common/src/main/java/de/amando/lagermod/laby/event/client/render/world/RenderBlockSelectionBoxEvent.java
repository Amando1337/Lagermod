package de.amando.lagermod.laby.event.client.render.world;

import de.amando.lagermod.laby.util.Color;

/** Der Rahmen um den angeschauten Block. */
public final class RenderBlockSelectionBoxEvent {

  private final int x;
  private final int y;
  private final int z;
  private Color lineColor;
  private Color overlayColor;

  public RenderBlockSelectionBoxEvent(int x, int y, int z) {
    this.x = x;
    this.y = y;
    this.z = z;
  }

  public int getX() {
    return this.x;
  }

  public int getY() {
    return this.y;
  }

  public int getZ() {
    return this.z;
  }

  public Color getLineColor() {
    return this.lineColor;
  }

  public void setLineColor(Color color) {
    this.lineColor = color;
  }

  public Color getOverlayColor() {
    return this.overlayColor;
  }

  public void setOverlayColor(Color color) {
    this.overlayColor = color;
  }
}
