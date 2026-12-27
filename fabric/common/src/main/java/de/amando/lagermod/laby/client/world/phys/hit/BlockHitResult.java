package de.amando.lagermod.laby.client.world.phys.hit;

import de.amando.lagermod.laby.util.math.vector.IntVector3;

/** Man schaut einen Block an. */
public record BlockHitResult(int x, int y, int z) implements HitResult {

  public IntVector3 getBlockPosition() {
    return new IntVector3(this.x, this.y, this.z);
  }
}
