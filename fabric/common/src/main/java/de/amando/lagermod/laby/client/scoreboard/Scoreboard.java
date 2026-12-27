package de.amando.lagermod.laby.client.scoreboard;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;

/** Liest das Scoreboard rechts am Bildschirm. Ändert nichts. */
public record Scoreboard(net.minecraft.world.scores.Scoreboard scoreboard) {

  public ScoreboardObjective getObjective(DisplaySlot slot) {
    Objective objective = this.scoreboard.getDisplayObjective(
        net.minecraft.world.scores.DisplaySlot.SIDEBAR);
    return objective == null ? null : new ScoreboardObjective(objective);
  }

  /** Die Zeilen, wie sie angezeigt werden (Vor- und Nachtext vom Team schon dabei). */
  public Collection<String> getEntries(ScoreboardObjective objective) {
    List<String> lines = new ArrayList<>();
    for (PlayerScoreEntry entry : this.scoreboard.listPlayerScores(objective.objective())) {
      if (!entry.isHidden()) {
        lines.add(PlayerTeam.formatNameForTeam(this.scoreboard.getPlayersTeam(entry.owner()),
            entry.ownerName()).getString());
      }
    }
    return lines;
  }

  /** Immer null: der Text vom Team steckt schon in {@link #getEntries}. */
  public ScoreboardTeam teamByEntry(String entry) {
    return null;
  }
}
