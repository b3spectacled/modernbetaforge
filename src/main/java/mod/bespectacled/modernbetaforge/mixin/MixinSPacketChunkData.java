package mod.bespectacled.modernbetaforge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.bespectacled.modernbetaforge.api.world.biome.climate.ClimateSampler;
import mod.bespectacled.modernbetaforge.api.world.biome.source.BiomeSource;
import mod.bespectacled.modernbetaforge.config.ModernBetaConfig;
import mod.bespectacled.modernbetaforge.util.CompressUtil;
import mod.bespectacled.modernbetaforge.util.chunk.ClimateChunk;
import mod.bespectacled.modernbetaforge.world.ModernBetaWorldType;
import mod.bespectacled.modernbetaforge.world.biome.ModernBetaBiomeProvider;
import mod.bespectacled.modernbetaforge.world.chunk.ClimateChunkAccess;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;

@Mixin(SPacketChunkData.class)
public abstract class MixinSPacketChunkData implements ClimateChunkAccess {
    @Unique private ClimateChunk modernbeta_climateChunk;
    @Unique private boolean modernbeta_hasClimate;
    
    @Inject(method = "<init>(Lnet/minecraft/world/chunk/Chunk;I)V", at = @At("TAIL"))
    private void injectSPacketChunkData(Chunk chunk, int changedSectionFilter, CallbackInfo info) {
        if (chunk.getWorld().getWorldType() instanceof ModernBetaWorldType) {
            BiomeProvider biomeProvider = chunk.getWorld().getBiomeProvider();
            
            if (biomeProvider instanceof ModernBetaBiomeProvider) {
                BiomeSource biomeSource = ((ModernBetaBiomeProvider)biomeProvider).getBiomeSource();
                
                if (biomeSource instanceof ClimateSampler) {
                    ClimateSampler climateSampler = (ClimateSampler)biomeSource;
                    
                    this.modernbeta_climateChunk = new ClimateChunk(chunk.x, chunk.z, climateSampler::sample);
                    this.modernbeta_hasClimate = ModernBetaConfig.serverOptions.sendClimateInfo;
                }
            }
        }
    }
    
    @Inject(method = "readPacketData", at = @At("TAIL"))
    private void injectReadPacketData(PacketBuffer buf, CallbackInfo info) {
        this.modernbeta_hasClimate = buf.readBoolean();
        
        if (this.modernbeta_hasClimate) {
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);

            this.modernbeta_climateChunk = CompressUtil.decompress(bytes);
        }
    }
    
    @Inject(method = "writePacketData", at = @At("TAIL"))
    private void injectWritePacketData(PacketBuffer buf, CallbackInfo info) {
        buf.writeBoolean(this.modernbeta_hasClimate);
        
        if (this.modernbeta_hasClimate) {
            byte[] bytes = CompressUtil.compress(this.modernbeta_climateChunk);
            
            buf.writeBytes(bytes);
        }
    }
    
    @Override
    public void setClimateChunk(ClimateChunk climateChunk) {
        this.modernbeta_climateChunk = climateChunk;
    }
    
    @Override
    public ClimateChunk getClimateChunk() {
        return this.modernbeta_climateChunk;
    }
}
