package mod.bespectacled.modernbetaforge.event;

import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ChunkWatchEventHandler {
    @SubscribeEvent
    public void onChunkWatchEventWatch(ChunkWatchEvent.Watch event) { }

    @SubscribeEvent
    public void onChunkWatchEvenUnWatch(ChunkWatchEvent.UnWatch event) { }
}
