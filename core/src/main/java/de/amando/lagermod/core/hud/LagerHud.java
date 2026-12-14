package de.amando.lagermod.core.hud;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.HudPanel;
import de.amando.lagermod.core.data.ItemSummary;
import de.amando.lagermod.core.data.Project;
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
  private static final int OK = 0xFF22C55E;
  private static final int CLOCK = 0xFF22D3EE;
  private static final String[] DAYS = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};

  private final LagerAddon addon;
  private final Map<Integer, RoundedData> shapes = new HashMap<>();
  /** Lage jeder Tafel im letzten Bild, in skalierten Bildschirm-Pixeln (für den Editor). */
  private final Map<String, Bounds> bounds = new HashMap<>();

  public LagerHud(LagerAddon addon) {
    this.addon = addon;
  }

  @Subscribe
  public void onOverlay(IngameOverlayRenderEvent event) {
    if (event.phase() != Phase.POST || event.isGuiHidden() || this.addon.isHudEditorOpen()) {
      return;
    }
    if (!this.addon.configuration().enabled().get() || this.addon.lager() == null
        || !this.addon.labyAPI().minecraft().isIngame()) {
      return;
    }
    for (HudPanel panel : this.addon.lager().hudPanels()) {
      if (panel.isVisible()) {
        this.render(event.context(), panel, false);
      }
    }
  }

  /**
   * Zeichnet das HUD.
   *
   * @param preview im Editor: auch ohne Items sichtbar und auch wenn es ausgeblendet ist
   */
  public void render(ScreenContext context, HudPanel config, boolean preview) {
    List<Line> lines = this.lines(config, preview);
    if (lines.isEmpty()) {
      return;
    }
    ScreenCanvas canvas = context.canvas();
    boolean icons = config.isIcons();
    boolean title = config.isShowTitle();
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

    float scale = Math.max(0.5F, Math.min(2.0F, config.getScale() / 100.0F));
    Window window = Laby.labyAPI().minecraft().minecraftWindow();
    float rangeX = Math.max(0.0F, window.getScaledWidth() - width * scale);
    float rangeY = Math.max(0.0F, window.getScaledHeight() - height * scale);
    float x = clamp01(config.getX()) * rangeX;
    float y = clamp01(config.getY()) * rangeY;

    this.bounds.put(config.getId(), new Bounds(x, y, width * scale, height * scale,
        System.currentTimeMillis()));

    Stack stack = context.stack();
    stack.push();
    try {
      stack.translate(x, y, 0.0F);
      stack.scale(scale, scale, 1.0F);

      int alpha = Math.round(Math.max(0, Math.min(100, config.getOpacity())) * 2.55F);
      if (alpha > 0) {
        int color = (alpha << 24) | PANEL_RGB;
        if (config.isRounded()) {
          canvas.submitRelativeRoundedRect(0.0F, 0.0F, width, height, color,
              this.shape(config.getRadius()));
        } else {
          canvas.submitRelativeRect(0.0F, 0.0F, width, height, color);
        }
      }

      float cursorY = PADDING;
      if (title) {
        int titleRgb = config.isTitleColored() ? config.getTitleColor() : 0xFFFFFF;
        canvas.submitComponent(titleText, PADDING, cursorY + 1.0F, 0xFF000000 | titleRgb,
            TextRenderingOptions.SHADOW);
        canvas.submitRelativeRect(PADDING, cursorY + TITLE_HEIGHT - 3.0F, width - PADDING * 2.0F,
            1.0F, config.isTitleColored() ? 0x80000000 | titleRgb : 0x40FFFFFF);
        cursorY += TITLE_HEIGHT;
      }
      for (Line line : lines) {
        float textY = cursorY + (rowHeight - 8.0F) / 2.0F;
        float textX = PADDING;
        if (icons && line.icon != null) {
          canvas.submitItem(line.icon, Math.round(PADDING), Math.round(cursorY + 1.0F));
          textX += ICON_SPACE;
        }
        canvas.submitText(line.label, textX, textY, line.value.isEmpty() ? line.color : TEXT,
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

  private Component title(HudPanel config) {
    Component title = Component.text(config.getName()).decorate(TextDecoration.BOLD);
    if (!config.isShowStorageName() || this.addon.lager() == null) {
      return title;
    }
    return Component.empty().append(title).append(Component.text(" · "
        + this.addon.lager().activeStorage().getName()));
  }

  private List<Line> lines(HudPanel config, boolean preview) {
    List<Line> lines = new ArrayList<>();
    if (config.isShowClock()) {
      String clock = this.clockText();
      if (!clock.isEmpty()) {
        lines.add(new Line(clock, "", CLOCK, null));
      }
    }
    if (config.isShowClock() && config.isClockOnly()) {
      return lines;
    }
    boolean stacks = config.isShowStacks();
    int max = Math.max(1, config.getMaxLines());
    boolean colors = config.isLowColors();
    List<ItemSummary> items = new ArrayList<>(
        this.addon.lager().hudItems(config));
    if (config.isShowLow()) {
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
    this.addProjectLines(config, lines, max, colors);
    if (lines.isEmpty() && preview) {
      lines.add(new Line(I18n.translate(config.isOnlyPinned()
          ? "lagermod.hud.none_pinned" : "lagermod.hud.empty"), "", HINT, null));
    }
    return lines;
  }

  /** Uhrzeit und Datum vom PC, je nach Schaltern im HUD-Editor. */
  private String clockText() {
    var config = this.addon.configuration();
    java.time.LocalDateTime now = java.time.LocalDateTime.now();
    StringBuilder text = new StringBuilder();
    if (config.clockTime().get()) {
      text.append(String.format(config.clockSeconds().get() ? "%02d:%02d:%02d" : "%02d:%02d",
          now.getHour(), now.getMinute(), now.getSecond()));
    }
    if (config.clockDate().get()) {
      if (text.length() > 0) {
        text.append(" · ");
      }
      if (config.clockWeekday().get()) {
        text.append(DAYS[now.getDayOfWeek().getValue() - 1]).append(' ');
      }
      text.append(String.format("%02d.%02d.", now.getDayOfMonth(), now.getMonthValue()));
      if (config.clockYear().get()) {
        text.append(now.getYear());
      }
    }
    return text.toString();
  }

  /** Projekt der Tafel: die ID, sonst das erste Projekt des Lagers. */
  public Project projectFor(HudPanel config) {
    List<Project> projects = this.addon.lager().projects();
    if (projects.isEmpty()) {
      return null;
    }
    if (config.getProjectId() != null) {
      for (Project project : projects) {
        if (project.getId().equals(config.getProjectId())) {
          return project;
        }
      }
    }
    return projects.get(0);
  }

  /** "Haus 3/5" und darunter, was noch fehlt. */
  private void addProjectLines(HudPanel config, List<Line> lines, int max, boolean colors) {
    if (!config.isShowProject() || !this.addon.configuration().projects().get()) {
      return;
    }
    Project project = this.projectFor(config);
    if (project == null) {
      return;
    }
    List<Project.Status> statuses = this.addon.lager().projectStatus(project);
    int done = 0;
    for (Project.Status status : statuses) {
      if (status.enough()) {
        done++;
      }
    }
    boolean complete = done == statuses.size();
    lines.add(new Line("▸ " + project.getName(), done + "/" + statuses.size()
        + (complete && !statuses.isEmpty() ? " ✔" : ""), complete ? OK : ACCENT, null));
    int shown = 0;
    for (Project.Status status : statuses) {
      if (status.enough()) {
        continue;
      }
      if (shown++ >= max) {
        break;
      }
      String label = status.entry().getLabel();
      label = label.isEmpty() ? label : label.substring(0, 1).toUpperCase(java.util.Locale.ROOT)
          + label.substring(1);
      ItemStack icon;
      try {
        icon = ItemNames.resolve(status.entry().getKey());
      } catch (RuntimeException exception) {
        icon = null;
      }
      lines.add(new Line(label, "-" + StackFormat.number(status.missing()),
          !colors ? VALUE : status.have() > 0 ? WARN : LOW, icon));
    }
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

  private Bounds boundsOf(HudPanel panel) {
    Bounds bounds = panel == null ? null : this.bounds.get(panel.getId());
    return bounds != null && System.currentTimeMillis() - bounds.millis < 250L ? bounds : null;
  }

  public boolean wasRenderedRecently(HudPanel panel) {
    return this.boundsOf(panel) != null;
  }

  public float screenX(HudPanel panel) {
    Bounds bounds = this.boundsOf(panel);
    return bounds == null ? 0.0F : bounds.x;
  }

  public float screenY(HudPanel panel) {
    Bounds bounds = this.boundsOf(panel);
    return bounds == null ? 0.0F : bounds.y;
  }

  public float screenWidth(HudPanel panel) {
    Bounds bounds = this.boundsOf(panel);
    return bounds == null ? 0.0F : bounds.width;
  }

  public float screenHeight(HudPanel panel) {
    Bounds bounds = this.boundsOf(panel);
    return bounds == null ? 0.0F : bounds.height;
  }

  public boolean contains(HudPanel panel, float x, float y) {
    Bounds bounds = this.boundsOf(panel);
    return bounds != null && x >= bounds.x && x < bounds.x + bounds.width
        && y >= bounds.y && y < bounds.y + bounds.height;
  }

  /** Verschiebt die Tafel, sodass die linke obere Ecke an dieser Stelle liegt (bleibt im Bild). */
  public void moveTo(HudPanel panel, float x, float y) {
    Window window = Laby.labyAPI().minecraft().minecraftWindow();
    float rangeX = Math.max(0.0F, window.getScaledWidth() - this.screenWidth(panel));
    float rangeY = Math.max(0.0F, window.getScaledHeight() - this.screenHeight(panel));
    panel.setX(rangeX <= 0.0F ? 0.0F : x / rangeX);
    panel.setY(rangeY <= 0.0F ? 0.0F : y / rangeY);
  }

  /** Schnellwahl im Editor: in eine Ecke, mit etwas Abstand zum Rand. */
  public void moveToCorner(HudPanel panel, boolean right, boolean bottom) {
    Window window = Laby.labyAPI().minecraft().minecraftWindow();
    float margin = 4.0F;
    float rangeX = Math.max(1.0F, window.getScaledWidth() - this.screenWidth(panel));
    float rangeY = Math.max(1.0F, window.getScaledHeight() - this.screenHeight(panel));
    panel.setX(right ? 1.0F - margin / rangeX : margin / rangeX);
    // Unten etwas höher, damit die Tafel nicht auf der Hotbar liegt
    panel.setY(bottom ? 1.0F - 40.0F / rangeY : margin / rangeY);
  }

  private record Bounds(float x, float y, float width, float height, long millis) {
  }

  private record Line(String label, String value, int color, ItemStack icon) {
  }
}
