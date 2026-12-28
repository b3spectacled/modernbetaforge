package mod.bespectacled.modernbetaforge.network;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.Level;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.TypeAdapter;

import io.netty.buffer.ByteBuf;
import mod.bespectacled.modernbetaforge.ModernBeta;
import mod.bespectacled.modernbetaforge.api.registry.ModernBetaRegistries;
import mod.bespectacled.modernbetaforge.api.world.biome.climate.ClimateSampler;
import mod.bespectacled.modernbetaforge.api.world.biome.climate.SkyClimateSampler;
import mod.bespectacled.modernbetaforge.api.world.biome.source.BiomeSource;
import mod.bespectacled.modernbetaforge.client.color.BetaColorSampler;
import mod.bespectacled.modernbetaforge.config.ModernBetaConfig;
import mod.bespectacled.modernbetaforge.util.CompressUtil;
import mod.bespectacled.modernbetaforge.world.setting.ModernBetaGeneratorSettings;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class WorldInfoMessage implements IMessage {
    public static final WorldInfoMessage EMPTY = new WorldInfoMessage(0L, "");
    
    private static final TypeAdapter<JsonElement> JSON_ADAPTER = new Gson().getAdapter(JsonElement.class);
    
    private long seed;
    private String settings;
    
    public WorldInfoMessage() { }
    
    public WorldInfoMessage(long seed, String settings) {
        this.seed = seed;
        this.settings = settings;
    }
    
    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.seed);
        
        byte[] bytes = CompressUtil.compress(this.settings);
        ModernBeta.log(Level.DEBUG, "Compressed world info size: " + bytes.length);
        buf.writeBytes(bytes);
    }
    
    @Override
    public void fromBytes(ByteBuf buf) {
        this.seed = buf.readLong();
        
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        ModernBeta.log(Level.DEBUG, "Read world info size: " + bytes.length);
        this.settings = CompressUtil.decompress(bytes);
    }
   

    public static class WorldInfoMessageHandler implements IMessageHandler<WorldInfoMessage, IMessage> {
        @Override
        public IMessage onMessage(WorldInfoMessage message, MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(() -> {
                BetaColorSampler.INSTANCE.resetClimateSamplers();
                
                // Assume sendWorldInfo is true, if seed is not the default 0L
                if (message.seed != 0L) {
                    String messageSettings = message.settings;
                    
                    if (isValid(messageSettings)) {
                        ModernBetaGeneratorSettings settings = ModernBetaGeneratorSettings.build(messageSettings);
                        
                        BiomeSource biomeSource = ModernBetaRegistries.BIOME_SOURCE
                            .get(settings.biomeSource)
                            .apply(message.seed, settings);

                        if (biomeSource instanceof ClimateSampler && ModernBetaConfig.visualOptions.useBetaBiomeColors) {
                            BetaColorSampler.INSTANCE.setClimateSampler((ClimateSampler)biomeSource, settings.snowLineOffset);
                        }
                        
                        if (biomeSource instanceof SkyClimateSampler && ModernBetaConfig.visualOptions.useBetaSkyColors) {
                            BetaColorSampler.INSTANCE.setSkyClimateSampler((SkyClimateSampler)biomeSource);
                        }
                    }
                }
            });

            return null;
        }
        
        private static boolean isValid(String json) {
            try {
                JSON_ADAPTER.fromJson(json);
            } catch (Exception e) {
                ModernBeta.log(Level.ERROR, String.format("Generator options string received from sever is not valid JSON!"));
                ModernBeta.log(Level.ERROR, "Error: " + ExceptionUtils.getStackTrace(e));
                return false;
            }
            
            return true;
        }
    }
    
}
