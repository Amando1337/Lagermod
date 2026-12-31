package de.amando.lagermod.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Das normale Klick-Geräusch von Knöpfen. */
public final class ClickSound {

  private ClickSound() {
  }

  public static void play() {
    Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(
        Identifier.withDefaultNamespace("ui.button.click"), SoundSource.MASTER, 0.25F, 1.0F,
        RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D,
        true));
  }
}
