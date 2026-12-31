package de.amando.lagermod.version;

import de.amando.lagermod.fabric.ActivityScreen;
import de.amando.lagermod.laby.client.gui.screen.activity.Activity;
import net.minecraft.client.gui.GuiGraphics;

final class VersionActivityScreen extends ActivityScreen {

  VersionActivityScreen(Activity activity) {
    super(activity);
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    this.renderActivity(new GraphicsDraw(graphics), mouseX, mouseY);
  }

  @Override
  public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    // Das Fenster zeichnet seinen Hintergrund selbst
  }
}
