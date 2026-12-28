package de.amando.lagermod.v26_1_1.mixins;

import de.amando.lagermod.core.startbild.Startbild;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.VanillaTextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lädt unser Logo statt des Logos von Mojang, wenn das eigene Ladebild an ist. */
@Mixin(VanillaTextureProvider2d.class)
public abstract class LogoTextureMixin {

  @Inject(method = "prepareState(Lnet/minecraft/server/packs/resources/ResourceManager;"
      + "Lnet/minecraft/resources/Identifier;)"
      + "Lnet/minecraft/client/renderer/texture/TextureContents;",
      at = @At("HEAD"), cancellable = true, require = 0)
  private void lagermod$logo(ResourceManager resources, Identifier id,
      CallbackInfoReturnable<TextureContents> info) throws IOException {
    if (id.equals(LoadingOverlay.MOJANG_STUDIOS_LOGO_LOCATION) && Startbild.refresh()) {
      info.setReturnValue(new TextureContents(readLogo(),
          new TextureMetadataSection(true, true, MipmapStrategy.MEAN, 0.0F)));
    }
  }

  private static NativeImage readLogo() throws IOException {
    try (java.io.InputStream in = Startbild.openLogo()) {
      return NativeImage.read(in);
    }
  }
}
