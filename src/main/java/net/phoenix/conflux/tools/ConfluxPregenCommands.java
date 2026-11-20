package net.phoenix.conflux.tools;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.phoenix.conflux.common.structure.ColossalSites;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import java.util.Arrays;
import java.util.List;

/**
 * Pre-generation made simple, through Chunky: {@code /conflux pregen start <weak|normal|strong>} fills a circle round the
 * middle of the world you are in (400, 1000 or 2500 blocks), {@code /conflux pregen colossus <id>} fills just the area of
 * the nearest colossus of that kind, and {@code status}, {@code pause}, {@code resume} and {@code stop} do what they say.
 * {@link ChunkyGuard} watches over whatever runs.
 */
@EventBusSubscriber(modid = "phoenixconflux")
public final class ConfluxPregenCommands {

    private ConfluxPregenCommands() {}

    private static final List<String> PRESETS = List.of("weak", "normal", "strong");

    private static int radiusOf(String preset) {
        return switch (preset) {
            case "weak" -> 400;
            case "strong" -> 2500;
            default -> 1000;
        };
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        SuggestionProvider<CommandSourceStack> presets = (ctx, b) -> SharedSuggestionProvider.suggest(PRESETS, b);
        SuggestionProvider<CommandSourceStack> colossi = (ctx, b) -> SharedSuggestionProvider
                .suggest(Arrays.stream(ColossalSites.Kind.values()).map(k -> k.id), b);
        event.getDispatcher().register(Commands.literal("conflux").then(Commands.literal("pregen")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").then(Commands.argument("size", StringArgumentType.word()).suggests(presets)
                        .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "size")))))
                .then(Commands.literal("colossus").then(Commands.argument("id", StringArgumentType.word()).suggests(colossi)
                        .executes(ctx -> colossus(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("pause").executes(ctx -> act(ctx.getSource(), "pause")))
                .then(Commands.literal("resume").executes(ctx -> act(ctx.getSource(), "resume")))
                .then(Commands.literal("stop").executes(ctx -> act(ctx.getSource(), "stop")))));
    }

    private static boolean ready(CommandSourceStack source) {
        if (ChunkyBridge.available()) return true;
        source.sendFailure(Component.literal("Chunky is not installed (or has not started yet)."));
        return false;
    }

    private static int start(CommandSourceStack source, String size) {
        if (!ready(source)) return 0;
        if (!PRESETS.contains(size)) {
            source.sendFailure(Component.literal("Size is weak, normal or strong."));
            return 0;
        }
        String world = source.getLevel().dimension().location().toString();
        int radius = radiusOf(size);
        if (!ChunkyBridge.start(world, 0, 0, radius)) {
            source.sendFailure(Component.literal("Could not start: is one already running in " + world + "?"));
            return 0;
        }
        ChunkyGuard.releaseAll();
        source.sendSuccess(() -> Component.literal("§6[Conflux] §7Pre-generating " + world + ": a circle of " + radius +
                " blocks round the middle. /conflux pregen status, pause, resume or stop. It pauses by itself if the " +
                "game struggles."), true);
        return 1;
    }

    private static int colossus(CommandSourceStack source, String id) {
        if (!ready(source)) return 0;
        ColossalSites.Kind kind = ColossalSites.Kind.byId(id);
        if (kind == null) {
            source.sendFailure(Component.literal("No colossus called " + id));
            return 0;
        }
        var pos = source.getPosition();
        ColossalSites.Site site = ColossalSites.nearest(source.getLevel().getSeed(), kind, (int) pos.x, (int) pos.z, 8);
        if (site == null) {
            source.sendFailure(Component.literal("None of " + kind.label + " within eight cells of here."));
            return 0;
        }
        String world = source.getLevel().dimension().location().toString();
        int radius = kind.radius + 24;
        if (!ChunkyBridge.start(world, site.x(), site.z(), radius)) {
            source.sendFailure(Component.literal("Could not start: is one already running in " + world + "?"));
            return 0;
        }
        ChunkyGuard.releaseAll();
        source.sendSuccess(() -> Component.literal("§6[Conflux] §7Pre-generating " + kind.label + " at " + site.x() + ", " +
                site.z() + " (radius " + radius + ")."), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        if (!ready(source)) return 0;
        int running = 0;
        for (var key : source.getServer().levelKeys()) {
            String world = key.location().toString();
            ChunkyBridge.Progress p = ChunkyBridge.progress(world);
            boolean on = ChunkyBridge.isRunning(world);
            if (!on && (p == null || p.complete())) continue;
            running++;
            String line = world + ": " + (on ? "running" : "paused or finished");
            if (p != null) {
                line += String.format(", %.1f%% (%d chunks, %.0f a second, %dh %dm %ds left)", p.percent(), p.chunks(), p.rate(),
                        p.hours(), p.minutes(), p.seconds());
            }
            String text = line;
            source.sendSuccess(() -> Component.literal("§6[Conflux] §7" + text), false);
        }
        if (running == 0) source.sendSuccess(() -> Component.literal("§6[Conflux] §7Nothing is being pre-generated."), false);
        return running;
    }

    private static int act(CommandSourceStack source, String what) {
        if (!ready(source)) return 0;
        int n = 0;
        for (var key : source.getServer().levelKeys()) {
            String world = key.location().toString();
            boolean done = switch (what) {
                case "pause" -> ChunkyBridge.isRunning(world) && ChunkyBridge.pause(world);
                case "resume" -> ChunkyBridge.resume(world);
                default -> ChunkyBridge.cancel(world);
            };
            if (done) n++;
        }
        ChunkyGuard.releaseAll();
        int count = n;
        source.sendSuccess(() -> Component.literal("§6[Conflux] §7" + what + ": " + count + " world(s)."), true);
        return n;
    }
}
