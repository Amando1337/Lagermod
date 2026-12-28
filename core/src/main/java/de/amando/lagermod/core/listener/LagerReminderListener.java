package de.amando.lagermod.core.listener;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.StorageChest;
import java.util.List;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextColor;
import net.labymod.api.event.Phase;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.lifecycle.GameTickEvent;
import net.labymod.api.event.client.world.WorldEnterEvent;

/**
 * Erinnert einmal pro Spielstart im Chat an Kisten, die lange nicht gescannt wurden.
 * Die Nachricht sieht nur der Spieler selbst.
 */
public class LagerReminderListener {

  private static final TextColor ACCENT = TextColor.color(0xA855F7);
  private static final TextColor WARN = TextColor.color(0xEAB308);
  private static final int DELAY_TICKS = 20 * 8;

  private final LagerAddon addon;
  private boolean shown;
  private int countdown = -1;

  public LagerReminderListener(LagerAddon addon) {
    this.addon = addon;
  }

  @Subscribe
  public void onWorldEnter(WorldEnterEvent event) {
    if (!this.shown) {
      this.countdown = DELAY_TICKS;
    }
  }

  @Subscribe
  public void onTick(GameTickEvent event) {
    if (event.phase() != Phase.POST || this.countdown < 0 || --this.countdown > 0) {
      return;
    }
    this.countdown = -1;
    if (this.shown || !this.addon.configuration().enabled().get()
        || !this.addon.configuration().staleReminder().get() || this.addon.lager() == null
        || !this.addon.labyAPI().minecraft().isIngame()) {
      return;
    }
    this.shown = true;
    int days = Math.max(1, this.addon.configuration().staleDays().get());
    List<StorageChest> stale = this.addon.lager().staleChests(days);
    if (stale.isEmpty()) {
      return;
    }
    this.addon.labyAPI().minecraft().chatExecutor().displayClientMessage(
        Component.text("[Lager] ", ACCENT).append((stale.size() == 1
            ? Component.translatable("lagermod.stale.one", Component.text(days))
            : Component.translatable("lagermod.stale.many", Component.text(stale.size()),
                Component.text(days))).color(WARN)));
  }
}
