package net.phoenix.conflux.client.render;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.phoenix.conflux.common.research.ResearchNode;

import org.jetbrains.annotations.Nullable;

public interface DisciplineRenderer {

    @Nullable
    String disciplineId();

    MotionClock.Signature signature();

    default void onActivate(MotionClock clock) {}

    default void onUnlock(ResearchNode node, MotionClock clock, IntensityController intensity) {
        intensity.onEvent();
    }

    void tick(float delta, RenderContext ctx);

    void renderBackground(GuiGraphics g, RenderContext ctx);

    void renderEdges(GuiGraphics g, RenderContext ctx);

    void renderNodes(GuiGraphics g, RenderContext ctx);

    default void renderForeground(GuiGraphics g, RenderContext ctx) {}

    float[] nodePos(ResearchNode node, RenderContext ctx);

    default boolean hitsNode(ResearchNode node, float mx, float my, RenderContext ctx) {
        float[] p = nodePos(node, ctx);
        return Math.abs(mx - p[0]) <= 22 * node.size && Math.abs(my - p[1]) <= 22 * node.size;
    }

    /**
     * The grid cell (posX, posY) a point on the canvas stands for, for layouts that are not a plain grid (a spiral, say).
     * {@code step} is the finest it may snap to (1 for whole cells, 0.25 for quarter cells). Null means the layout is a
     * plain grid and the terminal works it out from the node spacing.
     */
    default @Nullable float[] nearestGrid(float cx, float cy, RenderContext ctx, float step) {
        return null;
    }

    /** Runs a node's drawing at the node's own size, scaled round its middle. */
    static void scaled(net.minecraft.client.gui.GuiGraphics g, float cx, float cy, float size, Runnable draw) {
        if (Math.abs(size - 1f) < 0.001f) {
            draw.run();
            return;
        }
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0f);
        g.pose().scale(size, size, 1f);
        g.pose().translate(-cx, -cy, 0f);
        draw.run();
        g.pose().popPose();
    }

    default @Nullable ResourceLocation shaderLocation() {
        return null;
    }

    default float[] rippleOriginsCanvas() {
        return new float[0];
    }

    default float[] rippleAges() {
        return new float[0];
    }

    default int rippleCount() {
        return 0;
    }

    default @Nullable float[] nodeHeatStrength(RenderContext ctx) {
        return null;
    }
}
