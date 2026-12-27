package de.amando.lagermod.version;

import de.amando.lagermod.fabric.ActivityScreen;
import de.amando.lagermod.laby.client.gui.screen.activity.Activity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class VersionActivityScreen extends ActivityScreen {

  VersionActivityScreen(Activity activity) {
    super(activity);
  }

  @Override
  public void added() {
    super.added();
    // Ab 26.4 meldet das Betriebssystem getippte Buchstaben nur, wenn man sie anfordert
    Minecraft.getInstance().onTextInputFocusChange(this, true);
  }

  @Override
  public void removed() {
    Minecraft.getInstance().onTextInputFocusChange(this, false);
    super.removed();
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor graphics) {
    this.renderActivity(new GraphicsDraw(graphics), graphics.mouseX(), graphics.mouseY());
  }

  @Override
  public void extractBackground(GuiGraphicsExtractor graphics) {
    // Das Fenster zeichnet seinen Hintergrund selbst
  }
}
