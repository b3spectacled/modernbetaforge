package mod.bespectacled.modernbetaforge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import mod.bespectacled.modernbetaforge.util.chunk.ClimateChunk;
import mod.bespectacled.modernbetaforge.world.chunk.ClimateChunkAccess;
import net.minecraft.world.chunk.Chunk;

@Mixin(Chunk.class)
public abstract class MixinChunk implements ClimateChunkAccess {
    @Unique private ClimateChunk modernbeta_climateChunk;
    
    @Override
    public void setClimateChunk(ClimateChunk climateChunk) {
        this.modernbeta_climateChunk = climateChunk;
    }
    
    @Override
    public ClimateChunk getClimateChunk() {
        return this.modernbeta_climateChunk;
    }
}
