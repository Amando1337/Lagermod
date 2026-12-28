package de.amando.lagermod.version;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import de.amando.lagermod.fabric.Draw;
import de.amando.lagermod.laby.client.gui.screen.activity.Activity;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** Alles, was in jeder Minecraft-Version anders heißt: hier für 1.21.11. */
public final class Compat {

  private Compat() {
  }

  /** Zeichnet das HUD. */
  public interface HudRenderer {
    void render(Draw draw, float partialTick);
  }

  /** Zeichnet über einem Fenster. */
  public interface ScreenRenderer {
    void render(Draw draw, double mouseX, double mouseY);
  }

  private static Minecraft minecraft() {
    return Minecraft.getInstance();
  }

  // ----- Fenster und Texte -----

  public static Screen currentScreen() {
    return minecraft().screen;
  }

  public static void setScreen(Screen screen) {
    minecraft().setScreen(screen);
  }

  public static Screen activityScreen(Activity activity) {
    return new VersionActivityScreen(activity);
  }

  public static void setOverlayMessage(Component message) {
    minecraft().gui.setOverlayMessage(message, false);
  }

  /** Nur im eigenen Chat, nichts geht an den Server. */
  public static void chatMessage(Component message) {
    minecraft().gui.getChat().addMessage(message);
  }

  public static void afterRender(Screen screen, ScreenRenderer renderer) {
    ScreenEvents.afterRender(screen).register((current, graphics, mouseX, mouseY, tickDelta) ->
        renderer.render(new GraphicsDraw(graphics), mouseX, mouseY));
  }

  public static void registerHud(Identifier id, HudRenderer renderer) {
    HudElementRegistry.addLast(id, (graphics, delta) ->
        renderer.render(new GraphicsDraw(graphics), delta.getGameTimeDeltaPartialTick(false)));
  }

  // ----- Tasten und Befehle -----

  public static KeyMapping registerKey(KeyMapping mapping) {
    return KeyBindingHelper.registerKeyBinding(mapping);
  }

  public static int boundKey(KeyMapping mapping) {
    return KeyBindingHelper.getBoundKeyOf(mapping).getValue();
  }

  public static void registerCommands(
      Consumer<CommandDispatcher<FabricClientCommandSource>> commands) {
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, context) -> commands.accept(dispatcher));
  }

  public static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
    return ClientCommandManager.literal(name);
  }

  public static <T> RequiredArgumentBuilder<FabricClientCommandSource, T> argument(String name,
      ArgumentType<T> type) {
    return ClientCommandManager.argument(name, type);
  }

  // ----- Items -----

  /** Was in einer Shulkerbox steckt, nur aus den Item-Daten gelesen. */
  public static List<ItemStack> containerContents(ItemStack stack) {
    ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
    return contents == null ? List.of() : contents.nonEmptyStream().toList();
  }

  // ----- Bilder -----

  private static NativeImage nativeImage(int width, int height, int[] argb) {
    NativeImage image = new NativeImage(width, height, false);
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        image.setPixel(x, y, argb[y * width + x]);
      }
    }
    return image;
  }

  public static void registerTexture(Identifier id, int width, int height, int[] argb) {
    minecraft().getTextureManager().register(id,
        new DynamicTexture(id::toString, nativeImage(width, height, argb)));
  }

  public static void releaseTexture(Identifier id) {
    minecraft().getTextureManager().release(id);
  }

  /** Öffnet eine Internetseite im Browser. */
  public static void openUrl(String url) {
    Util.getPlatform().openUri(url);
  }

  // ----- Datei auswählen -----

  /** @param result bekommt null, wenn nichts gewählt wurde; läuft auf einem anderen Thread */
  public static void openFileDialog(String title, Path folder, String description,
      String[] patterns, Consumer<Path> result) {
    Thread thread = new Thread(() -> {
      String chosen;
      try (MemoryStack stack = MemoryStack.stackPush()) {
        PointerBuffer filters = stack.mallocPointer(patterns.length);
        for (String pattern : patterns) {
          filters.put(stack.UTF8(pattern));
        }
        filters.flip();
        chosen = TinyFileDialogs.tinyfd_openFileDialog(title,
            folder.toAbsolutePath() + java.io.File.separator, filters, description, false);
      }
      result.accept(chosen == null ? null : Path.of(chosen));
    }, "LagerMod-Dateiauswahl");
    thread.setDaemon(true);
    thread.start();
  }
}
