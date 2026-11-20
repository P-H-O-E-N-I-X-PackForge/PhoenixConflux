package net.phoenix.conflux.common.dimension;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.phoenix.conflux.common.structure.ColossalSites;

import com.mojang.brigadier.arguments.StringArgumentType;

import java.util.Arrays;

/**
 * {@code /conflux colossus list} names the colossi, {@code /conflux colossus locate <id>} finds the nearest one to the
 * player in the world they are in, and {@code /conflux colossus tp <id>} takes them above it (with slow falling). They are
 * too big to place by hand: they are in the world already, at places fixed by its seed.
 */
@EventBusSubscriber(modid = "phoenixconflux")
public final class ConfluxColossusCommands {

    private ConfluxColossusCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var ids = (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>) (ctx, builder) -> SharedSuggestionProvider
                .suggest(Arrays.stream(ColossalSites.Kind.values()).map(k -> k.id), builder);
        event.getDispatcher().register(Commands.literal("conflux").then(Commands.literal("colossus")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("list").executes(ctx -> {
                    for (ColossalSites.Kind k : ColossalSites.Kind.values()) {
                        ctx.getSource().sendSuccess(() -> Component.literal(k.id + " - " + k.label + " (" + k.theme + ", radius " +
                                k.radius + ")"), false);
                    }
                    return ColossalSites.Kind.values().length;
                }))
                .then(Commands.literal("locate").then(Commands.argument("id", StringArgumentType.word()).suggests(ids)
                        .executes(ctx -> locate(ctx.getSource(), StringArgumentType.getString(ctx, "id"), false))))
                .then(Commands.literal("tp").then(Commands.argument("id", StringArgumentType.word()).suggests(ids)
                        .executes(ctx -> locate(ctx.getSource(), StringArgumentType.getString(ctx, "id"), true))))));
    }

    private static int locate(CommandSourceStack source, String id, boolean teleport) {
        ColossalSites.Kind kind = ColossalSites.Kind.byId(id);
        if (kind == null) {
            source.sendFailure(Component.literal("No colossus called " + id));
            return 0;
        }
        ServerLevel level = source.getLevel();
        var pos = source.getPosition();
        ColossalSites.Site site = ColossalSites.nearest(level.getSeed(), kind, (int) pos.x, (int) pos.z, 8);
        if (site == null) {
            source.sendFailure(Component.literal("None of " + kind.label + " within eight cells of here"));
            return 0;
        }
        int distance = (int) Math.hypot(site.x() - pos.x, site.z() - pos.z);
        if (!teleport) {
            String tp = "/conflux colossus tp " + kind.id;
            source.sendSuccess(() -> Component.literal(kind.label + ": " + site.x() + ", " + site.z() + " (" + distance +
                    " blocks away, in " + kind.theme + ") ").append(Component.literal("[teleport above it]")
                            .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, tp)).withUnderlined(true))),
                    false);
            return 1;
        }
        if (source.getEntity() instanceof ServerPlayer player) {
            var chunks = level.getChunkSource();
            int ground = chunks.getGenerator().getBaseHeight(site.x(), site.z(), Heightmap.Types.WORLD_SURFACE_WG, level,
                    chunks.randomState());
            player.teleportTo(level, site.x() + 0.5, ground + 190, site.z() + 0.5, player.getYRot(), 20);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60, 0));
            return 1;
        }
        return 0;
    }
}
