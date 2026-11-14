package net.phoenix.conflux.common.dimension.sky;

import net.phoenix.conflux.common.dimension.DisciplineKey;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "phoenixconflux", value = Dist.CLIENT)
public class SkyRenderingHook {

    private static String lastDimension = "";
    private static boolean skyManagerInitialized = false;
    private static Level lastLevel = null;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;

        if (level == null) {
            return;
        }

        if (level != lastLevel) {
            SkyManager.getInstance().init(level);
            skyManagerInitialized = true;
            lastLevel = level;
        }

        String currentDimension = DisciplineKey.of(level);
        if (!currentDimension.equals(lastDimension)) {
            lastDimension = currentDimension;
            SkyManager.getInstance().onDimensionChange(currentDimension);
        }

        SkyManager.getInstance().update();
    }

    public static boolean isSkyManagerInitialized() {
        return skyManagerInitialized;
    }

    public static void resetSkyManager() {
        SkyManager.getInstance().cleanup();
        skyManagerInitialized = false;
        lastLevel = null;
        lastDimension = "";
    }
}
