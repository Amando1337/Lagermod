package de.amando.lagermod.core.server;

import de.amando.lagermod.core.LagerConfig;
import java.util.Collection;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.labymod.api.Laby;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.TextColor;
import net.labymod.api.client.component.serializer.plain.PlainTextComponentSerializer;
import net.labymod.api.client.scoreboard.DisplaySlot;
import net.labymod.api.client.scoreboard.Scoreboard;
import net.labymod.api.client.scoreboard.ScoreboardObjective;
import net.labymod.api.client.scoreboard.ScoreboardTeam;

/**
 * Liest den aktuellen CityBuild (z. B. "CB5") aus der Scoreboard-Seitenleiste. Nur lesen:
 * es wird nichts gesendet oder angeklickt.
 */
public final class CityBuild {

  private static final Pattern CB_LINE = Pattern.compile(
      "^\\s*(?:cb|citybuild)\\s*-?\\s*(\\d{1,3})\\s*$", Pattern.CASE_INSENSITIVE);
  private static final Pattern FORMATTING = Pattern.compile("§.");

  private static LagerConfig config;
  private static String cached;
  private static long cachedAt;

  private CityBuild() {
  }

  public static void init(LagerConfig configuration) {
    config = configuration;
  }

  public static boolean enabled() {
    return config == null || config.cbTag().get();
  }

  /** Nummer des aktuellen CB als Text ("5") oder null, wenn keiner erkannt wird. */
  public static String current() {
    long now = System.currentTimeMillis();
    if (now - cachedAt < 1000L) {
      return cached;
    }
    cachedAt = now;
    cached = read();
    return cached;
  }

  private static String read() {
    try {
      Scoreboard scoreboard = Laby.labyAPI().minecraft().getScoreboard();
      if (scoreboard == null) {
        return null;
      }
      ScoreboardObjective objective = scoreboard.getObjective(DisplaySlot.SIDEBAR);
      if (objective == null) {
        return null;
      }
      Collection<String> entries = scoreboard.getEntries(objective);
      if (entries == null) {
        return null;
      }
      for (String entry : entries) {
        ScoreboardTeam team = scoreboard.teamByEntry(entry);
        String line = team == null ? entry
            : plain(team.getPrefix()) + entry + plain(team.getSuffix());
        Matcher matcher = CB_LINE.matcher(FORMATTING.matcher(line).replaceAll(""));
        if (matcher.matches()) {
          return String.valueOf(Integer.parseInt(matcher.group(1)));
        }
      }
    } catch (RuntimeException ignored) {
      // Kein Scoreboard oder andere Version: dann eben kein CB
    }
    return null;
  }

  private static String plain(Component component) {
    if (component == null) {
      return "";
    }
    try {
      return PlainTextComponentSerializer.plainText().serialize(component);
    } catch (RuntimeException e) {
      return "";
    }
  }

  /** Farbiges Schild "CB5": eigener CB in der eigenen Farbe, andere in der zweiten Farbe. */
  public static Component badge(String cb) {
    if (cb == null || cb.isBlank() || !enabled()) {
      return Component.empty();
    }
    boolean own = cb.equals(current());
    int rgb = config == null ? (own ? 0xA855F7 : 0x22C55E)
        : (own ? config.cbOwnColor().get() : config.cbOtherColor().get());
    return Component.text("CB" + cb.toUpperCase(Locale.ROOT), TextColor.color(rgb & 0xFFFFFF));
  }
}
