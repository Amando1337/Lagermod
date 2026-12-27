package de.amando.lagermod.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.laby.Laby;
import de.amando.lagermod.laby.client.chat.ActionBar;
import de.amando.lagermod.laby.client.chat.command.Command;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.gui.mouse.MutableMouse;
import de.amando.lagermod.laby.client.gui.screen.ScreenContext;
import de.amando.lagermod.laby.client.gui.screen.ScreenInstance;
import de.amando.lagermod.laby.client.gui.screen.key.Key;
import de.amando.lagermod.laby.client.gui.screen.key.MouseButton;
import de.amando.lagermod.laby.client.gui.screen.state.ScreenCanvas;
import de.amando.lagermod.laby.client.render.matrix.Stack;
import de.amando.lagermod.laby.client.world.item.ItemStack;
import de.amando.lagermod.laby.event.EventBus;
import de.amando.lagermod.laby.event.Phase;
import de.amando.lagermod.laby.event.client.gui.screen.ScreenDisplayEvent;
import de.amando.lagermod.laby.event.client.input.KeyEvent;
import de.amando.lagermod.laby.event.client.input.MouseButtonEvent;
import de.amando.lagermod.laby.event.client.lifecycle.GameTickEvent;
import de.amando.lagermod.laby.event.client.render.ScreenRenderEvent;
import de.amando.lagermod.laby.event.client.render.overlay.IngameOverlayRenderEvent;
import de.amando.lagermod.laby.event.client.render.world.RenderBlockSelectionBoxEvent;
import de.amando.lagermod.laby.event.client.world.ItemStackTooltipEvent;
import de.amando.lagermod.laby.event.client.world.WorldEnterEvent;
import de.amando.lagermod.laby.event.client.world.WorldLeaveEvent;
import de.amando.lagermod.version.Compat;
import de.amando.lagermod.version.Keys;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Verbindet LagerMod mit Fabric: gibt Ticks, Tasten, Fenster und das HUD weiter. */
public final class LagerRuntime {

  static final Logger LOGGER = LoggerFactory.getLogger("LagerMod");
  private static final Path CONFIG_FILE = Path.of("config", "lagermod", "einstellungen.json");

  private final LagerAddon addon = new LagerAddon();
  private final KeyMapping openKey;
  private final KeyMapping hudEditorKey;
  private boolean started;

  public LagerRuntime() {
    KeyMapping.Category category =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath("lagermod", "main"));
    this.openKey = Compat.registerKey(new KeyMapping("key.lagermod.open", Keys.F8, category));
    this.hudEditorKey =
        Compat.registerKey(new KeyMapping("key.lagermod.hud_editor", Keys.F9, category));
  }

  public void register() {
    // Erst jetzt sind Sprache und Items geladen
    ClientLifecycleEvents.CLIENT_STARTED.register(client -> this.start());
    ClientLifecycleEvents.CLIENT_STOPPING.register(client -> this.stop());
    ClientTickEvents.END_CLIENT_TICK.register(client -> this.tick());
    ClientPlayConnectionEvents.JOIN.register(
        (handler, sender, client) -> Tasks.nextTick(() -> EventBus.fire(new WorldEnterEvent())));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> Tasks.nextTick(() -> EventBus.fire(new WorldLeaveEvent())));
    ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> this.watch(screen));
    ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
      List<Component> added = new ArrayList<>();
      EventBus.fire(new ItemStackTooltipEvent(new ItemStack(stack), added));
      added.forEach(line -> lines.add(line.toMinecraft()));
    });
    Compat.registerHud(Identifier.fromNamespaceAndPath("lagermod", "hud"), this::renderHud);
    Compat.registerCommands(this::registerCommands);
  }

  private void start() {
    this.addon.start(CONFIG_FILE);
    this.started = true;
    this.syncKeys();
  }

  private void stop() {
    if (this.started) {
      this.addon.saveConfiguration();
      this.addon.lager().flush();
    }
  }

  // ----- Tick und Tasten -----

  private void tick() {
    if (!this.started) {
      return;
    }
    Tasks.run();
    ActionBar.tick();
    this.syncKeys();
    this.pressIfClicked(this.openKey, this.addon.configuration().openKey().get());
    this.pressIfClicked(this.hudEditorKey, this.addon.configuration().hudEditorKey().get());
    EventBus.fire(new GameTickEvent(Phase.POST));
  }

  private void pressIfClicked(KeyMapping mapping, Key key) {
    boolean clicked = false;
    while (mapping.consumeClick()) {
      clicked = true;
    }
    if (clicked) {
      Laby.references().hotkeyService().press(key);
    }
  }

  /** Die Tasten stellt man in Minecrafts Steuerung ein; LagerMod liest sie von dort. */
  private void syncKeys() {
    this.addon.configuration().openKey().set(keyOf(this.openKey));
    this.addon.configuration().hudEditorKey().set(keyOf(this.hudEditorKey));
  }

  private static Key keyOf(KeyMapping mapping) {
    return mapping.isUnbound() ? Key.NONE
        : Key.of(Compat.boundKey(mapping), mapping.getTranslatedKeyMessage().getString());
  }

  // ----- Fenster -----

  /** Fabric vergisst diese Anmeldungen bei jedem Neuaufbau, deshalb hier jedes Mal neu. */
  private void watch(Screen screen) {
    EventBus.fire(new ScreenDisplayEvent(new ScreenInstance(screen)));
    ScreenEvents.remove(screen).register(
        removed -> EventBus.fire(new ScreenDisplayEvent(null)));
    Compat.afterRender(screen, (draw, mouseX, mouseY) -> EventBus.fire(
        new ScreenRenderEvent(Phase.POST, context(draw, mouseX, mouseY))));
    ScreenMouseEvents.allowMouseClick(screen).register((current, event) -> allow(
        MouseButtonEvent.Action.CLICK, event));
    ScreenMouseEvents.allowMouseRelease(screen).register((current, event) -> allow(
        MouseButtonEvent.Action.RELEASE, event));
    ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> !EventBus.fire(
        new KeyEvent(KeyEvent.State.PRESS, Key.of(event.key()))).isCancelled());
  }

  private static boolean allow(MouseButtonEvent.Action action,
      net.minecraft.client.input.MouseButtonEvent event) {
    return !EventBus.fire(new MouseButtonEvent(action, new MouseButton(event.button()),
        new MutableMouse(event.x(), event.y()))).isCancelled();
  }

  private static ScreenContext context(Draw draw, double mouseX, double mouseY) {
    return new ScreenContext(new ScreenCanvas(draw), new Stack(draw.pose()),
        new MutableMouse(mouseX, mouseY));
  }

  // ----- HUD -----

  private void renderHud(Draw draw, float partialTick) {
    if (!this.started) {
      return;
    }
    FrameTime.set(partialTick);
    ScreenContext context = context(draw, -1.0, -1.0);
    if (Minecraft.getInstance().hitResult instanceof BlockHitResult hit
        && hit.getType() == HitResult.Type.BLOCK) {
      RenderBlockSelectionBoxEvent event = EventBus.fire(new RenderBlockSelectionBoxEvent(
          hit.getBlockPos().getX(), hit.getBlockPos().getY(), hit.getBlockPos().getZ()));
      if (event.getLineColor() != null) {
        TargetFrame.draw(context.canvas(), event.getX(), event.getY(), event.getZ(),
            event.getLineColor().argb());
      }
    }
    EventBus.fire(new IngameOverlayRenderEvent(Phase.POST, context, false));
  }

  // ----- Befehl -----

  /** Läuft nur auf dem eigenen PC, nichts geht an den Server. */
  private void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
    dispatcher.register(Compat.literal("lager")
        .executes(context -> this.runCommand(""))
        .then(Compat.argument("item", StringArgumentType.greedyString())
            .executes(context -> this.runCommand(
                StringArgumentType.getString(context, "item")))));
  }

  private int runCommand(String arguments) {
    for (Command command : this.addon.commands()) {
      if (command.name().equals("lager")) {
        command.execute("lager", arguments.isBlank() ? new String[0]
            : arguments.trim().split("\\s+"));
      }
    }
    return 1;
  }
}
