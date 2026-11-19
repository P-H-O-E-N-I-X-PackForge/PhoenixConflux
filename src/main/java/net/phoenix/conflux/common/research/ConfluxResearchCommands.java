package net.phoenix.conflux.common.research;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import com.mojang.brigadier.CommandDispatcher;

import java.io.IOException;

/**
 * {@code /conflux research export} writes every research tree as it is now into
 * {@code config/phoenix_conflux/research}, to be edited by hand (or with the editor, which saves there too), and
 * {@code /conflux research reload} reads that folder again without restarting.
 */
@EventBusSubscriber(modid = "phoenixconflux")
public final class ConfluxResearchCommands {

    private ConfluxResearchCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("conflux").then(Commands.literal("research").requires(s -> s.hasPermission(2))
                .then(Commands.literal("export").executes(ctx -> {
                    try {
                        int n = ResearchTreeEditStore.export(ResearchTreeRegistry.INSTANCE);
                        ctx.getSource().sendSuccess(() -> Component.literal("Wrote " + n +
                                " research tree(s) to " + ResearchTreeEditStore.configRoot()), true);
                        return n;
                    } catch (IOException e) {
                        ctx.getSource().sendFailure(Component.literal("Could not export: " + e.getMessage()));
                        return 0;
                    }
                }))
                .then(Commands.literal("reload").executes(ctx -> {
                    ctx.getSource().getServer().getCommands().performPrefixedCommand(ctx.getSource(), "reload");
                    return 1;
                }))));
    }
}
