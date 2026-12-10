package de.amando.lagermod.core.hud;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ItemSummary;
import de.amando.lagermod.core.data.StackFormat;
import de.amando.lagermod.core.ui.Labels;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextColor;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidget;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidgetConfig;
import net.labymod.api.client.gui.hud.hudwidget.text.TextLine;
import net.labymod.api.client.gui.screen.widget.widgets.input.SwitchWidget.SwitchSetting;
import net.labymod.api.configuration.loader.property.ConfigProperty;

/**
 * Zeigt Items mit Gesamtanzahl. Mit "Nur angepinnte" erscheinen nur Items, die im Lagerfenster
 * mit "Im HUD zeigen" markiert wurden. Unter dem Mindestbestand wird die Zahl rot, knapp darüber
 * gelb.
 */
public class LagerHudWidget extends TextHudWidget<LagerHudWidget.LagerHudConfig> {

  private static final TextColor LOW = TextColor.color(0xE11D48);
  private static final TextColor WARN = TextColor.color(0xEAB308);
  private static final TextColor NORMAL = TextColor.color(0xE0E0EA);

  private final LagerAddon addon;
  private final Map<String, TextLine> lines = new HashMap<>();
  private long shownRevision = -1;
  private String shownSettings = "";

  public LagerHudWidget(LagerAddon addon) {
    super("lager_widget", LagerHudConfig.class);
    this.addon = addon;
  }

  @Override
  public void onUpdate() {
    if (this.addon.lager() == null) {
      return;
    }
    LagerHudConfig config = this.getConfig();
    boolean onlyPinned = config == null || config.onlyPinned().get();
    boolean stacks = config != null && config.showStacks().get();
    String settings = onlyPinned + "|" + stacks;
    long revision = this.addon.lager().revision();
    if (revision == this.shownRevision && settings.equals(this.shownSettings)) {
      return;
    }
    this.shownRevision = revision;
    this.shownSettings = settings;

    Set<String> visible = new HashSet<>();
    for (ItemSummary summary : this.addon.lager().hudItems(onlyPinned)) {
      visible.add(summary.key());
      String text = StackFormat.number(summary.total()) + "x"
          + (stacks && summary.total() >= StackFormat.STACK
              ? " (" + StackFormat.stacks(summary.total()) + ")" : "");
      Component value = Component.text(text, summary.isLow() || (summary.minimum() > 0
          && summary.total() == 0) ? LOW : summary.isNearlyLow() ? WARN : NORMAL);

      TextLine line = this.lines.get(summary.key());
      if (line == null) {
        this.lines.put(summary.key(),
            super.createLine(Labels.capitalize(summary.name()), value));
      } else {
        line.updateAndFlush(value);
        line.setState(TextLine.State.VISIBLE);
      }
    }

    // Was nicht mehr da ist (gelöscht, abgepinnt, anderes Lager), ausblenden
    for (Map.Entry<String, TextLine> entry : this.lines.entrySet()) {
      if (!visible.contains(entry.getKey())) {
        entry.getValue().setState(TextLine.State.HIDDEN);
      }
    }
  }

  public static class LagerHudConfig extends TextHudWidgetConfig {

    /** Nur angepinnte Items zeigen. Ist keins angepinnt, werden alle gezeigt. */
    @SwitchSetting
    private final ConfigProperty<Boolean> onlyPinned = new ConfigProperty<>(true);

    /** Zusätzlich in Stacks anzeigen, z. B. "1.240x (19 St. + 24)". */
    @SwitchSetting
    private final ConfigProperty<Boolean> showStacks = new ConfigProperty<>(false);

    public ConfigProperty<Boolean> onlyPinned() {
      return this.onlyPinned;
    }

    public ConfigProperty<Boolean> showStacks() {
      return this.showStacks;
    }
  }
}
