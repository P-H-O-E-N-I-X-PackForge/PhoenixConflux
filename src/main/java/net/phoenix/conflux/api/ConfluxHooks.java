package net.phoenix.conflux.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.phoenix.conflux.common.research.ResearchTeamHelper;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Outbound hooks other mods plug into. Conflux fires trigger ids through {@link #sink}; a mod that wants them
 * (Phoenix Chronicles through PhoenixCore) sets the sink once at startup. With no sink nothing happens.
 */
public final class ConfluxHooks {

    public static final String CONFLUX_DISCIPLINE_CHOSEN = "phoenixconflux:discipline_chosen";
    public static final String CONFLUX_RESEARCH = "phoenixconflux:research";
    public static final String CONFLUX_FLAG = "phoenixconflux:flag";

    public interface TriggerSink {

        void fire(ServerPlayer player, String id, @Nullable CompoundTag data);
    }

    @Nullable
    public static volatile TriggerSink sink;

    /** Called when a research terminal is placed, so a map mod can pin it. */
    @Nullable
    public static volatile TerminalListener terminalListener;

    public interface TerminalListener {

        void placed(net.minecraft.server.level.ServerLevel level, UUID team, net.minecraft.core.BlockPos pos);
    }

    public static void terminalPlaced(net.minecraft.server.level.ServerLevel level, UUID team,
                                      net.minecraft.core.BlockPos pos) {
        var l = terminalListener;
        if (l != null) l.placed(level, team, pos);
    }

    /** Lets another mod lock a Panoptic Engine (for example a rebirth network). Allowed by default. */
    @Nullable
    public static volatile java.util.function.Function<com.gregtechceu.gtceu.api.machine.MetaMachine, String> panopticDenialText;

    public static boolean panopticAllows(com.gregtechceu.gtceu.api.machine.MetaMachine machine) {
        return true;
    }

    public static String panopticDenial(com.gregtechceu.gtceu.api.machine.MetaMachine machine) {
        var f = panopticDenialText;
        return f == null ? "" : f.apply(machine);
    }

    /** Resolves the crystal rose block for a material; another mod supplies it. */
    @Nullable
    public static volatile java.util.function.Function<com.gregtechceu.gtceu.api.data.chemical.material.Material, net.minecraft.world.level.block.Block> roseResolver;

    public static net.minecraft.world.level.block.Block roseBlock(
                                                                  com.gregtechceu.gtceu.api.data.chemical.material.Material material) {
        var f = roseResolver;
        var b = f == null ? null : f.apply(material);
        return b == null ? net.minecraft.world.level.block.Blocks.POPPY : b;
    }

    /** What a reborn player is handed in the epilogue; another mod supplies it. */
    @Nullable
    public static volatile java.util.function.Supplier<net.minecraft.world.item.ItemStack> giftSupplier;

    public static net.minecraft.world.item.ItemStack epilogueGift() {
        var supplier = giftSupplier;
        var stack = supplier == null ? null : supplier.get();
        return stack == null ? net.minecraft.world.item.ItemStack.EMPTY : stack;
    }

    private ConfluxHooks() {}

    public static boolean present() {
        return sink != null;
    }

    public static void fire(@Nullable Player player, String id, @Nullable CompoundTag data) {
        var s = sink;
        if (s != null && player instanceof ServerPlayer sp) s.fire(sp, id, data);
    }

    public static void fire(@Nullable MinecraftServer server, @Nullable UUID player, String id,
                            @Nullable CompoundTag data) {
        if (server == null || player == null) return;
        fire(server.getPlayerList().getPlayer(player), id, data);
    }

    public static void fireTeam(MinecraftServer server, UUID team, String id, @Nullable CompoundTag data) {
        if (sink == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (team.equals(ResearchTeamHelper.getTeamId(player))) fire(player, id, data);
        }
    }

    public static CompoundTag data(String key, String value) {
        CompoundTag tag = new CompoundTag();
        tag.putString(key, value);
        return tag;
    }
}
