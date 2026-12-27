package de.amando.lagermod.laby.util.math.position;

/** Eine Stelle in der Welt. */
public record Position(double x, double y, double z) {

  public double getX() {
    return this.x;
  }

  public double getY() {
    return this.y;
  }

  public double getZ() {
    return this.z;
  }
}
