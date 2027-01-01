package mod.bespectacled.modernbetaforge.event;

import org.apache.logging.log4j.Level;

import mod.bespectacled.modernbetaforge.ModernBeta;
import mod.bespectacled.modernbetaforge.api.world.biome.climate.ClimateSampler;
import mod.bespectacled.modernbetaforge.api.world.biome.climate.SkyClimateSampler;
import mod.bespectacled.modernbetaforge.api.world.biome.source.BiomeSource;
import mod.bespectacled.modernbetaforge.api.world.chunk.source.ChunkSource;
import mod.bespectacled.modernbetaforge.client.color.BetaColorSampler;
import mod.bespectacled.modernbetaforge.config.ModernBetaConfig;
import mod.bespectacled.modernbetaforge.network.ClimateInfoMessage;
import mod.bespectacled.modernbetaforge.network.CloudHeightMessage;
import mod.bespectacled.modernbetaforge.network.ModernBetaPacketHandler;
import mod.bespectacled.modernbetaforge.network.WorldInfoMessage;
import mod.bespectacled.modernbetaforge.world.ModernBetaWorldType;
import mod.bespectacled.modernbetaforge.world.WorldTypeManager;
import mod.bespectacled.modernbetaforge.world.biome.ModernBetaBiomeProvider;
import mod.bespectacled.modernbetaforge.world.chunk.ModernBetaChunkGenerator;
import mod.bespectacled.modernbetaforge.world.setting.ModernBetaGeneratorSettings;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

public class PlayerEventHandler {
    @SubscribeEvent
    public void onPlayerEventPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        EntityPlayerMP player = (EntityPlayerMP)event.player;
        
        ModernBeta.log(Level.DEBUG, "[PlayerEvent] Firing PlayerLoggedInEvent..");
        ModernBeta.log(Level.DEBUG, "[PlayerEvent] Is single player: " + player.server.isSinglePlayer());
        this.sendMessages(player);
    }
    
    @SubscribeEvent
    public void onPlayerEventPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        ModernBeta.log(Level.DEBUG, "[PlayerEvent] Firing PlayerChangedDimensionEvent..");
        this.sendMessages((EntityPlayerMP)event.player);
    }
    
    private void sendMessages(EntityPlayerMP player) {
        boolean isSinglePlayer = player.server.isSinglePlayer();
        WorldServer worldServer = player.getServerWorld();
        BiomeProvider biomeProvider = worldServer.getBiomeProvider();
        IChunkGenerator chunkGenerator = worldServer.getChunkProvider().chunkGenerator;
        
        if (!(worldServer.getWorldType() instanceof ModernBetaWorldType)) {
            ModernBeta.log(Level.DEBUG, "[PlayerEvent] Not a Modern Beta world..");
            return;
        }
        
        if (!isSinglePlayer) {
            // Send world info
            if (biomeProvider instanceof ModernBetaBiomeProvider) {
                if (ModernBetaConfig.serverOptions.sendClimateInfo) {
                    ModernBetaPacketHandler.INSTANCE.sendTo(new ClimateInfoMessage(), player);
                    
                } else if (ModernBetaConfig.serverOptions.sendWorldInfo) {
                    String generatorOptions = worldServer.getWorldInfo().getGeneratorOptions();
                    
                    // Sanitize generator options string and check string length
                    generatorOptions = ModernBetaGeneratorSettings.Factory.jsonToFactory(generatorOptions).toString();
                    generatorOptions = generatorOptions.length() < ModernBetaGeneratorSettings.MAX_PRESET_LENGTH ? generatorOptions : "";
                    
                    ModernBetaPacketHandler.INSTANCE.sendTo(new WorldInfoMessage(worldServer.getSeed(), generatorOptions), player);
                }
            }
            
            // Send cloud height
            if (chunkGenerator instanceof ModernBetaChunkGenerator && ModernBetaConfig.serverOptions.sendCloudHeight) {
                ChunkSource chunkSource = ((ModernBetaChunkGenerator)chunkGenerator).getChunkSource();
                ModernBetaPacketHandler.INSTANCE.sendTo(new CloudHeightMessage(chunkSource.getCloudHeight()), player);
            }
            
        } else {
            // Handle SP world info
            if (biomeProvider instanceof ModernBetaBiomeProvider) {
                ModernBetaGeneratorSettings settings = ModernBetaGeneratorSettings.buildOrGet(worldServer);
                BiomeSource biomeSource = ((ModernBetaBiomeProvider)worldServer.getBiomeProvider()).getBiomeSource();
                BetaColorSampler.INSTANCE.resetClimateSamplers();

                if (biomeSource instanceof ClimateSampler && ModernBetaConfig.visualOptions.useBetaBiomeColors) {
                    BetaColorSampler.INSTANCE.setClimateSampler((ClimateSampler)biomeSource, settings.snowLineOffset);
                }
                
                if (biomeSource instanceof SkyClimateSampler && ModernBetaConfig.visualOptions.useBetaSkyColors) {
                    BetaColorSampler.INSTANCE.setSkyClimateSampler((SkyClimateSampler)biomeSource);
                }
            }
            
            // Handle SP cloud height
            if (chunkGenerator instanceof ModernBetaChunkGenerator) {
                ChunkSource chunkSource = ((ModernBetaChunkGenerator)chunkGenerator).getChunkSource();
                WorldTypeManager.INSTANCE.setCloudHeight(chunkSource.getCloudHeight());
            }
        }
    }
}
