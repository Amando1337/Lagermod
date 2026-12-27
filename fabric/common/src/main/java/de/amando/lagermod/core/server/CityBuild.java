package de.amando.lagermod.core.server;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Liest den aktuellen CityBuild (z. B. "CB5") aus der Scoreboard-Seitenleiste. Nur lesen:
 * es wird nichts gesendet oder angeklickt.
 */
public final class CityBuild {

  private static final Pattern CB_LINE = Pattern.compile(
      "^\\s*(?:cb|citybuild)\\s*-?\\s*(\\d{1,3})\\s*$", Pattern.CASE_INSENSITIVE);
  private static final Pattern FORMATTING = Pattern.compile("§.");

  private static String cached;
  private static long cachedAt;

  private CityBuild() {
  }

  /** Nummer des aktuellen CB als Text ("5") oder null, wenn keiner erkannt wird. */
  public static String current() {
    long now = System.currentTimeMillis();
    if (now - cachedAt >= 1000L) {
      cachedAt = now;
      cached = read();
    }
    return cached;
  }

  private static String read() {
    ClientLevel level = Minecraft.getInstance().level;
    if (level == null) {
      return null;
    }
    Scoreboard scoreboard = level.getScoreboard();
    Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
    if (objective == null) {
      return null;
    }
    for (PlayerScoreEntry entry : scoreboard.listPlayerScores(objective)) {
      String line = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()),
          entry.ownerName()).getString();
      Matcher matcher = CB_LINE.matcher(FORMATTING.matcher(line).replaceAll(""));
      if (matcher.matches()) {
        return String.valueOf(Integer.parseInt(matcher.group(1)));
      }
    }
    return null;
  }
}
