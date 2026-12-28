package de.amando.lagermod.core.data;

import java.util.Objects;

/**
 * Position einer Kiste in der Welt. Wird ab dem Kisten-Scan (Phase 3) gesetzt.
 */
public class ChestLocation {

  private String server;
  private String world;
  private int x;
  private int y;
  private int z;

  public ChestLocation() {
  }

  public ChestLocation(String server, String world, int x, int y, int z) {
    this.server = server;
    this.world = world;
    this.x = x;
    this.y = y;
    this.z = z;
  }

  public boolean sameBlock(ChestLocation other) {
    return other != null && this.x == other.x && this.y == other.y && this.z == other.z
        && Objects.equals(this.server, other.server)
        && Objects.equals(this.world, other.world);
  }

  /** Doppelkisten: Die andere Hälfte liegt direkt daneben. */
  public boolean isNeighbour(ChestLocation other) {
    if (other == null || this.y != other.y
        || !Objects.equals(this.server, other.server)
        || !Objects.equals(this.world, other.world)) {
      return false;
    }
    return Math.abs(this.x - other.x) + Math.abs(this.z - other.z) == 1;
  }

  public double distanceTo(double px, double py, double pz) {
    double dx = this.x + 0.5 - px;
    double dy = this.y + 0.5 - py;
    double dz = this.z + 0.5 - pz;
    return Math.sqrt(dx * dx + dy * dy + dz * dz);
  }

  public String getServer() {
    return this.server;
  }

  public String getWorld() {
    return this.world;
  }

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
