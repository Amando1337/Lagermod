package de.amando.lagermod.fabric.style;

import de.amando.lagermod.laby.client.gui.screen.widget.Widget;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Liest {@code lager.lss}, dieselbe Stil-Datei wie im LabyMod-Addon. */
public final class StyleSheet {

  private static final String FILE = "/assets/lagermod/lager.lss";
  private static final String HOVER = ":hover";
  private static StyleSheet instance;

  /** Regeln nach dem letzten Namen im Selektor, damit nicht jede Regel geprüft werden muss. */
  private final Map<String, List<Rule>> rules = new HashMap<>();

  StyleSheet(String text) {
    int order = 0;
    for (String block : text.replaceAll("(?s)/\\*.*?\\*/", "").split("}")) {
      int brace = block.indexOf('{');
      if (brace < 0) {
        continue;
      }
      Map<String, String> values = new HashMap<>();
      for (String line : block.substring(brace + 1).split(";")) {
        int colon = line.indexOf(':');
        if (colon > 0) {
          values.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
        }
      }
      for (String selector : block.substring(0, brace).split(",")) {
        Rule rule = Rule.parse(selector.trim(), values, order++);
        this.rules.computeIfAbsent(rule.id(), id -> new ArrayList<>()).add(rule);
      }
    }
  }

  public static StyleSheet get() {
    if (instance == null) {
      try (InputStream stream = StyleSheet.class.getResourceAsStream(FILE)) {
        if (stream == null) {
          throw new IOException(FILE + " fehlt");
        }
        instance = new StyleSheet(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
      } catch (IOException exception) {
        throw new UncheckedIOException(exception);
      }
    }
    return instance;
  }

  public Style resolve(Widget widget, boolean hover) {
    List<Rule> matching = new ArrayList<>();
    for (String id : widget.getIds()) {
      for (Rule rule : this.rules.getOrDefault(id, List.of())) {
        if ((hover || !rule.hover()) && rule.matchesParents(widget)) {
          matching.add(rule);
        }
      }
    }
    matching.sort(Comparator.comparingInt(Rule::weight).thenComparingInt(Rule::order));
    Style style = widget.baseStyle();
    for (Rule rule : matching) {
      rule.values().forEach(style::set);
    }
    return style;
  }

  /** Eine Regel: {@code .eltern .id:hover}. */
  private record Rule(String id, String[] parents, boolean hover, Map<String, String> values,
      int order) {

    static Rule parse(String selector, Map<String, String> values, int order) {
      boolean hover = selector.endsWith(HOVER);
      String[] names = (hover ? selector.substring(0, selector.length() - HOVER.length())
          : selector).replace(".", "").split("\\s+");
      String[] parents = new String[names.length - 1];
      System.arraycopy(names, 0, parents, 0, parents.length);
      return new Rule(names[names.length - 1], parents, hover, values, order);
    }

    int weight() {
      return this.parents.length + (this.hover ? 1 : 0);
    }

    boolean matchesParents(Widget widget) {
      Widget current = widget.parent();
      for (int i = this.parents.length - 1; i >= 0; i--) {
        while (current != null && !current.hasId(this.parents[i])) {
          current = current.parent();
        }
        if (current == null) {
          return false;
        }
        current = current.parent();
      }
      return true;
    }
  }
}
