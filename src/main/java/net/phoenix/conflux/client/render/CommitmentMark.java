package net.phoenix.conflux.client.render;

import net.minecraft.client.gui.GuiGraphics;

import org.joml.Quaternionf;

/**
 * What marks a commitment node on the canvas, whatever the discipline's own node style: a turned square frame round the
 * node with a stud on each point, and a small three point crown above it. Drawn on top of the node.
 */
public final class CommitmentMark {

    private CommitmentMark() {}

    private static int alpha(int color, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
    }

    /**
     * @param radius the node's own half size
     * @param color  the colour to frame it in (the alpha is ignored)
     * @param pulse  0 to 1, how bright the frame is right now
     */
    public static void draw(GuiGraphics g, int cx, int cy, int radius, int color, float pulse) {
        int d = radius + 9;
        int strong = alpha(color, (int) (170 + 85 * pulse));
        int soft = alpha(color, (int) (60 + 50 * pulse));

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0f);
        g.pose().mulPose(new Quaternionf().rotationZ((float) Math.PI / 4f));
        g.renderOutline(-d, -d, d * 2, d * 2, strong);
        g.renderOutline(-d - 2, -d - 2, d * 2 + 4, d * 2 + 4, soft);
        g.pose().popPose();

        int tip = Math.round(d * 1.4142f);
        int[][] tips = { { 0, -tip }, { tip, 0 }, { 0, tip }, { -tip, 0 } };
        for (int[] t : tips) {
            g.fill(cx + t[0] - 2, cy + t[1] - 2, cx + t[0] + 3, cy + t[1] + 3, strong);
        }

        int top = cy - tip - 6;
        g.fill(cx - 1, top - 4, cx + 2, top, strong);
        g.fill(cx - 7, top - 1, cx - 4, top + 2, strong);
        g.fill(cx + 5, top - 1, cx + 8, top + 2, strong);
        g.fill(cx - 7, top + 2, cx + 8, top + 4, soft);
    }
}
