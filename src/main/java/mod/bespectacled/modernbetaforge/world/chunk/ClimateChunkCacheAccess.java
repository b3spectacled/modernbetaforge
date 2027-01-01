package mod.bespectacled.modernbetaforge.world.chunk;

import net.minecraft.util.math.BlockPos;

public interface ClimateChunkCacheAccess {
    int getGrassColor(BlockPos blockPos);
    
    int getFoliageColor(BlockPos blockPos);
    
    int getTallGrassColor(BlockPos blockPos);
}
