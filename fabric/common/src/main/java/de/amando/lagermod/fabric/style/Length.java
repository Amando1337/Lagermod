package de.amando.lagermod.fabric.style;

/** Eine Länge in Pixeln, in Prozent oder so groß wie der Inhalt. */
public record Length(float value, Unit unit) {

  /** Art der Länge. */
  public enum Unit {
    PIXELS,
    PERCENT,
    CONTENT
  }

  public static final Length CONTENT = new Length(0.0F, Unit.CONTENT);

  static Length parse(String text) {
    if (text.equals("fit-content")) {
      return CONTENT;
    }
    return text.endsWith("%")
        ? new Length(Float.parseFloat(text.substring(0, text.length() - 1)) / 100.0F, Unit.PERCENT)
        : new Length(Float.parseFloat(text), Unit.PIXELS);
  }

  public boolean isFixed() {
    return this.unit != Unit.CONTENT;
  }

  public boolean isPixels() {
    return this.unit == Unit.PIXELS;
  }

  public boolean isPercent() {
    return this.unit == Unit.PERCENT;
  }

  public float of(float available) {
    return this.unit == Unit.PERCENT ? this.value * available : this.value;
  }
}
