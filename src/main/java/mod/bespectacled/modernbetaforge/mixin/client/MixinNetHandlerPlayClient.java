package mod.bespectacled.modernbetaforge.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.bespectacled.modernbetaforge.util.chunk.ClimateChunk;
import mod.bespectacled.modernbetaforge.world.chunk.ClimateChunkAccess;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.world.chunk.Chunk;

@Mixin(NetHandlerPlayClient.class)
public abstract class MixinNetHandlerPlayClient {
    @Shadow private WorldClient world;
    
    @Inject(method = "handleChunkData", at = @At("TAIL"))
    private void injectHandleChunkData(SPacketChunkData packet, CallbackInfo info) {
        if (packet instanceof ClimateChunkAccess) {
            ClimateChunkAccess chunkAccess = (ClimateChunkAccess)packet;
            Chunk chunk = this.world.getChunk(packet.getChunkX(), packet.getChunkZ());
            
            ClimateChunk climateChunk = chunkAccess.getClimateChunk();
            
            if (climateChunk != null) {
                ((ClimateChunkAccess)chunk).setClimateChunk(climateChunk);
            }
        }
    }
}
