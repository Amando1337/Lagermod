package de.amando.lagermod.laby.client.scoreboard;

import de.amando.lagermod.laby.client.component.Component;

/** Farbe und Zusatztext eines Eintrags. */
public interface ScoreboardTeam {

  Component getPrefix();

  Component getSuffix();
}
