package net.phoenix.conflux.datagen;

import com.gregtechceu.gtceu.api.registry.registrate.builder.SoundEntryBuilder;

import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.phoenix.conflux.PhoenixConflux;

@EventBusSubscriber(modid = PhoenixConflux.MOD_ID)
public class ConfluxDataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        PackOutput packOutput = event.getGenerator().getPackOutput();
        if (event.includeClient()) {
            event.getGenerator().addProvider(true,
                    new SoundEntryBuilder.SoundEntryProvider(packOutput, PhoenixConflux.MOD_ID));
        }
    }
}
