package de.amando.lagermod.laby.client.gui.screen.widget.widgets.renderer;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.gui.icon.Icon;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;

/** Ein Bild, passend verkleinert und mittig. */
public final class IconWidget extends Widget {

  private final Icon icon;

  public IconWidget(Icon icon) {
    this.icon = icon;
  }

  /** Ohne Wirkung: Bilder bleiben geladen, bis die Datei sich ändert. */
  public void setCleanupOnDispose(boolean cleanup) {
  }

  @Override
  protected float contentWidth() {
    return this.icon.width();
  }

  @Override
  protected float contentHeight(float innerWidth) {
    return this.icon.height();
  }

  @Override
  protected void renderContent(ScreenCanvas canvas, MutableMouse mouse, Style current) {
    float scale = Math.min(this.width / this.icon.width(), this.height / this.icon.height());
    float shownWidth = this.icon.width() * scale;
    float shownHeight = this.icon.height() * scale;
    canvas.submitIcon(this.icon, this.x + (this.width - shownWidth) / 2.0F,
        this.y + (this.height - shownHeight) / 2.0F, shownWidth, shownHeight, false, 0xFFFFFFFF);
  }
}
