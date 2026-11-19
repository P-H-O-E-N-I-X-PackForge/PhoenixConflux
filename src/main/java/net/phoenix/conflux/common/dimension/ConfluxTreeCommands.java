package net.phoenix.conflux.common.dimension;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.phoenix.conflux.common.structure.GiantTreePiece;
import net.phoenix.conflux.common.structure.GiantTreeShape;
import net.phoenix.conflux.common.structure.GiantTreeVoxels;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import java.util.Arrays;
import java.util.stream.Stream;

/**
 * {@code /conflux tree <type> [pos] [height]} places an ordinary tree of a discipline world, to see the variation.
 * {@code /conflux gianttree <theme> [archetype] [pos] [seed]}: places one of the giant trees that generate as rare
 * structures in the discipline worlds, so they can be looked at, tried and built around. The same seed always gives the
 * same tree.
 */
@EventBusSubscriber(modid = "phoenixconflux")
public class ConfluxTreeCommands {

    @SubscribeEvent
    public static void onCommandsRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("conflux").then(Commands.literal("tree")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("type", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider
                                .suggest(net.phoenix.conflux.common.dimension.worldgen.TreeBuilder.types(), builder))
                        .executes(ctx -> placeTree(ctx.getSource(), StringArgumentType.getString(ctx, "type"), null,
                                0))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> placeTree(ctx.getSource(), StringArgumentType.getString(ctx, "type"),
                                        BlockPosArgument.getBlockPos(ctx, "pos"), 0))
                                .then(Commands.argument("height",
                                        com.mojang.brigadier.arguments.IntegerArgumentType.integer(3, 80))
                                        .executes(ctx -> placeTree(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "type"),
                                                BlockPosArgument.getBlockPos(ctx, "pos"),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx,
                                                        "height"))))))));
        dispatcher.register(Commands.literal("conflux").then(Commands.literal("gianttree")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("theme", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                Arrays.stream(GiantTreeShape.Theme.values()).map(t -> t.name().toLowerCase()), builder))
                        .executes(ctx -> place(ctx.getSource(), StringArgumentType.getString(ctx, "theme"), null, null,
                                null))
                        .then(Commands.argument("archetype", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        Stream.concat(Stream.of("random"),
                                                Arrays.stream(GiantTreeShape.Archetype.values())
                                                        .map(a -> a.name().toLowerCase())),
                                        builder))
                                .executes(ctx -> place(ctx.getSource(), StringArgumentType.getString(ctx, "theme"),
                                        StringArgumentType.getString(ctx, "archetype"), null, null))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> place(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "theme"),
                                                StringArgumentType.getString(ctx, "archetype"),
                                                BlockPosArgument.getBlockPos(ctx, "pos"), null))
                                        .then(Commands.argument("seed", LongArgumentType.longArg())
                                                .executes(ctx -> place(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "theme"),
                                                        StringArgumentType.getString(ctx, "archetype"),
                                                        BlockPosArgument.getBlockPos(ctx, "pos"),
                                                        LongArgumentType.getLong(ctx, "seed")))))))));
    }

    private static int placeTree(CommandSourceStack source, String type, BlockPos at, int height) {
        if (!net.phoenix.conflux.common.dimension.worldgen.TreeBuilder.types().contains(type)) {
            source.sendFailure(Component.literal("Unknown tree type '" + type + "'."));
            return 0;
        }
        ServerLevel level = source.getLevel();
        BlockPos origin = at != null ? at : groundBelow(level, BlockPos.containing(source.getPosition()));
        int min = height > 0 ? height : 6;
        int max = height > 0 ? height : 12;
        var config = new net.phoenix.conflux.common.dimension.worldgen.WorldgenProfile.TreeConfig(type, min, max, 1f);
        net.phoenix.conflux.common.dimension.worldgen.TreeBuilder.place(level, origin, config, level.getRandom());
        source.sendSuccess(() -> Component.literal("Tried to place a " + type + " tree at " + origin.toShortString() +
                ". It does nothing if there is no room or the ground is not solid."), true);
        return Command.SINGLE_SUCCESS;
    }

    static int place(CommandSourceStack source, String themeName, String archetypeName, BlockPos at,
                             Long seedArg) {
        GiantTreeShape.Theme theme = GiantTreeShape.Theme.byName(themeName);
        if (theme == null) {
            source.sendFailure(Component.literal("Unknown theme '" + themeName + "'. Use void, sculk or phoenix."));
            return 0;
        }
        GiantTreeShape.Archetype archetype = null;
        if (archetypeName != null && !archetypeName.equalsIgnoreCase("random")) {
            archetype = GiantTreeShape.Archetype.byName(archetypeName);
            if (archetype == null) {
                source.sendFailure(Component.literal("Unknown archetype '" + archetypeName +
                        "'. Use random, spreading, towering, twisted, weeping or snag."));
                return 0;
            }
        }

        ServerLevel level = source.getLevel();
        BlockPos origin = at != null ? at : groundBelow(level, BlockPos.containing(source.getPosition()));
        long seed = seedArg != null ? seedArg : level.getRandom().nextLong();

        GiantTreeShape.Plan plan = GiantTreeShape.plan(theme, archetype, seed);
        int room = level.getMaxBuildHeight() - 4 - origin.getY();
        if (room < 24) {
            source.sendFailure(Component.literal("There is no room above that spot for a tree."));
            return 0;
        }
        if (plan.height() > room) {
            plan = new GiantTreeShape.Plan(plan.theme(), plan.archetype(), room, plan.trunkRadius(),
                    plan.leafDensity(), plan.accentChance());
        }

        GiantTreeVoxels voxels = GiantTreeVoxels.of(plan, seed);
        // no neighbour updates: a tree is tens of thousands of blocks
        int placed = GiantTreePiece.place(level, voxels, theme, origin, null, 2 | 16);
        GiantTreeShape.Plan shown = plan;
        source.sendSuccess(() -> Component.literal("Placed a " + shown.archetype().name().toLowerCase() + " " +
                theme.name().toLowerCase() + " tree, " + shown.height() + " blocks tall, " + placed +
                " blocks, at " + origin.toShortString() + " (seed " + seed + ")."), true);
        return Command.SINGLE_SUCCESS;
    }

    /** The first air above the ground under a spot, looking down a little, so a tree placed in the air still lands. */
    static BlockPos groundBelow(ServerLevel level, BlockPos start) {
        BlockPos pos = start;
        for (int i = 0; i < 64 && pos.getY() > level.getMinBuildHeight() + 1; i++) {
            if (!level.getBlockState(pos.below()).isAir() && !level.getBlockState(pos.below()).canBeReplaced()) {
                return pos;
            }
            pos = pos.below();
        }
        return start;
    }
}
