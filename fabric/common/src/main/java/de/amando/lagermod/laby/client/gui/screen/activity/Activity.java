package de.amando.lagermod.laby.client.gui.screen.activity;

import de.amando.lagermod.fabric.ClickSound;
import de.amando.lagermod.version.Compat;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.LabyScreen;
import de.amando.lagermod.laby.client.gui.screen.Parent;
import de.amando.lagermod.laby.client.gui.screen.ScreenContext;
import de.amando.lagermod.laby.client.gui.screen.key.InputType;
import de.amando.lagermod.laby.client.gui.screen.key.Key;
import de.amando.lagermod.laby.client.gui.screen.key.MouseButton;
import de.amando.lagermod.laby.client.gui.screen.widget.Widget;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.DivWidget;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.input.TextFieldWidget;
import de.amando.lagermod.laby.client.gui.screen.widget.widgets.layout.ScrollWidget;
import net.minecraft.client.Minecraft;

/** Ein eigenes Fenster: baut seine Bausteine auf und gibt Maus und Tasten an sie weiter. */
public abstract class Activity implements LabyScreen {

  private DivWidget document = new DivWidget();
  private TextFieldWidget focused;
  private ScrollWidget draggedScroll;
  private float laidOutWidth;
  private float laidOutHeight;

  protected Activity() {
  }

  /** @param background ohne Wirkung: ein Fenster zeichnet seinen Hintergrund selbst */
  protected Activity(boolean background) {
  }

  public void initialize(Parent parent) {
  }

  /** Alles neu aufbauen. Die Liste bleibt an ihrer Stelle, solange derselbe Reiter offen ist. */
  public void reload() {
    String oldPage = pageOf(this.document);
    ScrollWidget oldScroll = lastScroll(this.document);
    this.document = new DivWidget();
    this.focused = null;
    this.draggedScroll = null;
    this.initialize(null);
    ScrollWidget newScroll = lastScroll(this.document);
    if (oldScroll != null && newScroll != null && oldPage.equals(pageOf(this.document))) {
      newScroll.setOffset(oldScroll.getOffset());
    }
  }

  private static String pageOf(Widget widget) {
    if (widget.hasId("lager-tab-active")) {
      return widget.plainText();
    }
    StringBuilder page = new StringBuilder();
    for (Widget child : widget.getChildren()) {
      page.append(pageOf(child));
    }
    return page.toString();
  }

  private static ScrollWidget lastScroll(Widget widget) {
    ScrollWidget found = widget instanceof ScrollWidget scroll ? scroll : null;
    for (Widget child : widget.getChildren()) {
      ScrollWidget inner = lastScroll(child);
      found = inner == null ? found : inner;
    }
    return found;
  }

  protected DivWidget document() {
    return this.document;
  }

  /** Alle Bausteine des Fensters. */
  public Widget root() {
    return this.document;
  }

  public void onOpenScreen() {
  }

  public void onCloseScreen() {
  }

  public boolean isPauseScreen() {
    return false;
  }

  protected void displayPreviousScreen() {
    Compat.setScreen(null);
  }

  public boolean isTyping() {
    return this.focused != null;
  }

  // ----- Zeichnen -----

  public void render(ScreenContext context) {
    this.layout();
    this.document.render(context.canvas(), context.mouse());
  }

  private void layout() {
    float width = Minecraft.getInstance().getWindow().getGuiScaledWidth();
    float height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
    if (this.document.takeDirty() || width != this.laidOutWidth
        || height != this.laidOutHeight) {
      this.laidOutWidth = width;
      this.laidOutHeight = height;
      this.document.setBounds(0.0F, 0.0F, width, height);
    }
  }

  // ----- Maus -----

  public boolean mouseClicked(MutableMouse mouse, MouseButton button) {
    if (!button.isLeft()) {
      return false;
    }
    this.layout();
    float x = (float) mouse.getXDouble();
    float y = (float) mouse.getYDouble();
    this.focus(null);
    ScrollWidget scroll = this.document.scrollAt(x, y);
    if (scroll != null && scroll.grabBar(x, y)) {
      this.draggedScroll = scroll;
      return true;
    }
    Widget hit = this.document.pressableAt(x, y);
    if (hit instanceof TextFieldWidget field) {
      this.focus(field);
      field.clickAt(x);
      return true;
    }
    if (hit != null) {
      ClickSound.play();
      hit.press();
      return true;
    }
    return false;
  }

  private void focus(TextFieldWidget field) {
    if (this.focused != null) {
      this.focused.setFocused(false);
    }
    this.focused = field;
    if (field != null) {
      field.setFocused(true);
    }
  }

  public boolean mouseReleased(MutableMouse mouse, MouseButton button) {
    this.draggedScroll = null;
    return false;
  }

  public boolean mouseDragged(MutableMouse mouse, MouseButton button, double deltaX,
      double deltaY) {
    if (this.draggedScroll != null) {
      this.draggedScroll.dragBar((float) mouse.getYDouble());
      return true;
    }
    return false;
  }

  public boolean mouseScrolled(MutableMouse mouse, double scrollDelta) {
    ScrollWidget scroll = this.document.scrollAt((float) mouse.getXDouble(),
        (float) mouse.getYDouble());
    if (scroll == null) {
      return false;
    }
    scroll.setOffset(scroll.getOffset() - (float) scrollDelta * 24.0F);
    return true;
  }

  // ----- Tasten -----

  public boolean keyPressed(Key key, InputType type) {
    return false;
  }

  public boolean keyReleased(Key key, InputType type) {
    return false;
  }

  public boolean charTyped(Key key, char character) {
    if (this.focused == null) {
      return false;
    }
    this.focused.insert(String.valueOf(character));
    return true;
  }

  /** Bearbeiten im Textfeld: Löschen, Pfeile, Kopieren, Einfügen. */
  public boolean editKey(int code, boolean control) {
    return this.focused != null && this.focused.key(code, control);
  }
}
