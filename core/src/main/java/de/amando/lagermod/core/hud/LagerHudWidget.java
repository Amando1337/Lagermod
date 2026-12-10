package de.amando.lagermod.core.hud;

import de.amando.lagermod.core.LagerAddon;
import java.util.HashMap;
import java.util.Map;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidget;
import net.labymod.api.client.gui.hud.hudwidget.text.TextHudWidgetConfig;
import net.labymod.api.client.gui.hud.hudwidget.text.TextLine;

/**
 * Zeigt die Gesamtanzahl pro Item. Gelöschte Items verschwinden sofort wieder.
 * Auswahl und Mindestbestand folgen in Phase 4.
 */
public class LagerHudWidget extends TextHudWidget<TextHudWidgetConfig> {

  private final LagerAddon addon;
  private final Map<String, TextLine> lines = new HashMap<>();
  private long shownRevision = -1;

  public LagerHudWidget(LagerAddon addon) {
    super("lager_widget");
    this.addon = addon;
  }

  @Override
  public void onUpdate() {
    if (this.addon.lager() == null) {
      return;
    }
    long revision = this.addon.lager().revision();
    if (revision == this.shownRevision) {
      return;
    }
    this.shownRevision = revision;

    Map<String, Integer> totals = this.addon.lager().totals();
    for (Map.Entry<String, Integer> entry : totals.entrySet()) {
      String value = entry.getValue() + "x";
      TextLine line = this.lines.get(entry.getKey());
      if (line == null) {
        this.lines.put(entry.getKey(), super.createLine(capitalize(entry.getKey()), value));
      } else {
        line.updateAndFlush(value);
        line.setState(TextLine.State.VISIBLE);
      }
    }

    // Items, die es nicht mehr gibt, ausblenden (vorher blieben sie bis zum Neustart stehen)
    for (Map.Entry<String, TextLine> entry : this.lines.entrySet()) {
      if (!totals.containsKey(entry.getKey())) {
        entry.getValue().setState(TextLine.State.HIDDEN);
      }
    }
  }

  private static String capitalize(String name) {
    if (name == null || name.isEmpty()) {
      return "";
    }
    return Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }
}
