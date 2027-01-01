package mod.bespectacled.modernbetaforge.world.chunk;

import mod.bespectacled.modernbetaforge.util.chunk.ClimateChunk;

public interface ClimateChunkAccess {
    void setClimateChunk(ClimateChunk climateChunk);
    
    ClimateChunk getClimateChunk();
}
