package net.phoenix.conflux.tools;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Tells {@link ChunkyGuard} the game's frame rate, once a second, for when the server is the player's own. */
@EventBusSubscriber(modid = "phoenixconflux", value = Dist.CLIENT)
public final class ChunkyClientHook {

    private static int ticks = 0;

    private ChunkyClientHook() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (++ticks % 20 != 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null && mc.level != null) ChunkyGuard.reportClientFps(mc.getFps());
        else ChunkyGuard.reportClientFps(-1);
    }
}
