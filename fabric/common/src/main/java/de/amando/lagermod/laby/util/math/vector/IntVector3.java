package de.amando.lagermod.laby.util.math.vector;

/** Drei ganze Zahlen. */
public record IntVector3(int x, int y, int z) {

  public int getX() {
    return this.x;
  }

  public int getY() {
    return this.y;
  }

  public int getZ() {
    return this.z;
  }
}
