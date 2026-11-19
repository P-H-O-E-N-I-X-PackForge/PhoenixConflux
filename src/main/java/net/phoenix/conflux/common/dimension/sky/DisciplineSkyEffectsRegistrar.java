package net.phoenix.conflux.common.dimension.sky;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.phoenix.conflux.PhoenixConflux;

@EventBusSubscriber(modid = "phoenixconflux", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DisciplineSkyEffectsRegistrar {

    @SubscribeEvent
    public static void onRegisterDimensionSpecialEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(PhoenixConflux.id("discipline"), new DisciplineSkyEffects());
        event.register(PhoenixConflux.id("ethereal_spawn"), new EtherealSpawnSkyEffects());
    }
}
