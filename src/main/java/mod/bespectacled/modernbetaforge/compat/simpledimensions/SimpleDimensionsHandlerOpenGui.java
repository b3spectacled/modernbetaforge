package mod.bespectacled.modernbetaforge.compat.simpledimensions;

import lumien.simpledimensions.network.handler.HandlerOpenGui;
import lumien.simpledimensions.network.messages.MessageOpenGui;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class SimpleDimensionsHandlerOpenGui extends HandlerOpenGui {
    @Override
    @SideOnly(Side.CLIENT)
    public IMessage onMessage(MessageOpenGui message, MessageContext ctx) {
        int id = message.getGuiID();
        
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                if (id == 0) {
                    Minecraft.getMinecraft().displayGuiScreen(new SimpleDimensionsGuiCreateDimension(Minecraft.getMinecraft().ingameGUI));
                }
            }
        });
        
        return null;
    }
}
