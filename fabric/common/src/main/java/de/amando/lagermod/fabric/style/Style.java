package de.amando.lagermod.fabric.style;

/** Alle Stil-Werte eines Bausteins. Was in {@code lager.lss} fehlt, behält den Wert von hier. */
public final class Style implements Cloneable {

  /** Ausrichtung. */
  public enum Align {
    START,
    CENTER,
    END
  }

  /** Verteilung nebeneinander: dicht, mit Abstand bis zum Rand, gleich breit. */
  public enum Layout {
    STACK,
    SPREAD,
    FILL
  }

  public Length width = Length.CONTENT;
  public Length height = Length.CONTENT;
  /** null: nicht angegeben. */
  public Length left;
  public Length right;
  public Length top;
  public Length bottom;
  public Align alignX = Align.START;
  public Align alignY = Align.START;
  public float paddingLeft;
  public float paddingRight;
  public float paddingTop;
  public float paddingBottom;
  public Layout layout = Layout.STACK;
  public float space;
  public int background;
  public float radius;
  public int textColor = 0xFFFFFFFF;
  public int placeholderColor = 0xFF8A8A9A;
  public int cursorColor = 0xFFFFFFFF;
  public float fontSize = 1.0F;
  public boolean shadow;
  /** Erhabener Knopf mit dunklem Rand; seine Schriftfarbe ist {@link #raisedTextColor}. */
  public boolean raised;
  public int raisedTextColor = 0xFFEDEEF2;
  public Align textAlignX = Align.START;
  public Align textAlignY = Align.START;

  public Style withTextColor(int color) {
    return this.withText(color, this.fontSize);
  }

  public Style withText(int color, float size) {
    try {
      Style copy = (Style) this.clone();
      copy.textColor = color;
      copy.fontSize = size;
      return copy;
    } catch (CloneNotSupportedException exception) {
      throw new IllegalStateException(exception);
    }
  }

  void set(String property, String value) {
    switch (property) {
      case "width" -> this.width = Length.parse(value);
      case "height" -> this.height = Length.parse(value);
      case "left" -> this.left = Length.parse(value);
      case "right" -> this.right = Length.parse(value);
      case "top" -> this.top = Length.parse(value);
      case "bottom" -> this.bottom = Length.parse(value);
      case "alignment-x" -> this.alignX = align(value);
      case "alignment-y" -> this.alignY = align(value);
      case "padding" -> this.padding(value);
      case "layout" -> this.layout = switch (value) {
        case "spread" -> Layout.SPREAD;
        case "fill" -> Layout.FILL;
        default -> Layout.STACK;
      };
      case "space-between-entries" -> this.space = Float.parseFloat(value);
      case "background-color" -> this.background = color(value);
      case "border-radius" -> this.radius = Float.parseFloat(value);
      case "text-color" -> this.textColor = color(value);
      case "place-holder-color" -> this.placeholderColor = color(value);
      case "cursor-color" -> this.cursorColor = color(value);
      case "font-size" -> this.fontSize = Float.parseFloat(value);
      case "shadow" -> this.shadow = Boolean.parseBoolean(value);
      case "raised" -> this.raised = Boolean.parseBoolean(value);
      case "raised-text-color" -> this.raisedTextColor = color(value);
      case "text-alignment-x" -> this.textAlignX = align(value);
      case "text-alignment-y" -> this.textAlignY = align(value);
      default -> {
        // Der Rest gilt hier immer (box-sizing, stencil, child-align, object-fit …)
      }
    }
  }

  /** Reihenfolge wie in CSS: oben, rechts, unten, links. */
  private void padding(String value) {
    String[] parts = value.split("\\s+");
    this.paddingTop = Float.parseFloat(parts[0]);
    this.paddingRight = parts.length > 1 ? Float.parseFloat(parts[1]) : this.paddingTop;
    this.paddingBottom = parts.length > 2 ? Float.parseFloat(parts[2]) : this.paddingTop;
    this.paddingLeft = parts.length > 3 ? Float.parseFloat(parts[3]) : this.paddingRight;
  }

  private static Align align(String value) {
    return switch (value) {
      case "center" -> Align.CENTER;
      case "right", "bottom" -> Align.END;
      default -> Align.START;
    };
  }

  private static int color(String value) {
    if (value.startsWith("#")) {
      return 0xFF000000 | Integer.parseInt(value.substring(1), 16);
    }
    String[] parts = value.substring(value.indexOf('(') + 1, value.indexOf(')')).split(",");
    int alpha = parts.length > 3 ? Math.round(Float.parseFloat(parts[3].trim()) * 255.0F) : 255;
    return alpha << 24 | Integer.parseInt(parts[0].trim()) << 16
        | Integer.parseInt(parts[1].trim()) << 8 | Integer.parseInt(parts[2].trim());
  }
}
