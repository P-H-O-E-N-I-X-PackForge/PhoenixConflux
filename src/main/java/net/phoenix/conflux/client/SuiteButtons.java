package net.phoenix.conflux.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenixvine.wiki.client.suite.SuiteHudBar;

import static net.phoenixvine.wiki.client.suite.SuiteHudBar.PRIORITY_CONFLUX;

public final class SuiteButtons {

    private SuiteButtons() {}

    public static void register() {
        Minecraft mc = Minecraft.getInstance();

        SuiteHudBar.register(
                PhoenixConflux.MOD_ID,
                PRIORITY_CONFLUX,
                PhoenixConflux.id("textures/gui/suite_conflux.png"),
                () -> Component.literal("\u00a7bConflux Research \u00a77(view)"),
                () -> 1,
                () -> mc.setScreen(new ResearchTerminalScreen()),
                16, 16, false);
    }
}
