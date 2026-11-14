package net.phoenix.conflux.common.dimension.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.phoenix.conflux.common.dimension.EtherealSpawnDimension;

@EventBusSubscriber(modid = "phoenixconflux", value = Dist.CLIENT)
public class EtherealSpawnClientEvents {

    private static boolean pickerShown = false;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !isInEtherealSpawn(mc)) {
            pickerShown = false;
            return;
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        pickerShown = false;
    }

    private static boolean isInEtherealSpawn(Minecraft mc) {
        return mc.level != null && mc.level.dimension().equals(EtherealSpawnDimension.DIMENSION_KEY);
    }

    public static void resetPickerShown() {
        pickerShown = false;
    }
}
