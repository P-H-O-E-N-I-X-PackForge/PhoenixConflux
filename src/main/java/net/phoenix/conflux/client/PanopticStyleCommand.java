package net.phoenix.conflux.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * {@code /panoptic style shader|classic} picks how the Panoptic tree is drawn: the shader tree, a tree of light seen in
 * three dimensions, or the older one built of branches and leaf cards. {@code /panoptic detail <0.3 to 1>} sets how many
 * steps the shader takes; it also lowers itself if the frame rate falls.
 */
public final class PanopticStyleCommand {

    /** True to draw the model-built tree, as it does unless the shader one is asked for. */
    public static volatile boolean classic = true;

    private PanopticStyleCommand() {}

    /**
     * Puts a tree down where the player stands, with no engine and nothing built round it, so its look can be tuned.
     * {@code growth} is how grown it is, from 0.02 to 1, and it stays for {@code seconds}.
     */
    private static int spawn(CommandSourceStack source, float growth, int seconds) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) {
            source.sendFailure(Component.literal("not in a world"));
            return 0;
        }
        TreeVolume.preview = new TreeVolume.Preview(player.getX(), player.getY(), player.getZ(), growth,
                System.nanoTime(), System.currentTimeMillis() + seconds * 1000L);
        String as = TreeVolume.discipline != null ? TreeVolume.discipline : "phoenix";
        source.sendSuccess(() -> Component.literal("Panoptic tree put down for " + seconds + " seconds, grown to "
                + growth + ", as " + as + ". /pftfx panoptic_tree clear takes it away. Pick its discipline with "
                + "/pftfx panoptic_tree discipline."), false);
        return 1;
    }

    private static float parseHex(String hex, int shift) {
        return ((Integer.parseInt(hex, 16) >> shift) & 255) / 255f;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> number(String name, float min, float max,
                                                                     java.util.function.Consumer<Float> set) {
        return literal(name).then(argument("value", FloatArgumentType.floatArg(min, max)).executes(ctx -> {
            float v = FloatArgumentType.getFloat(ctx, "value");
            set.accept(v);
            ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree " + name + ": " + v), false);
            return 1;
        }));
    }

    /**
     * {@code /pftfx panoptic_tree}: the same settings the other renders have. The other half of the {@code pftfx} command is
     * in PhoenixCore; the game merges the two, so with both mods the tree shows up beside the rest.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> pftfx() {
        return literal("pftfx").then(literal("panoptic_tree")
                .then(number("speed", 0f, 10f, v -> TreeVolume.speed = v))
                .then(number("size", 0.1f, 3f, v -> TreeVolume.size = v))
                .then(number("power", 0f, 4f, v -> TreeVolume.power = v))
                .then(number("detail", 0.3f, 1f, v -> TreeVolume.userDetail = v))
                .then(literal("colour").then(argument("hex", StringArgumentType.word()).executes(ctx -> {
                    String hex = StringArgumentType.getString(ctx, "hex").replace("#", "");
                    try {
                        TreeVolume.colour = new float[] { parseHex(hex, 16), parseHex(hex, 8), parseHex(hex, 0) };
                    } catch (NumberFormatException e) {
                        ctx.getSource().sendFailure(Component.literal("not a colour: " + hex));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree colour: " + hex), false);
                    return 1;
                })))
                .then(literal("discipline").then(argument("name", StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                java.util.stream.Stream.concat(TreeVolume.DISCIPLINES.stream(),
                                        java.util.stream.Stream.of("none")), b))
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name").toLowerCase(java.util.Locale.ROOT);
                            if (name.equals("none")) {
                                TreeVolume.discipline = null;
                                ctx.getSource().sendSuccess(
                                        () -> Component.literal("Panoptic tree discipline: the engine's own"), false);
                                return 1;
                            }
                            if (!TreeVolume.DISCIPLINES.contains(name)) {
                                ctx.getSource().sendFailure(Component.literal("no discipline " + name + ": "
                                        + String.join(", ", TreeVolume.DISCIPLINES) + ", or none"));
                                return 0;
                            }
                            TreeVolume.discipline = name;
                            ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree discipline: " + name), false);
                            return 1;
                        })))
                .then(literal("style")
                        .then(literal("shader").executes(ctx -> {
                            classic = false;
                            return 1;
                        }))
                        .then(literal("classic").executes(ctx -> {
                            classic = true;
                            return 1;
                        })))
                .then(literal("spawn")
                        .executes(ctx -> spawn(ctx.getSource(), 1f, 60))
                        .then(argument("growth", FloatArgumentType.floatArg(0.02f, 1f))
                                .executes(ctx -> spawn(ctx.getSource(), FloatArgumentType.getFloat(ctx, "growth"), 60))
                                .then(argument("seconds", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 3600))
                                        .executes(ctx -> spawn(ctx.getSource(), FloatArgumentType.getFloat(ctx, "growth"),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx,
                                                        "seconds"))))))
                .then(literal("clear").executes(ctx -> {
                    TreeVolume.preview = null;
                    ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree: taken away"), false);
                    return 1;
                }))
                .then(literal("reset").executes(ctx -> {
                    TreeVolume.reset();
                    classic = true;
                    ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree: reset"), false);
                    return 1;
                }))
                .then(literal("status").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                            "Panoptic tree: %s, discipline %s, speed %.2f, size %.2f, power %.2f, detail %.2f, colour %s",
                            classic ? "classic" : "shader", TreeVolume.discipline == null ? "the engine's" : TreeVolume.discipline, TreeVolume.speed, TreeVolume.size, TreeVolume.power,
                            TreeVolume.userDetail, TreeVolume.colour == null ? "its own" : "set")), false);
                    return 1;
                })));
    }

    public static void register(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(pftfx());
        d.register(literal("panoptic")
                .then(literal("style")
                        .then(literal("shader").executes(ctx -> {
                            classic = false;
                            ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree: shader"), false);
                            return 1;
                        }))
                        .then(literal("classic").executes(ctx -> {
                            classic = true;
                            ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree: classic"), false);
                            return 1;
                        })))
                .then(literal("detail")
                        .then(argument("value", FloatArgumentType.floatArg(0.3f, 1f)).executes(ctx -> {
                            float v = FloatArgumentType.getFloat(ctx, "value");
                            TreeVolume.userDetail = v;
                            ctx.getSource().sendSuccess(() -> Component.literal("Panoptic tree detail: " + v), false);
                            return 1;
                        }))));
    }
}
