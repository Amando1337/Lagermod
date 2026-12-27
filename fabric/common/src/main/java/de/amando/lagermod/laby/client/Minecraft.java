package de.amando.lagermod.laby.client;

import de.amando.lagermod.fabric.Tasks;
import de.amando.lagermod.laby.client.chat.ActionBar;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.entity.player.ClientPlayer;
import de.amando.lagermod.laby.client.gui.window.Window;
import de.amando.lagermod.laby.client.scoreboard.Scoreboard;
import de.amando.lagermod.laby.client.world.ClientWorld;
import de.amando.lagermod.laby.client.world.phys.hit.HitResult;
import net.minecraft.client.player.LocalPlayer;

/** Zugriff auf das laufende Spiel. */
public final class Minecraft {

  private final Window window = new Window();
  private final ChatExecutor chat = new ChatExecutor();

  private static net.minecraft.client.Minecraft game() {
    return net.minecraft.client.Minecraft.getInstance();
  }

  public Window minecraftWindow() {
    return this.window;
  }

  public ChatExecutor chatExecutor() {
    return this.chat;
  }

  public boolean isIngame() {
    return game().level != null && game().player != null;
  }

  public ClientPlayer getClientPlayer() {
    LocalPlayer player = game().player;
    return player == null ? null : new ClientPlayer(player);
  }

  public ClientWorld clientWorld() {
    return game().level == null ? null : new ClientWorld(game().level);
  }

  public Scoreboard getScoreboard() {
    return game().level == null ? null : new Scoreboard(game().level.getScoreboard());
  }

  public HitResult getHitResult() {
    return HitResult.of(game().hitResult);
  }

  public Options options() {
    return () -> game().options.fov().get();
  }

  /** Läuft im nächsten Tick. So schließt z. B. der Chat nicht das gerade geöffnete Fenster. */
  public void executeOnRenderThread(Runnable task) {
    Tasks.nextTick(task);
  }

  public void executeNextTick(Runnable task) {
    Tasks.nextTick(task);
  }

  public void setClipboard(String text) {
    game().keyboardHandler.setClipboard(text);
  }

  public String getClipboard() {
    return game().keyboardHandler.getClipboard();
  }

  /** Einstellungen des Spiels. */
  public interface Options {
    double getFov();
  }

  /** Nachrichten, die nur der Spieler selbst sieht. */
  public static final class ChatExecutor {

    public void displayClientMessage(Component message) {
      de.amando.lagermod.version.Compat.chatMessage(message.toMinecraft());
    }

    public ActionBar displayActionBarContinuous(Component message) {
      return new ActionBar(message);
    }
  }
}
