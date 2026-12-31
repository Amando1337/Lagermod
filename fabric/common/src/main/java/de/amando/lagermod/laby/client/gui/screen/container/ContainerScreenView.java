package de.amando.lagermod.laby.client.gui.screen.container;

import de.amando.lagermod.mixin.ContainerScreenAccessor;
import de.amando.lagermod.laby.client.gui.screen.ScreenInstance;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

/** Ein offenes Kisten-Fenster, nur lesen. */
public final class ContainerScreenView {

  private final AbstractContainerScreen<?> screen;

  private ContainerScreenView(AbstractContainerScreen<?> screen) {
    this.screen = screen;
  }

  /** null, wenn es kein Fenster mit Plätzen ist. */
  public static ContainerScreenView of(ScreenInstance instance) {
    return instance.screen() instanceof AbstractContainerScreen<?> screen
        ? new ContainerScreenView(screen) : null;
  }

  private List<Slot> slots() {
    return this.screen.getMenu().slots;
  }

  public int slotCount() {
    return this.slots().size();
  }

  public ContainerSlotView slot(int index) {
    return index < 0 || index >= this.slotCount() ? null
        : new ContainerSlotView(this.slots().get(index));
  }

  public float left() {
    return ((ContainerScreenAccessor) this.screen).lagermod$leftPos();
  }

  public float top() {
    return ((ContainerScreenAccessor) this.screen).lagermod$topPos();
  }

  public float width() {
    return ((ContainerScreenAccessor) this.screen).lagermod$imageWidth();
  }
}
