package de.amando.lagermod.laby.client.world.phys.hit;

import net.minecraft.core.BlockPos;

/** Was man gerade anschaut. */
public interface HitResult {

  static HitResult of(net.minecraft.world.phys.HitResult hit) {
    if (hit instanceof net.minecraft.world.phys.BlockHitResult block
        && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
      BlockPos position = block.getBlockPos();
      return new BlockHitResult(position.getX(), position.getY(), position.getZ());
    }
    return null;
  }
}
