package mod.bespectacled.modernbetaforge.compat.simpledimensions;

import lumien.simpledimensions.network.PacketHandler;
import lumien.simpledimensions.network.messages.MessageOpenGui;
import mod.bespectacled.modernbetaforge.compat.Compat;
import net.minecraftforge.fml.relauncher.Side;

public class CompatSimpleDimensions implements Compat {
    public static final String MOD_ID = "simpledimensions";

    @Override
    public void load() {
        // Replace GUI handler with custom one with functioning customization screen
        PacketHandler.INSTANCE.registerMessage(SimpleDimensionsHandlerOpenGui.class, MessageOpenGui.class, 1, Side.CLIENT);
    }

    @Override
    public String getModId() {
        return MOD_ID;
    }
}
