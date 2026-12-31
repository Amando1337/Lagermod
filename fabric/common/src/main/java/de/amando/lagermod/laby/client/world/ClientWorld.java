package de.amando.lagermod.laby.client.world;

import de.amando.lagermod.laby.client.resources.ResourceLocation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

/** Die Welt, nur lesen. */
public record ClientWorld(ClientLevel level) {

  public ResourceLocation dimension() {
    return ResourceLocation.of(this.level.dimension().identifier());
  }

  public State getBlockState(int x, int y, int z) {
    return new State(this.level.getBlockState(new BlockPos(x, y, z)));
  }

  /** Ein Block in der Welt. */
  public record State(BlockState state) {

    public Block block() {
      return new Block(this.state.getBlock());
    }
  }

  /** Eine Block-Art. */
  public record Block(net.minecraft.world.level.block.Block block) {

    public ResourceLocation id() {
      return ResourceLocation.of(BuiltInRegistries.BLOCK.getKey(this.block));
    }
  }
}
