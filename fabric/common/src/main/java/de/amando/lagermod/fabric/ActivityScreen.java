package de.amando.lagermod.fabric;

import de.amando.lagermod.laby.Laby;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.ScreenContext;
import de.amando.lagermod.laby.client.gui.screen.activity.Activity;
import de.amando.lagermod.laby.client.gui.screen.key.InputType;
import de.amando.lagermod.laby.client.gui.screen.key.Key;
import de.amando.lagermod.laby.client.gui.screen.key.MouseButton;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.render.matrix.Stack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Minecraft-Fenster, das eine {@link Activity} zeigt. Zeichnen ist je Version verschieden. */
public abstract class ActivityScreen extends Screen {

  private final Activity activity;
  private boolean opened;
  private boolean drawFailed;

  protected ActivityScreen(Activity activity) {
    super(Component.translatable("lagermod.gui.title"));
    this.activity = activity;
  }

  public Activity activity() {
    return this.activity;
  }

  @Override
  protected void init() {
    super.init();
    this.activity.reload();
    if (!this.opened) {
      this.opened = true;
      this.activity.onOpenScreen();
    }
  }

  @Override
  public void removed() {
    super.removed();
    if (this.opened) {
      this.opened = false;
      this.activity.onCloseScreen();
    }
  }

  @Override
  public boolean isPauseScreen() {
    return this.activity.isPauseScreen();
  }

  protected void renderActivity(Draw draw, double mouseX, double mouseY) {
    try {
      this.activity.render(new ScreenContext(new ScreenCanvas(draw), new Stack(draw.pose()),
          new MutableMouse(mouseX, mouseY)));
    } catch (RuntimeException exception) {
      if (!this.drawFailed) {
        this.drawFailed = true;
        LagerRuntime.LOGGER.error("Fenster konnte nicht gezeichnet werden", exception);
      }
    }
  }

  // ----- Maus -----

  private static MutableMouse mouse(MouseButtonEvent event) {
    return new MutableMouse(event.x(), event.y());
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    return this.activity.mouseClicked(mouse(event), new MouseButton(event.button()));
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent event) {
    return this.activity.mouseReleased(mouse(event), new MouseButton(event.button()));
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
    return this.activity.mouseDragged(mouse(event), new MouseButton(event.button()), deltaX,
        deltaY);
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    return this.activity.mouseScrolled(new MutableMouse(mouseX, mouseY), scrollY);
  }

  // ----- Tasten -----

  @Override
  public boolean keyPressed(KeyEvent event) {
    if (this.activity.editKey(event.key(), event.hasControlDown())) {
      return true;
    }
    Key key = Key.of(event.key());
    if (this.activity.keyPressed(key, InputType.KEYBOARD)) {
      return true;
    }
    return !this.activity.isTyping() && Laby.references().hotkeyService().press(key);
  }

  @Override
  public boolean charTyped(CharacterEvent event) {
    boolean used = false;
    for (char character : event.codepointAsString().toCharArray()) {
      used |= this.activity.charTyped(Key.NONE, character);
    }
    return used;
  }
}
