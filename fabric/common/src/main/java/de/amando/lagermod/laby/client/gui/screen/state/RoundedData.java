package de.amando.lagermod.laby.client.gui.screen.state;

/** Runde Ecken und Rahmen eines Rechtecks. */
public record RoundedData(float radius, float borderThickness, int borderColor) {

  public static Builder builder() {
    return new Builder();
  }

  /** Baut ein {@link RoundedData}. */
  public static final class Builder {

    private float radius;
    private float borderThickness;
    private int borderColor;

    public Builder setRadius(float radius) {
      this.radius = radius;
      return this;
    }

    public Builder setBorderThickness(float thickness) {
      this.borderThickness = thickness;
      return this;
    }

    public Builder setBorderColor(int color) {
      this.borderColor = color;
      return this;
    }

    public RoundedData build() {
      return new RoundedData(this.radius, this.borderThickness, this.borderColor);
    }
  }
}
