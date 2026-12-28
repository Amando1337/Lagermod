package de.amando.lagermod.v26_1_1.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.amando.lagermod.core.startbild.Startbild;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Schwarzer Hintergrund, größeres Logo und grüner Balken, wenn das eigene Ladebild an ist. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {

  @Shadow
  private float currentProgress;

  @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
      target = "Ljava/util/function/IntSupplier;getAsInt()I"), require = 0)
  private int lagermod$background(int original) {
    return Startbild.active() ? Startbild.BACKGROUND : original;
  }

  @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "CONSTANT",
      args = "doubleValue=0.25"), require = 0)
  private double lagermod$logoHeight(double original) {
    return Startbild.active() ? Startbild.LOGO_HEIGHT : original;
  }

  @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "CONSTANT",
      args = "doubleValue=0.75"), require = 0)
  private double lagermod$logoMaxWidth(double original) {
    return Startbild.active() ? Startbild.LOGO_MAX_WIDTH : original;
  }

  @Inject(method = "extractProgressBar", at = @At("HEAD"), cancellable = true, require = 0)
  private void lagermod$bar(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2,
      float opacity, CallbackInfo info) {
    if (!Startbild.active()) {
      return;
    }
    Startbild.drawBar(graphics::fill, graphics.guiWidth(), y1, y2, this.currentProgress, opacity);
    info.cancel();
  }
}
