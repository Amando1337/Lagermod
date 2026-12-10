package de.amando.lagermod.core.data;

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
