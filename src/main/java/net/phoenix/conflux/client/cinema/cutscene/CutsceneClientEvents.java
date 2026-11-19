package net.phoenix.conflux.client.cinema.cutscene;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.client.cinema.cutscene.background.CutsceneBackgrounds;

@EventBusSubscriber(modid = PhoenixConflux.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CutsceneClientEvents {

    private CutsceneClientEvents() {}

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(CutsceneBackgrounds.PresetLoader.INSTANCE);
    }
}
