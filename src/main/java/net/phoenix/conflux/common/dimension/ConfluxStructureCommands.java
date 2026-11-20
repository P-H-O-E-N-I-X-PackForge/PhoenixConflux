package net.phoenix.conflux.common.dimension;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.common.structure.DecorKind;
import net.phoenix.conflux.common.structure.DecorPiece;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.datafixers.util.Pair;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code /conflux structure locate <id>} finds the nearest one of a structure of the discipline worlds, and
 * {@code /conflux structure place <id> [pos] [seed]} builds one by hand, where the player stands or at a position. The
 * ids are those in the list the command suggests: the discipline structures, {@code landmark_<theme>},
 * {@code camp_<theme>} and {@code gianttree_<theme>}.
 */
@EventBusSubscriber(modid = "phoenixconflux")
public class ConfluxStructureCommands {

    private static final String[] THEMES = { "phoenix", "sculk", "void", "sealed_a", "sealed_b" };
    private static final int LOCATE_RADIUS_CHUNKS = 150;

    private record Entry(String id, String structureName, DecorKind kind, String theme) {}

    private static List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        for (DecorKind kind : DecorKind.values()) {
            if (kind.theme() != null) {
                list.add(new Entry(kind.id, "conflux_" + kind.id, kind, kind.theme()));
            }
        }
        for (String theme : THEMES) {
            list.add(new Entry("landmark_" + theme, "conflux_landmark_" + theme, DecorKind.LANDMARK, theme));
            list.add(new Entry("camp_" + theme, "conflux_camp_" + theme, DecorKind.MERCHANT_CAMP, theme));
            list.add(new Entry("gate_" + theme, "conflux_gate_" + theme, DecorKind.CONVERGENCE_GATE, theme));
            list.add(new Entry("gianttree_" + theme, "conflux_giant_tree_" + theme, null, theme));
        }
        return list;
    }

    private static Entry byId(String id) {
        for (Entry entry : entries()) if (entry.id().equals(id)) return entry;
        return null;
    }

    @SubscribeEvent
    public static void onCommandsRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var ids = (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>) (ctx, builder) -> SharedSuggestionProvider
                .suggest(entries().stream().map(Entry::id), builder);
        dispatcher.register(Commands.literal("conflux").then(Commands.literal("structure")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("locate")
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(ids)
                                .executes(ctx -> locate(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("place")
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(ids)
                                .executes(ctx -> place(ctx.getSource(), StringArgumentType.getString(ctx, "id"), null,
                                        null))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> place(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id"),
                                                BlockPosArgument.getBlockPos(ctx, "pos"), null))
                                        .then(Commands.argument("seed", LongArgumentType.longArg())
                                                .executes(ctx -> place(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        BlockPosArgument.getBlockPos(ctx, "pos"),
                                                        LongArgumentType.getLong(ctx, "seed")))))))
                .then(Commands.literal("list").executes(ctx -> {
                    StringBuilder sb = new StringBuilder();
                    for (Entry entry : entries()) sb.append(sb.isEmpty() ? "" : ", ").append(entry.id());
                    ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    return Command.SINGLE_SUCCESS;
                }))));
    }

    private static int locate(CommandSourceStack source, String id) {
        Entry entry = byId(id);
        if (entry == null) {
            source.sendFailure(Component.literal("Unknown structure '" + id + "'. /conflux structure list shows them."));
            return 0;
        }
        ServerLevel level = source.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Optional<Holder.Reference<Structure>> holder = registry
                .getHolder(ResourceKey.create(Registries.STRUCTURE, PhoenixConflux.id(entry.structureName())));
        if (holder.isEmpty()) {
            source.sendFailure(Component.literal("The data for " + id + " is not loaded."));
            return 0;
        }
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                HolderSet.direct(holder.get()), BlockPos.containing(source.getPosition()), LOCATE_RADIUS_CHUNKS,
                false);
        if (found == null) {
            source.sendFailure(Component.literal("No " + id + " within " + LOCATE_RADIUS_CHUNKS +
                    " chunks. They only generate in the discipline worlds, and " + entry.theme() + " ones in " +
                    entry.theme() + "."));
            return 0;
        }
        BlockPos at = found.getFirst();
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ());
        Component teleport = Component.literal("[teleport]").withStyle(style -> style.withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                        "/tp @s " + at.getX() + " " + (y + 2) + " " + at.getZ())));
        source.sendSuccess(() -> Component.literal("The nearest " + id + " is at " + at.getX() + ", " + at.getZ() +
                " ").append(teleport), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int place(CommandSourceStack source, String id, BlockPos at, Long seedArg) {
        Entry entry = byId(id);
        if (entry == null) {
            source.sendFailure(Component.literal("Unknown structure '" + id + "'. /conflux structure list shows them."));
            return 0;
        }
        if (entry.kind() == null) {
            return ConfluxTreeCommands.place(source, entry.theme(), null, at, seedArg);
        }
        ServerLevel level = source.getLevel();
        BlockPos origin = at != null ? at : ConfluxTreeCommands.groundBelow(level,
                BlockPos.containing(source.getPosition()));
        DecorKind kind = entry.kind();
        if (origin.getY() - kind.down < level.getMinBuildHeight() + 2 ||
                origin.getY() + kind.up > level.getMaxBuildHeight() - 2) {
            source.sendFailure(Component.literal("There is not enough room above and below that spot."));
            return 0;
        }
        long seed = seedArg != null ? seedArg : level.getRandom().nextLong();
        DecorPiece.place(level, kind, entry.theme(), origin, seed);
        source.sendSuccess(() -> Component.literal("Built " + id + " at " + origin.toShortString() + " (seed " +
                seed + ")."), true);
        return Command.SINGLE_SUCCESS;
    }
}
