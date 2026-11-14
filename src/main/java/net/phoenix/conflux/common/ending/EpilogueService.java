package net.phoenix.conflux.common.ending;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.api.ConfluxHooks;
import net.phoenix.conflux.common.research.ResearchTeamHelper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Takes a reborn player to the hall of their ending, once the reborn animatic has played. */
@EventBusSubscriber(modid = PhoenixConflux.MOD_ID)
public final class EpilogueService {

    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(PhoenixConflux.MOD_ID, "epilogue"));

    private record Pending(UUID player, int[] ticksLeft, Ending ending) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    private EpilogueService() {}

    /** The ending of a player's team. */
    public static Ending endingOf(ServerPlayer player) {
        return Endings.resolve(player.serverLevel(), ResearchTeamHelper.getTeamId(player));
    }

    /** Send the player to their hall after {@code delayTicks}, long enough for the animatic. */
    public static void scheduleArrival(ServerPlayer player, int delayTicks) {
        scheduleArrival(player, delayTicks, null);
    }

    /** As above, but for a chosen ending instead of the player's own. For testing. */
    public static void scheduleArrival(ServerPlayer player, int delayTicks, Ending ending) {
        PENDING.removeIf(p -> p.player().equals(player.getUUID()));
        PENDING.add(new Pending(player.getUUID(), new int[] { delayTicks }, ending));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        MinecraftServer server = event.getServer();
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending pending = it.next();
            if (--pending.ticksLeft()[0] > 0) continue;
            it.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(pending.player());
            if (player != null) arrive(player, pending.ending());
        }
    }

    /** Build the hall if it is not there and put the player in it. */
    public static void arrive(ServerPlayer player) {
        arrive(player, null);
    }

    /** Build the hall of a chosen ending (or the player's own, if null) and put the player in it. */
    public static void arrive(ServerPlayer player, Ending chosen) {
        MinecraftServer server = player.getServer();
        ServerLevel hallLevel = server == null ? null : server.getLevel(DIMENSION);
        if (hallLevel == null) {
            player.displayClientMessage(Component.literal("§cThere is nowhere to go. The epilogue dimension is missing."),
                    false);
            return;
        }
        Ending ending = chosen != null ? chosen : endingOf(player);
        Endings.Text text = Endings.text(server, ending);
        ItemStack gift = ConfluxHooks.epilogueGift();
        EpilogueHall.ensure(hallLevel, ending, text.eulogy(), text.title(), gift);
        BlockPos spawn = EpilogueHall.spawn(ending);
        player.teleportTo(hallLevel, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 180f, 0f);
        if (!gift.isEmpty() && !hasGift(player, gift)) player.getInventory().add(gift.copy());
    }

    private static boolean hasGift(ServerPlayer player, ItemStack gift) {
        for (ItemStack stack : player.getInventory().items) {
            if (ItemStack.isSameItem(stack, gift)) return true;
        }
        return false;
    }

    /** Send a player home from the epilogue: to their respawn point, or the world spawn. */
    public static void leave(ServerPlayer player) {
        if (!player.level().dimension().equals(DIMENSION)) return;
        ServerLevel target = player.server.getLevel(player.getRespawnDimension());
        BlockPos pos = player.getRespawnPosition();
        if (target == null || pos == null) {
            target = player.server.overworld();
            pos = target.getSharedSpawnPos();
        }
        player.teleportTo(target, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, player.getYRot(), 0f);
    }
}
