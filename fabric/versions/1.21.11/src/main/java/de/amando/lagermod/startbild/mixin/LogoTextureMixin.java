package de.amando.lagermod.startbild.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import de.amando.lagermod.core.startbild.Startbild;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lädt unser Logo statt des Logos von Mojang, wenn das eigene Ladebild an ist. */
@Mixin(targets = "net.minecraft.client.gui.screens.LoadingOverlay$LogoTexture")
abstract class LogoTextureMixin {

  @Inject(method = "loadContents", at = @At("HEAD"), cancellable = true)
  private void lagermod$logo(ResourceManager resources,
      CallbackInfoReturnable<TextureContents> info) throws IOException {
    if (Startbild.refresh()) {
      try (InputStream logo = Startbild.openLogo()) {
        info.setReturnValue(new TextureContents(NativeImage.read(logo),
            new TextureMetadataSection(true, true, MipmapStrategy.MEAN, 0.0F)));
      }
    }
  }
}
