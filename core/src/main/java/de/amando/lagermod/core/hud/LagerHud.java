package de.amando.lagermod.core.hud;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.LagerConfig;
import de.amando.lagermod.core.data.ItemSummary;
import de.amando.lagermod.core.data.StackFormat;
import de.amando.lagermod.core.data.StoredItem;
import de.amando.lagermod.core.item.ItemNames;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.labymod.api.Laby;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextDecoration;
import net.labymod.api.client.gfx.pipeline.renderer.text.TextRenderingOptions;
import net.labymod.api.client.gui.screen.ScreenContext;
import net.labymod.api.client.gui.screen.state.RoundedData;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.gui.window.Window;
import net.labymod.api.client.render.matrix.Stack;
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.event.Phase;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.render.overlay.IngameOverlayRenderEvent;
import net.labymod.api.util.I18n;

/**
 * Das Kistenlager-HUD: eine kleine Tafel mit Items und ihrer Gesamtanzahl. Position, Größe und
 * Aussehen kommen aus den Einstellungen und werden im eigenen HUD-Editor (F9) geändert.
 *
 * <p>Die Position ist als Anteil des freien Platzes gespeichert (0 = links/oben, 1 = rechts/unten).
 * So bleibt das HUD auch mit einer anderen Fenstergröße an derselben Stelle.</p>
 */
public class LagerHud {

  private static final float PADDING = 4.0F;
  private static final float TITLE_HEIGHT = 13.0F;
  private static final float TEXT_ROW = 11.0F;
  private static final float ICON_ROW = 18.0F;
  private static final float ICON_SPACE = 19.0F;
  private static final float VALUE_GAP = 10.0F;

  private static final int PANEL_RGB = 0x120E1C;
  private static final int ACCENT = 0xFFA855F7;
  private static final int TEXT = 0xFFFFFFFF;
  private static final int VALUE = 0xFFE0E0EA;
  private static final int LOW = 0xFFE11D48;
  private static final int WARN = 0xFFEAB308;
  private static final int HINT = 0xFFB4B4C4;

  private static final Component TITLE = Component.translatable("lagermod.hud.title")
      .decorate(TextDecoration.BOLD);

  private final LagerAddon addon;
  private final Map<Integer, RoundedData> shapes = new HashMap<>();

  // Lage im letzten Bild, in skalierten Bildschirm-Pixeln (für den Editor)
  private float screenX;
  private float screenY;
  private float screenWidth;
  private float screenHeight;
  private long lastRenderMillis;

  public LagerHud(LagerAddon addon) {
    this.addon = addon;
  }

  @Subscribe
  public void onOverlay(IngameOverlayRenderEvent event) {
    if (event.phase() != Phase.POST || event.isGuiHidden() || this.addon.isHudEditorOpen()) {
      return;
    }
    LagerConfig config = this.addon.configuration();
    if (!config.enabled().get() || !config.hudVisible().get() || this.addon.lager() == null
        || !this.addon.labyAPI().minecraft().isIngame()) {
      return;
    }
    this.render(event.context(), false);
  }

  /**
   * Zeichnet das HUD.
   *
   * @param preview im Editor: auch ohne Items sichtbar und auch wenn es ausgeblendet ist
   */
  public void render(ScreenContext context, boolean preview) {
    LagerConfig config = this.addon.configuration();
    List<Line> lines = this.lines(config, preview);
    if (lines.isEmpty()) {
      return;
    }
    ScreenCanvas canvas = context.canvas();
    boolean icons = config.hudIcons().get();
    boolean title = config.hudShowTitle().get();
    float rowHeight = icons ? ICON_ROW : TEXT_ROW;

    Component titleText = this.title(config);
    float labelWidth = title ? canvas.getTextWidth(titleText) : 0.0F;
    float valueWidth = 0.0F;
    for (Line line : lines) {
      float width = canvas.getTextWidth(line.label) + (icons && line.icon != null ? ICON_SPACE : 0);
      labelWidth = Math.max(labelWidth, width);
      valueWidth = Math.max(valueWidth, canvas.getTextWidth(line.value));
    }
    float width = PADDING * 2.0F + labelWidth + (valueWidth > 0 ? VALUE_GAP + valueWidth : 0);
    float height = PADDING * 2.0F + (title ? TITLE_HEIGHT : 0.0F) + lines.size() * rowHeight;

    float scale = Math.max(0.5F, Math.min(2.0F, config.hudScale().get() / 100.0F));
    Window window = Laby.labyAPI().minecraft().minecraftWindow();
    float rangeX = Math.max(0.0F, window.getScaledWidth() - width * scale);
    float rangeY = Math.max(0.0F, window.getScaledHeight() - height * scale);
    float x = clamp01(config.hudX().get()) * rangeX;
    float y = clamp01(config.hudY().get()) * rangeY;

    this.screenX = x;
    this.screenY = y;
    this.screenWidth = width * scale;
    this.screenHeight = height * scale;
    this.lastRenderMillis = System.currentTimeMillis();

    Stack stack = context.stack();
    stack.push();
    try {
      stack.translate(x, y, 0.0F);
      stack.scale(scale, scale, 1.0F);

      int alpha = Math.round(Math.max(0, Math.min(100, config.hudOpacity().get())) * 2.55F);
      if (alpha > 0) {
        int color = (alpha << 24) | PANEL_RGB;
        if (config.hudRounded().get()) {
          canvas.submitRelativeRoundedRect(0.0F, 0.0F, width, height, color,
              this.shape(config.hudRadius().get()));
        } else {
          canvas.submitRelativeRect(0.0F, 0.0F, width, height, color);
        }
      }

      float cursorY = PADDING;
      if (title) {
        canvas.submitComponent(titleText, PADDING, cursorY + 1.0F, ACCENT,
            TextRenderingOptions.SHADOW);
        canvas.submitRelativeRect(PADDING, cursorY + TITLE_HEIGHT - 3.0F, width - PADDING * 2.0F,
            1.0F, 0x80A855F7);
        cursorY += TITLE_HEIGHT;
      }
      for (Line line : lines) {
        float textY = cursorY + (rowHeight - 8.0F) / 2.0F;
        float textX = PADDING;
        if (icons && line.icon != null) {
          canvas.submitItem(line.icon, Math.round(PADDING), Math.round(cursorY + 1.0F));
          textX += ICON_SPACE;
        }
        canvas.submitText(line.label, textX, textY, line.value.isEmpty() ? HINT : TEXT,
            TextRenderingOptions.SHADOW);
        if (!line.value.isEmpty()) {
          canvas.submitText(line.value, width - PADDING - canvas.getTextWidth(line.value), textY,
              line.color, TextRenderingOptions.SHADOW);
        }
        cursorY += rowHeight;
      }
    } finally {
      stack.pop();
    }
  }

  private Component title(LagerConfig config) {
    if (!config.hudShowStorageName().get() || this.addon.lager() == null) {
      return TITLE;
    }
    return Component.empty().append(TITLE).append(Component.text(" · "
        + this.addon.lager().activeStorage().getName()));
  }

  private List<Line> lines(LagerConfig config, boolean preview) {
    List<Line> lines = new ArrayList<>();
    boolean stacks = config.hudShowStacks().get();
    int max = Math.max(1, config.hudMaxLines().get());
    boolean colors = config.hudLowColors().get();
    List<ItemSummary> items = new ArrayList<>(
        this.addon.lager().hudItems(config.hudOnlyPinned().get()));
    if (config.hudShowLow().get()) {
      // Knappe Items immer zeigen, auch wenn sie nicht markiert sind
      java.util.Set<String> shown = new java.util.HashSet<>();
      for (ItemSummary summary : items) {
        shown.add(summary.key());
      }
      for (ItemSummary low : this.addon.lager().lowStock()) {
        if (shown.add(low.key())) {
          items.add(low);
        }
      }
    }
    for (ItemSummary summary : items) {
      if (lines.size() >= max) {
        break;
      }
      String value = StackFormat.number(summary.total()) + "x"
          + (stacks && summary.total() >= StackFormat.STACK
              ? " (" + StackFormat.stacks(summary.total()) + ")" : "");
      int color = !colors ? VALUE : summary.isLow() || (summary.minimum() > 0 && summary.total() == 0) ? LOW
          : summary.isNearlyLow() ? WARN : VALUE;
      lines.add(new Line(summary.label(), value, color, icon(summary)));
    }
    if (lines.isEmpty() && preview) {
      lines.add(new Line(I18n.translate(config.hudOnlyPinned().get()
          ? "lagermod.hud.none_pinned" : "lagermod.hud.empty"), "", HINT, null));
    }
    return lines;
  }

  private static ItemStack icon(ItemSummary summary) {
    try {
      if (!summary.places().isEmpty()) {
        StoredItem item = summary.places().get(0).item();
        String id = item.getItemId();
        return ItemNames.resolve(id != null && !id.isBlank() ? id : item.getName());
      }
      return ItemNames.resolve(summary.name());
    } catch (RuntimeException exception) {
      return null;
    }
  }

  private RoundedData shape(int radius) {
    int clamped = Math.max(1, Math.min(10, radius));
    return this.shapes.computeIfAbsent(clamped,
        value -> RoundedData.builder().setRadius(value).build());
  }

  private static float clamp01(Float value) {
    return value == null ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
  }

  // ----- Für den Editor -----

  public boolean wasRenderedRecently() {
    return System.currentTimeMillis() - this.lastRenderMillis < 250L;
  }

  public float screenX() {
    return this.screenX;
  }

  public float screenY() {
    return this.screenY;
  }

  public float screenWidth() {
    return this.screenWidth;
  }

  public float screenHeight() {
    return this.screenHeight;
  }

  public boolean contains(float x, float y) {
    return this.wasRenderedRecently() && x >= this.screenX && x < this.screenX + this.screenWidth
        && y >= this.screenY && y < this.screenY + this.screenHeight;
  }

  /** Verschiebt das HUD, sodass die linke obere Ecke an dieser Stelle liegt (bleibt im Bild). */
  public void moveTo(float x, float y) {
    Window window = Laby.labyAPI().minecraft().minecraftWindow();
    float rangeX = Math.max(0.0F, window.getScaledWidth() - this.screenWidth);
    float rangeY = Math.max(0.0F, window.getScaledHeight() - this.screenHeight);
    LagerConfig config = this.addon.configuration();
    config.hudX().set(rangeX <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, x / rangeX)));
    config.hudY().set(rangeY <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, y / rangeY)));
  }

  /** Schnellwahl im Editor: in eine Ecke, mit etwas Abstand zum Rand. */
  public void moveToCorner(boolean right, boolean bottom) {
    LagerConfig config = this.addon.configuration();
    Window window = Laby.labyAPI().minecraft().minecraftWindow();
    float margin = 4.0F;
    float rangeX = Math.max(1.0F, window.getScaledWidth() - this.screenWidth);
    float rangeY = Math.max(1.0F, window.getScaledHeight() - this.screenHeight);
    config.hudX().set(right ? 1.0F - margin / rangeX : margin / rangeX);
    // Unten etwas höher, damit das HUD nicht auf der Hotbar liegt
    config.hudY().set(bottom ? 1.0F - 40.0F / rangeY : margin / rangeY);
  }

  private record Line(String label, String value, int color, ItemStack icon) {
  }
}
