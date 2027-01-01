package mod.bespectacled.modernbetaforge.network;

import io.netty.buffer.ByteBuf;
import mod.bespectacled.modernbetaforge.client.color.BetaColorSampler;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class ClimateInfoMessage implements IMessage {
    public ClimateInfoMessage() { }

    @Override
    public void toBytes(ByteBuf buf) { 
        buf.writeInt(1);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        buf.readInt();
    }
    
    public static class ClimateInfoMessageHandler implements IMessageHandler<ClimateInfoMessage, IMessage> {
        @Override
        public IMessage onMessage(ClimateInfoMessage message, MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(() -> {
                BetaColorSampler.INSTANCE.resetClimateSamplers();
                BetaColorSampler.INSTANCE.setReceiveClimateInfo(true);
            });

            return null;
        }
    }

}
