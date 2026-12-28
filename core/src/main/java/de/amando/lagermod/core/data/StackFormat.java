package de.amando.lagermod.core.data;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Rechnet Anzahlen in Stacks und Kisten um: 1.240 = 19 Stacks + 24.
 */
public final class StackFormat {

  public static final int STACK = 64;
  /** Eine einfache Kiste hat 27 Plätze. */
  public static final int CHEST_SLOTS = 27;

  private StackFormat() {
  }

  public static String number(int amount) {
    return NumberFormat.getIntegerInstance(Locale.GERMANY).format(amount);
  }

  /** "19 St. + 24", "3 St.", "40". */
  public static String stacks(int amount) {
    int stacks = amount / STACK;
    int rest = amount % STACK;
    if (stacks == 0) {
      return String.valueOf(rest);
    }
    return rest == 0 ? stacks + " St." : stacks + " St. + " + rest;
  }

  /** Wie viele volle Kisten das wären, mit einer Nachkommastelle. */
  public static String chests(int amount) {
    double chests = amount / (double) (STACK * CHEST_SLOTS);
    return String.format(Locale.GERMANY, "%.1f", chests);
  }

  /**
   * Liest "1240", "1.240", "19s", "19s+24", "2k" (Kiste = 27 Stacks).
   *
   * @return die Anzahl, oder -1 bei ungültiger Eingabe
   */
  public static int parse(String input) {
    if (input == null) {
      return -1;
    }
    String text = input.trim().toLowerCase(Locale.ROOT).replace(".", "").replace(" ", "");
    if (text.isEmpty()) {
      return -1;
    }
    long total = 0;
    for (String part : text.split("\\+")) {
      if (part.isEmpty()) {
        return -1;
      }
      int factor = 1;
      char last = part.charAt(part.length() - 1);
      if (last == 's') {
        factor = STACK;
        part = part.substring(0, part.length() - 1);
      } else if (last == 'k') {
        factor = STACK * CHEST_SLOTS;
        part = part.substring(0, part.length() - 1);
      }
      if (part.isEmpty() || !part.chars().allMatch(Character::isDigit) || part.length() > 9) {
        return -1;
      }
      total += Long.parseLong(part) * factor;
      if (total > Integer.MAX_VALUE) {
        return -1;
      }
    }
    return (int) total;
  }
}
