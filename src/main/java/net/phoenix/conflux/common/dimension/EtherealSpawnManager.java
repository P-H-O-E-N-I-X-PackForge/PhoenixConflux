package net.phoenix.conflux.common.dimension;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

@EventBusSubscriber(modid = "phoenixconflux")
public class EtherealSpawnManager {

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        initializeEtherealSpawnDimension(server);
    }

    @SubscribeEvent
    public static void onServerStarted(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        ServerLevel etherealDim = event.getServer().getLevel(EtherealSpawnDimension.DIMENSION_KEY);
        if (etherealDim != null) EtherealSpawnDecor.ensure(etherealDim);
    }

    public static void initializeEtherealSpawnDimension(MinecraftServer server) {
        ServerLevel etherealDim = server.getLevel(EtherealSpawnDimension.DIMENSION_KEY);

        if (etherealDim == null) {

            System.out.println("[PhoenixCore] Ethereal spawn dimension not found. " +
                    "Ensure datapacks/dimension.json defines: " + EtherealSpawnDimension.DIMENSION_KEY);
            return;
        }

        etherealDim.setSpawnSettings(true, true);
        System.out.println("[PhoenixCore] Ethereal spawn dimension initialized at " +
                EtherealSpawnDimension.DIMENSION_KEY);
    }

    public static ServerLevel getOrCreateEtherealDimension(MinecraftServer server) {
        ServerLevel etherealDim = server.getLevel(EtherealSpawnDimension.DIMENSION_KEY);
        if (etherealDim != null) {
            return etherealDim;
        }

        return server.overworld();
    }

    public static void teleportToEtherealSpawn(net.minecraft.server.level.ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        ServerLevel etherealDim = getOrCreateEtherealDimension(server);
        // a few blocks north of the chest, looking south at it, with the choosing screen beyond
        player.teleportTo(etherealDim, 0.5, 65, -3.5, 0, 0);
    }
}
