package de.amando.lagermod.core.startbild;

import net.labymod.api.client.component.Component;
import net.labymod.api.client.gfx.pipeline.renderer.text.TextRenderingOptions;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.resources.ResourceLocation;

/** Kleines Bild unter dem Schalter im HUD-Editor: zeigt, was beim Laden zu sehen ist. */
public final class StartbildPreview {

  private static final float IMAGE_WIDTH = 160.0F;
  private static final float IMAGE_HEIGHT = 90.0F;
  private static final float GAP = 3.0F;
  /** Höhe der Zeile im Editor. */
  public static final float HEIGHT = IMAGE_HEIGHT + 2.0F + GAP * 2.0F;

  private static final int BORDER_ON = 0xFF39FF14;
  private static final int BORDER_OFF = 0xFF434048;
  private static final int BACKGROUND_OFF = 0xFF26222F;
  private static final int TEXT_OFF = 0xFF8F8B9C;

  public static final Icon IMAGE = Icon.texture(
      ResourceLocation.create("kistenlagermod", "startbild/vorschau.png"));

  private StartbildPreview() {
  }

  public static void render(ScreenCanvas canvas, float x, float y, float width) {
    boolean on = StartbildSetting.enabled();
    float left = Math.round(x + (width - IMAGE_WIDTH) / 2.0F);
    float top = Math.round(y + GAP + 1.0F);
    if (on) {
      canvas.submitIcon(IMAGE, left, top, IMAGE_WIDTH, IMAGE_HEIGHT, false, 0xFFFFFFFF);
    } else {
      canvas.submitRelativeRect(left, top, IMAGE_WIDTH, IMAGE_HEIGHT, BACKGROUND_OFF);
      centered(canvas, "lagermod.editor.startbildOff1", left, top + IMAGE_HEIGHT / 2.0F - 10.0F);
      centered(canvas, "lagermod.editor.startbildOff2", left, top + IMAGE_HEIGHT / 2.0F + 2.0F);
    }
    int border = on ? BORDER_ON : BORDER_OFF;
    canvas.submitRelativeOutlineRect(left - 1.0F, top - 1.0F, IMAGE_WIDTH + 2.0F,
        IMAGE_HEIGHT + 2.0F, 1.0F, border, border);
  }

  private static void centered(ScreenCanvas canvas, String key, float left, float y) {
    Component text = Component.translatable(key);
    canvas.submitComponent(text, left + (IMAGE_WIDTH - canvas.getTextWidth(text)) / 2.0F, y,
        TEXT_OFF, TextRenderingOptions.SHADOW);
  }
}
