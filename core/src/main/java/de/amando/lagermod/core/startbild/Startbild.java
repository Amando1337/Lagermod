package de.amando.lagermod.core.startbild;

import java.io.IOException;
import java.io.InputStream;

/**
 * Farben, Maße und Logo des eigenen Ladebilds "Allingtonia Studios". Es ist am Anfang aus und wird
 * im HUD-Editor (F9) eingeschaltet, siehe {@link StartbildSetting}. Die Mixins dazu liegen je
 * Minecraft-Version in game-runner.
 */
public final class Startbild {

  public static final int BACKGROUND = 0xFF000000;

  /**
   * Minecraft zeichnet das Logo mit einem Viertel von min(0,75 × Breite, Höhe) als Höhe. Unser Bild
   * enthält auch das Leuchten rund um den Namen und ist deshalb größer.
   */
  public static final double LOGO_HEIGHT = 0.4;
  public static final double LOGO_MAX_WIDTH = 0.5625;

  /** Farbe vom Ladebalken: Blau wie die Wasserfälle im Logo (2.18.0). */
  private static final int GREEN = 0x3FC8FF;
  /** Deckkraft des Leuchtens um den Balken, von innen nach außen. */
  private static final int[] GLOW = {90, 48, 24, 10};
  private static final String LOGO = "/assets/kistenlagermod/startbild/logo.png";

  /** Gilt für das geladene Logo, damit Logo, Größe und Farben immer zusammenpassen. */
  private static volatile boolean active;

  private Startbild() {
  }

  public static boolean active() {
    return active;
  }

  /** Beim Laden des Logos aufrufen: liest den Schalter neu. */
  public static boolean refresh() {
    active = StartbildSetting.enabled();
    return active;
  }

  /** Obere Hälfte der Datei ist die linke Hälfte des Logos, untere Hälfte die rechte. */
  public static InputStream openLogo() throws IOException {
    InputStream in = Startbild.class.getResourceAsStream(LOGO);
    if (in == null) {
      throw new IOException("Missing " + LOGO);
    }
    return in;
  }

  /** Ladebalken: halb so breit wie das Fenster, mit grünem Leuchten. */
  public static void drawBar(Fill fill, int windowWidth, int y1, int y2, float progress,
      float opacity) {
    int x1 = windowWidth / 4;
    int x2 = windowWidth - x1;
    for (int i = 0; i < GLOW.length; i++) {
      frame(fill, x1 - i - 1, y1 - i - 1, x2 + i + 1, y2 + i + 1, color(GLOW[i], opacity));
    }
    int green = color(255, opacity);
    frame(fill, x1, y1, x2, y2, green);
    int filled = Math.round((x2 - x1 - 4) * progress);
    fill.fill(x1 + 2, y1 + 2, x1 + 2 + filled, y2 - 2, green);
  }

  private static void frame(Fill fill, int x1, int y1, int x2, int y2, int color) {
    fill.fill(x1, y1, x2, y1 + 1, color);
    fill.fill(x1, y2 - 1, x2, y2, color);
    fill.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
    fill.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
  }

  private static int color(int alpha, float opacity) {
    return Math.round(alpha * opacity) << 24 | GREEN;
  }

  /** Füllt ein Rechteck, wie {@code fill} in Minecraft. */
  @FunctionalInterface
  public interface Fill {

    void fill(int x1, int y1, int x2, int y2, int color);
  }
}
