package de.amando.lagermod.version;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import de.amando.lagermod.fabric.Draw;
import de.amando.lagermod.laby.client.gui.screen.activity.Activity;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLMisc;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

/** Alles, was in jeder Minecraft-Version anders heißt: hier für 26.4. */
public final class Compat {

  private static final Map<Identifier, TextureResources> TEXTURES = new HashMap<>();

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
    return minecraft().gui.screen();
  }

  public static void setScreen(Screen screen) {
    minecraft().gui.setScreen(screen);
  }

  public static Screen activityScreen(Activity activity) {
    return new VersionActivityScreen(activity);
  }

  public static void setOverlayMessage(Component message) {
    minecraft().gui.hud.setOverlayMessage(message, false);
  }

  /** Nur im eigenen Chat, nichts geht an den Server. */
  public static void chatMessage(Component message) {
    minecraft().gui.hud.getChat().addClientSystemMessage(message);
  }

  public static void afterRender(Screen screen, ScreenRenderer renderer) {
    ScreenEvents.afterExtract(screen).register((current, graphics) ->
        renderer.render(new GraphicsDraw(graphics), graphics.mouseX(), graphics.mouseY()));
  }

  public static void registerHud(Identifier id, HudRenderer renderer) {
    HudElementRegistry.addLast(id, new HudElement() {
      private float partialTick = 1.0F;

      @Override
      public void update(DeltaTracker delta) {
        this.partialTick = delta.getGameTimeDeltaPartialTick(false);
      }

      @Override
      public void extractRenderState(GuiGraphicsExtractor graphics) {
        renderer.render(new GraphicsDraw(graphics), this.partialTick);
      }
    });
  }

  // ----- Tasten und Befehle -----

  public static KeyMapping registerKey(KeyMapping mapping) {
    return KeyMappingHelper.registerKeyMapping(mapping);
  }

  public static int boundKey(KeyMapping mapping) {
    return KeyMappingHelper.getBoundKeyOf(mapping).getValue();
  }

  public static void registerCommands(
      Consumer<CommandDispatcher<FabricClientCommandSource>> commands) {
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, context) -> commands.accept(dispatcher));
  }

  public static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
    return ClientCommands.literal(name);
  }

  public static <T> RequiredArgumentBuilder<FabricClientCommandSource, T> argument(String name,
      ArgumentType<T> type) {
    return ClientCommands.argument(name, type);
  }

  // ----- Items -----

  /** Was in einer Shulkerbox steckt, nur aus den Item-Daten gelesen. */
  public static List<ItemStack> containerContents(ItemStack stack) {
    ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
    return contents == null ? List.of() : contents.nonEmptyItemCopyStream().toList();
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
    releaseTexture(id);
    try (NativeImage image = nativeImage(width, height, argb)) {
      TextureResources texture = TextureResources.from2dImage(id::toString, image);
      TEXTURES.put(id, texture);
      minecraft().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
    }
  }

  public static void releaseTexture(Identifier id) {
    TextureResources texture = TEXTURES.remove(id);
    if (texture != null) {
      minecraft().getTextureManager().release(id);
      texture.close();
    }
  }

  /** Öffnet eine Internetseite im Browser. */
  public static void openUrl(String url) {
    SDLMisc.SDL_OpenURL(url);
  }

  // ----- Datei auswählen -----

  /** @param result bekommt null, wenn nichts gewählt wurde; evtl. auf einem anderen Thread */
  public static void openFileDialog(String title, Path folder, String description,
      String[] patterns, Consumer<Path> result) {
    // SDL will "png;jpg" statt "*.png", "*.jpg"
    ByteBuffer name = MemoryUtil.memUTF8(description);
    ByteBuffer pattern = MemoryUtil.memUTF8(String.join(";", patterns).replace("*.", ""));
    SDL_DialogFileFilter.Buffer filters = SDL_DialogFileFilter.calloc(1);
    filters.get(0).name(name).pattern(pattern);
    SDL_DialogFileCallback[] callback = new SDL_DialogFileCallback[1];
    callback[0] = SDL_DialogFileCallback.create((userData, files, filter) -> {
      long first = files == MemoryUtil.NULL ? MemoryUtil.NULL : MemoryUtil.memGetAddress(files);
      Path chosen = first == MemoryUtil.NULL ? null : Path.of(MemoryUtil.memUTF8(first));
      // Erst danach aufräumen: SDL braucht alles, bis der Dialog zu ist
      minecraft().execute(() -> {
        callback[0].free();
        filters.free();
        MemoryUtil.memFree(name);
        MemoryUtil.memFree(pattern);
      });
      result.accept(chosen);
    });
    SDLDialog.SDL_ShowOpenFileDialog(callback[0], MemoryUtil.NULL, MemoryUtil.NULL, filters,
        folder.toAbsolutePath().toString(), false);
  }
}
