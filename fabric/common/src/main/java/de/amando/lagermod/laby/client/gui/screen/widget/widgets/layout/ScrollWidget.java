package de.amando.lagermod.laby.client.gui.screen.widget.widgets.layout;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.ClipShape;
import de.amando.lagermod.laby.client.gui.screen.state.RoundedData;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;

/** Bereich mit einer langen Liste zum Scrollen. */
public final class ScrollWidget extends Widget {

  private static final float BAR_WIDTH = 3.0F;
  private static final RoundedData BAR = new RoundedData(1.5F, 0.0F, 0);

  private final Widget content;
  private float offset;
  private float fullHeight;
  private float grab;

  public ScrollWidget(Widget content) {
    this.content = content;
    this.addChild(content);
  }

  public float getOffset() {
    return this.offset;
  }

  public void setOffset(float offset) {
    this.offset = offset;
    this.markDirty();
  }

  private float visibleHeight() {
    return this.height - this.style().paddingTop - this.style().paddingBottom;
  }

  private float maxOffset() {
    return Math.max(0.0F, this.fullHeight - this.visibleHeight());
  }

  @Override
  protected float contentWidth() {
    return this.content.naturalWidth();
  }

  @Override
  protected float contentHeight(float innerWidth) {
    return this.content.naturalHeight(innerWidth);
  }

  @Override
  protected void arrange(float left, float top, float innerWidth, float innerHeight) {
    float listWidth = innerWidth;
    this.fullHeight = this.content.naturalHeight(listWidth);
    if (this.fullHeight > innerHeight + 0.5F) {
      // Platz für den Balken rechts
      listWidth = Math.max(0.0F, innerWidth - BAR_WIDTH - 2.0F);
      this.fullHeight = this.content.naturalHeight(listWidth);
    }
    this.offset = Math.max(0.0F, Math.min(this.maxOffset(), this.offset));
    this.content.place(left, top - this.offset, listWidth, this.fullHeight);
  }

  private float barX() {
    return this.x + this.width - this.style().paddingRight - BAR_WIDTH;
  }

  private float barHeight() {
    float visible = this.visibleHeight();
    return Math.min(visible, Math.max(14.0F, visible * visible / this.fullHeight));
  }

  private float barY() {
    return this.y + this.style().paddingTop
        + (this.visibleHeight() - this.barHeight()) * this.offset / this.maxOffset();
  }

  public boolean grabBar(float mouseX, float mouseY) {
    if (this.maxOffset() <= 0.0F || mouseX < this.barX() - 1.0F) {
      return false;
    }
    float bar = this.barY();
    this.grab = mouseY >= bar && mouseY < bar + this.barHeight() ? mouseY - bar
        : this.barHeight() / 2.0F;
    this.dragBar(mouseY);
    return true;
  }

  public void dragBar(float mouseY) {
    float way = this.visibleHeight() - this.barHeight();
    if (way > 0.0F) {
      this.setOffset((mouseY - this.grab - this.y - this.style().paddingTop) / way
          * this.maxOffset());
    }
  }

  @Override
  protected void renderContent(ScreenCanvas canvas, MutableMouse mouse, Style current) {
    float top = this.y + current.paddingTop;
    float bottom = this.y + this.height - current.paddingBottom;
    if (bottom <= top) {
      return;
    }
    MutableMouse inside = this.contains((float) mouse.getXDouble(), (float) mouse.getYDouble())
        ? mouse : new MutableMouse(-1.0, -1.0);
    canvas.pushClipShape(ClipShape.rect(this.x, top, this.width, bottom - top));
    for (Widget entry : this.content.getChildren()) {
      // Nur zeichnen, was zu sehen ist
      if (entry.bottom() > top && entry.top() < bottom) {
        entry.render(canvas, inside);
      }
    }
    canvas.popClipShape();
    if (this.maxOffset() > 0.0F) {
      canvas.submitRelativeRoundedRect(this.barX(), top, BAR_WIDTH, bottom - top, 0x40FFFFFF,
          BAR);
      canvas.submitRelativeRoundedRect(this.barX(), this.barY(), BAR_WIDTH, this.barHeight(),
          0xFFA855F7, BAR);
    }
  }

  @Override
  public Widget pressableAt(float mouseX, float mouseY) {
    return this.contains(mouseX, mouseY) ? super.pressableAt(mouseX, mouseY) : null;
  }

  @Override
  public ScrollWidget scrollAt(float mouseX, float mouseY) {
    return this.contains(mouseX, mouseY) ? this : null;
  }
}
