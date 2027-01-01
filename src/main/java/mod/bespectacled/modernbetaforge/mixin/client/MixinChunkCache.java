package mod.bespectacled.modernbetaforge.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import mod.bespectacled.modernbetaforge.api.world.biome.climate.Clime;
import mod.bespectacled.modernbetaforge.client.color.BetaColorSampler;
import mod.bespectacled.modernbetaforge.client.color.BetaColorSampler.Colorizer;
import mod.bespectacled.modernbetaforge.util.chunk.ClimateChunk;
import mod.bespectacled.modernbetaforge.world.chunk.ClimateChunkAccess;
import mod.bespectacled.modernbetaforge.world.chunk.ClimateChunkCacheAccess;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.ColorizerFoliage;
import net.minecraft.world.ColorizerGrass;
import net.minecraft.world.chunk.Chunk;

@Mixin(ChunkCache.class)
public abstract class MixinChunkCache implements ClimateChunkCacheAccess {
    @Shadow private int chunkX;
    @Shadow private int chunkZ;
    @Shadow private Chunk[][] chunkArray;
    
    @Override
    public int getGrassColor(BlockPos blockPos) {
        return this.getBiomeColor(blockPos, ColorizerGrass::getGrassColor, Biomes.PLAINS.getGrassColorAtPos(blockPos));
    }
    
    @Override
    public int getFoliageColor(BlockPos blockPos) {
        return this.getBiomeColor(blockPos, ColorizerFoliage::getFoliageColor, Biomes.PLAINS.getFoliageColorAtPos(blockPos));
    }
    
    @Override
    public int getTallGrassColor(BlockPos blockPos) {
        int fallback = this.getGrassColor(blockPos);
        
        int x = blockPos.getX();
        int y = blockPos.getY();
        int z = blockPos.getZ();

        long shift = x * 0x2fc20f + z * 0x5d8875 + y;
        shift = shift * shift * 0x285b825L + shift * 11L;
        x = (int) ((long) x + (shift >> 14 & 31L));
        y = (int) ((long) y + (shift >> 19 & 31L));
        z = (int) ((long) z + (shift >> 24 & 31L));
        
        int i = (x >> 4) - this.chunkX;
        int j = (z >> 4) - this.chunkZ;
        
        if (!this.withinBounds(i, j)) {
            i = (blockPos.getX() >> 4) - this.chunkX;
            j = (blockPos.getZ() >> 4) - this.chunkZ;

            if (!this.withinBounds(i, j)) {
                return fallback;
            }
            
            x = blockPos.getX();
            z = blockPos.getZ();
        }
        
        Chunk chunk = this.chunkArray[i][j];
        if (chunk != null && chunk instanceof ClimateChunkAccess) {
            ClimateChunkAccess chunkAccess = (ClimateChunkAccess)chunk;
            ClimateChunk climateChunk = chunkAccess.getClimateChunk();
            
            if (climateChunk != null) {
                Clime clime = chunkAccess.getClimateChunk().sample(x, z);
                
                if (BetaColorSampler.INSTANCE.canSampleBiomeColor()) {
                    return BetaColorSampler.getBiomeColor(clime, y, 64, ColorizerGrass::getGrassColor);
                }
            }
        }
        
        return fallback;
    }
    
    @Shadow
    public abstract boolean withinBounds(int x, int z);
    
    @Unique
    private int getBiomeColor(BlockPos blockPos, Colorizer colorizer, int fallback) {
        int i = (blockPos.getX() >> 4) - this.chunkX;
        int j = (blockPos.getZ() >> 4) - this.chunkZ;
        
        if (!this.withinBounds(i, j)) {
            return fallback;
        }
        
        Chunk chunk = this.chunkArray[i][j];
        if (chunk instanceof ClimateChunkAccess) {
            ClimateChunkAccess chunkAccess = (ClimateChunkAccess)chunk;
            int x = blockPos.getX();
            int y = blockPos.getY();
            int z = blockPos.getZ();
            
            Clime clime = chunkAccess.getClimateChunk().sample(x, z);
            
            if (BetaColorSampler.INSTANCE.canSampleBiomeColor()) {
                return BetaColorSampler.getBiomeColor(clime, y, 64, colorizer);
            }
        }
        
        return fallback;
    }
}
