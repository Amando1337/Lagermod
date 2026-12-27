package de.amando.lagermod.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lage des Kisten-Fensters, für die Leiste "Ins Lager übernehmen". Nur lesen. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {

  @Accessor("leftPos")
  int lagermod$leftPos();

  @Accessor("topPos")
  int lagermod$topPos();

  @Accessor("imageWidth")
  int lagermod$imageWidth();
}
