package de.amando.lagermod.laby.client.gui.screen.widget;

import de.amando.lagermod.fabric.style.Style;
import de.amando.lagermod.fabric.style.StyleSheet;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.state.RoundedData;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.layout.ScrollWidget;
import java.util.ArrayList;
import java.util.List;

/** Ein Baustein eines Fensters. Größe, Farbe und Lage kommen aus {@code lager.lss}. */
public abstract class Widget {

  private final List<String> ids = new ArrayList<>();
  private final List<Widget> children = new ArrayList<>();
  private Widget parent;
  private Runnable pressable;
  private boolean dirty = true;
  private Style style;
  private Style hoverStyle;

  protected float x;
  protected float y;
  protected float width;
  protected float height;

  // ----- Aufbau -----

  public void addId(String id) {
    this.ids.add(id);
    this.markDirty();
  }

  public List<String> getIds() {
    return this.ids;
  }

  public boolean hasId(String id) {
    return this.ids.contains(id);
  }

  public Widget parent() {
    return this.parent;
  }

  public void addChild(Widget child) {
    child.parent = this;
    this.children.add(child);
    this.markDirty();
  }

  /** Einen Baustein in ein schon sichtbares Fenster einfügen. */
  public void addChildInitialized(Widget child) {
    this.addChild(child);
  }

  public void removeChild(Widget child) {
    this.children.remove(child);
    this.markDirty();
  }

  public List<Widget> getChildren() {
    return this.children;
  }

  public void setPressable(Runnable pressable) {
    this.pressable = pressable;
  }

  protected void markDirty() {
    Widget top = this;
    while (top.parent != null) {
      top = top.parent;
    }
    top.dirty = true;
  }

  /** @return true, wenn seit dem letzten Aufruf etwas geändert wurde */
  public boolean takeDirty() {
    boolean result = this.dirty;
    this.dirty = false;
    return result;
  }

  public String plainText() {
    return "";
  }

  // ----- Lage -----

  /** Aussehen, bevor {@code lager.lss} dazukommt. */
  public Style baseStyle() {
    return new Style();
  }

  protected Style style() {
    return this.style;
  }

  /** Legt Stil und Lage fest und ordnet danach den Inhalt an. */
  public void setBounds(float x, float y, float width, float height) {
    this.updateStyles();
    this.place(x, y, width, height);
  }

  private void updateStyles() {
    this.style = StyleSheet.get().resolve(this, false);
    this.hoverStyle = StyleSheet.get().resolve(this, true);
    for (Widget child : this.children) {
      child.updateStyles();
    }
  }

  public void place(float x, float y, float width, float height) {
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
    this.arrange(x + this.style.paddingLeft, y + this.style.paddingTop,
        Math.max(0.0F, width - this.style.paddingLeft - this.style.paddingRight),
        Math.max(0.0F, height - this.style.paddingTop - this.style.paddingBottom));
  }

  /** Legt den Baustein nach links/rechts/oben/unten aus dem Stil in diesen Bereich. */
  public void placeIn(float left, float top, float innerWidth, float innerHeight) {
    Style own = this.style;
    float ownWidth = this.widthIn(innerWidth);
    float ownHeight = this.heightIn(ownWidth, innerHeight);
    float newX = own.right != null ? left + innerWidth - own.right.of(innerWidth) - ownWidth
        : left + (own.left == null ? 0.0F : own.left.of(innerWidth))
            - (own.alignX == Style.Align.CENTER ? ownWidth / 2.0F : 0.0F);
    float newY = own.bottom != null ? top + innerHeight - own.bottom.of(innerHeight) - ownHeight
        : top + (own.top == null ? 0.0F : own.top.of(innerHeight))
            - (own.alignY == Style.Align.CENTER ? ownHeight / 2.0F : 0.0F);
    this.place(newX, newY, ownWidth, ownHeight);
  }

  public boolean fillsWidth() {
    return this.style.width.isPercent();
  }

  public float left() {
    return this.x;
  }

  public float right() {
    return this.x + this.width;
  }

  public float top() {
    return this.y;
  }

  public float bottom() {
    return this.y + this.height;
  }

  /** Ordnet den Inhalt in diesem Bereich an. */
  protected void arrange(float left, float top, float innerWidth, float innerHeight) {
  }

  /** Breite des Inhalts ohne Innenabstand. */
  protected abstract float contentWidth();

  /** Höhe des Inhalts ohne Innenabstand. */
  protected abstract float contentHeight(float innerWidth);

  public float widthIn(float available) {
    return this.style.width.isFixed() ? this.style.width.of(available)
        : Math.min(available, this.naturalWidth());
  }

  /** Breite, die der Baustein von sich aus braucht. */
  public float naturalWidth() {
    return this.style.width.isPixels() ? this.style.width.of(0.0F)
        : this.contentWidth() + this.style.paddingLeft + this.style.paddingRight;
  }

  public float heightIn(float ownWidth, float available) {
    return this.style.height.isFixed() ? this.style.height.of(available)
        : this.naturalHeight(ownWidth);
  }

  public float naturalHeight(float ownWidth) {
    return this.style.height.isPixels() ? this.style.height.of(0.0F)
        : this.contentHeight(Math.max(0.0F,
            ownWidth - this.style.paddingLeft - this.style.paddingRight))
            + this.style.paddingTop + this.style.paddingBottom;
  }

  protected boolean contains(float mouseX, float mouseY) {
    return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y
        && mouseY < this.y + this.height;
  }

  // ----- Zeichnen -----

  public final void render(ScreenCanvas canvas, MutableMouse mouse) {
    float mouseX = (float) mouse.getXDouble();
    float mouseY = (float) mouse.getYDouble();
    boolean hover = this.contains(mouseX, mouseY);
    Style current = hover ? this.hoverStyle : this.style;
    this.renderBackground(canvas, current, hover);
    this.renderContent(canvas, mouse, current);
  }

  protected void renderBackground(ScreenCanvas canvas, Style current, boolean hover) {
    if ((current.background >>> 24) != 0) {
      canvas.submitRelativeRoundedRect(this.x, this.y, this.width, this.height,
          current.background, new RoundedData(current.radius, 0.0F, 0));
    }
  }

  protected void renderContent(ScreenCanvas canvas, MutableMouse mouse, Style current) {
    for (Widget child : this.children) {
      child.render(canvas, mouse);
    }
  }

  // ----- Maus -----

  public boolean isPressable() {
    return this.pressable != null;
  }

  public void press() {
    if (this.pressable != null) {
      this.pressable.run();
    }
  }

  /** Der oberste anklickbare Baustein an dieser Stelle, oder null. */
  public Widget pressableAt(float mouseX, float mouseY) {
    for (int i = this.children.size() - 1; i >= 0; i--) {
      Widget hit = this.children.get(i).pressableAt(mouseX, mouseY);
      if (hit != null) {
        return hit;
      }
    }
    return this.isPressable() && this.contains(mouseX, mouseY) ? this : null;
  }

  /** Die innerste Liste an dieser Stelle, oder null. */
  public ScrollWidget scrollAt(float mouseX, float mouseY) {
    for (int i = this.children.size() - 1; i >= 0; i--) {
      ScrollWidget hit = this.children.get(i).scrollAt(mouseX, mouseY);
      if (hit != null) {
        return hit;
      }
    }
    return null;
  }
}
