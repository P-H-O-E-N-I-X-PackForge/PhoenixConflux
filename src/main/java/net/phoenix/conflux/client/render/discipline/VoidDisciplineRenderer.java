package net.phoenix.conflux.client.render.discipline;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.client.render.*;
import net.phoenix.conflux.common.research.ResearchNode;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.*;

import static net.phoenix.conflux.client.render.ConfluxSprites.*;

public class VoidDisciplineRenderer implements DisciplineRenderer {

    private static final float DISK_SQSH = 0.38f;
    private static final float BRAID_R1 = 155f;
    private static final float BRAID_R2 = 212f;
    private static final float ORBIT_R = 148f;

    private float ringAngle = 0f;
    private float dustAngle = 0f;
    private float pulseTimer = 0f;
    private float glitchTick = 0f;

    private int starW = 0, starH = 0;

    private final Map<ResourceLocation, float[]> nodeGlitch = new HashMap<>();

    private final List<ResourceLocation> cachedOrder = new ArrayList<>();
    private net.phoenix.conflux.common.research.ResearchTree cachedFor = null;

    @Override
    public @Nullable String disciplineId() {
        return "void";
    }

    @Override
    public MotionClock.Signature signature() {
        return MotionClock.Signature.VOID;
    }

    @Override
    public void onActivate(MotionClock clock) {
        starW = starH = 0;
        ringAngle = pulseTimer = 0f;
        cachedOrder.clear();
        nodeGlitch.clear();
    }

    @Override
    public void tick(float dt, RenderContext ctx) {
        ringAngle += dt * 0.19f;
        dustAngle += dt * 0.034f;
        pulseTimer += dt;
        glitchTick -= dt;

        if (glitchTick <= 0f) {
            glitchTick = 0.7f + (float) (Math.random() * 2.8f);
            List<ResearchNode> ns = new ArrayList<>(ctx.tree().getNodes());
            if (!ns.isEmpty()) {
                ResearchNode t = ns.get((int) (Math.random() * ns.size()));
                nodeGlitch.put(t.id, new float[] {
                        (float) (Math.random() - 0.5f) * 8f,
                        (float) (Math.random() - 0.5f) * 4f,
                        0.18f
                });
            }
        }
        nodeGlitch.entrySet().removeIf(e -> (e.getValue()[2] -= dt) <= 0f);
    }

    @Override
    public void renderBackground(GuiGraphics g, RenderContext ctx) {
        int cw = ctx.canvasW(), ch = ctx.canvasH();

        g.fill(0, 0, cw, ch, 0xFF000008);

        blitFrame(g, VOID_STARS, 0, 0, 0, cw, ch, 0.92f);

        float cx = cw * 0.5f, cy = ch * 0.5f;

        for (int lane = 0; lane < 3; lane++) {
            float la = dustAngle + lane * 2.094f;
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0f);
            g.pose().mulPose(new Quaternionf().rotationZ(la));
            for (int band = -2; band <= 2; band++) {
                float bOff = band * 54f;
                float fall = 1f - Math.abs(band) / 2.6f;
                int alpha = (int) (17 * fall);
                g.fill(-700, (int) (bOff - 15), 700, (int) (bOff + 15), (alpha << 24) | 0x552211);
            }
            g.pose().popPose();
        }

        int diskFrame = timeToFrame(ringAngle / (2f * 3.14159f), 1f, VOID_DISK.frames());
        blitFrame(g, VOID_DISK, diskFrame, 0, 0, cw, ch, 0.9f);

        drawBraidRing(g, cx, cy, BRAID_R1, ringAngle, DISK_SQSH + 0.14f, 0xBBCCCCDD, 0x66AABBD0);
        drawBraidRing(g, cx, cy, BRAID_R2, -ringAngle * 0.62f + 0.9f, DISK_SQSH, 0x99BBBCCC, 0x44999ABB);
    }

    private void drawBraidRing(GuiGraphics g, float cx, float cy, float R, float phase,
                               float squish, int col1, int col2) {
        final int STEPS = 320;
        final int FREQ = 20;
        final float AMP = 9f;

        for (int i = 0; i < STEPS; i++) {
            float t = (float) i / STEPS * 6.28318f;
            float a = t + phase;
            float cosA = (float) Math.cos(a);
            float sinA = (float) Math.sin(a);
            float rx = cx + R * cosA;
            float ry = cy + R * sinA * squish;

            float px = -sinA, py = cosA * squish;
            float pLen = (float) Math.sqrt(px * px + py * py);
            if (pLen > 0.001f) {
                px /= pLen;
                py /= pLen;
            }

            float wave = AMP * (float) Math.sin(t * FREQ);

            float s2x = rx - px * wave, s2y = ry - py * wave;
            g.fill((int) s2x - 1, (int) s2y, (int) s2x + 2, (int) s2y + 2, col2);

            if (wave <= 0f) {
                float s1x = rx + px * wave, s1y = ry + py * wave;
                g.fill((int) s1x - 1, (int) s1y, (int) s1x + 2, (int) s1y + 2, col1);
            }
        }

        for (int i = 0; i < STEPS; i++) {
            float t = (float) i / STEPS * 6.28318f;
            float a = t + phase;
            float cosA = (float) Math.cos(a);
            float sinA = (float) Math.sin(a);
            float rx = cx + R * cosA;
            float ry = cy + R * sinA * squish;

            float px = -sinA, py = cosA * squish;
            float pLen = (float) Math.sqrt(px * px + py * py);
            if (pLen > 0.001f) {
                px /= pLen;
                py /= pLen;
            }

            float wave = AMP * (float) Math.sin(t * FREQ);
            if (wave > 0f) {
                float s1x = rx + px * wave, s1y = ry + py * wave;
                g.fill((int) s1x - 1, (int) s1y, (int) s1x + 2, (int) s1y + 2, col1);
            }
        }
    }

    @Override
    public void renderEdges(GuiGraphics g, RenderContext ctx) {
        for (ResearchNode node : ctx.tree().getNodes()) {
            if (!node.isVisible(ctx.unlocked())) continue;
            float[] tp = nodePos(node, ctx);
            for (ResourceLocation prereq : node.prerequisites) {
                ResearchNode src = ctx.tree().getNode(prereq).orElse(null);
                if (src == null || !src.isVisible(ctx.unlocked())) continue;
                float[] sp = nodePos(src, ctx);
                drawEdge(g, sp[0], sp[1], tp[0], tp[1], ctx.isUnlocked(src.id));
            }
        }
    }

    private void drawEdge(GuiGraphics g, float x0, float y0, float x1, float y1, boolean active) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.5f) return;
        int DOTS = Math.max(4, (int) (len / 7));
        for (int i = 0; i <= DOTS; i++) {
            float t = (float) i / DOTS;
            float px = x0 + dx * t;
            float py = y0 + dy * t;
            float perp = (float) Math.sin(t * 3.14159f + pulseTimer * 0.45f) * 3.5f;
            px += -dy / len * perp;
            py += dx / len * perp;
            int a = active ? 110 : 45;
            int col = active ? ((a << 24) | 0x4444BB) : ((a << 24) | 0x222244);
            g.fill((int) px - 1, (int) py - 1, (int) px + 2, (int) py + 2, col);
        }
    }

    @Override
    public void renderNodes(GuiGraphics g, RenderContext ctx) {
        for (ResearchNode node : ctx.tree().getNodes()) {
            if (!node.isVisible(ctx.unlocked())) continue;
            float[] p = nodePos(node, ctx);
            DisciplineRenderer.scaled(g, p[0], p[1], node.size, () -> drawNode(g, node, p[0], p[1], ctx));
        }
    }

    private void drawNode(GuiGraphics g, ResearchNode node, float fx, float fy, RenderContext ctx) {
        int cx = (int) fx, cy = (int) fy;
        boolean unlocked = ctx.isUnlocked(node.id);
        boolean lockedOut = ctx.isLockedOut(node.id);
        boolean available = ctx.isAvailable(node);
        boolean sel = ctx.isSelected(node);

        float pulse = MotionClock.Signature.VOID.pulse(ctx.clock().getElapsed());
        float intense = ctx.intensity().get();

        if (unlocked || available) {
            for (int ring = 3; ring >= 1; ring--) {
                int r = ring * 10;
                int ga = (int) (22 * pulse * intense * (1f / ring));
                int gc = unlocked ? ((ga << 24) | 0x2222CC) : ((ga << 24) | 0x113366);
                g.fill(cx - r, cy - r, cx + r, cy + r, gc);
            }
        }

        int bg = lockedOut ? 0xFF080012 : unlocked ? 0xFF06061E : available ? 0xFF060818 : 0xFF030308;
        int brd = lockedOut ? 0xFF330055 :
                unlocked ? (sel ? 0xFFCCCCFF : 0xFF6666DD) : available ? 0xFF3344AA : 0xFF111133;
        int HW = 17, HH = 7;

        if (sel) {
            int sa = (int) (100 * (0.6f + 0.4f * pulse));
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0f);
            for (int r = 0; r < 3; r++) {
                g.fill(-HW - 4, -HH - 4, HW + 4, HH + 4, (sa << 24) | 0x8888FF);
                g.pose().mulPose(new Quaternionf().rotationZ((float) Math.PI / 3f));
            }
            g.pose().popPose();
        }

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0f);
        for (int r = 0; r < 3; r++) {
            g.fill(-HW, -HH, HW, HH, bg);
            g.pose().mulPose(new Quaternionf().rotationZ((float) Math.PI / 3f));
        }
        g.pose().popPose();

        int HR = 18;
        for (int vi = 0; vi < 6; vi++) {
            float va = vi * 6.28318f / 6f;
            int vx = cx + (int) (HR * Math.cos(va));
            int vy = cy + (int) (HR * Math.sin(va));
            g.fill(vx - 1, vy - 1, vx + 2, vy + 2, brd);
        }

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0f);
        for (int r = 0; r < 3; r++) {
            g.fill(-HR, -1, HR, 1, brd);
            g.pose().mulPose(new Quaternionf().rotationZ((float) Math.PI / 3f));
        }
        g.pose().popPose();

        if (!node.hidden || unlocked) renderIcon(g, node.icon, cx - 8, cy - 8);

        if (node.isCommitmentNode) net.phoenix.conflux.client.render.CommitmentMark.draw(g, cx, cy, HR, 0x8888FF, pulse);
    }

    @Override
    public float[] nodePos(ResearchNode node, RenderContext ctx) {
        ensureOrder(ctx);
        int idx = cachedOrder.indexOf(node.id);
        int total = Math.max(1, cachedOrder.size());
        if (idx < 0) {
            // Not in the tree (the terminal's grid probe / drag ghost): place it where it would sort, as an extra slot.
            idx = rankOf(node.x, node.y, ctx);
            total = cachedOrder.size() + 1;
        }
        float[] pos = slotPos(idx, total);
        float[] glitch = nodeGlitch.get(node.id);
        if (glitch != null) {
            pos[0] += glitch[0];
            pos[1] += glitch[1];
        }
        return pos;
    }

    /** Nodes sit on the ring in (x, y) sort order, so the order is rebuilt whenever the tree object changes. */
    private void ensureOrder(RenderContext ctx) {
        if (cachedOrder.isEmpty() || cachedFor != ctx.tree()) {
            cachedOrder.clear();
            cachedFor = ctx.tree();
            ctx.tree().getNodes().stream()
                    .sorted(Comparator.<ResearchNode>comparingDouble(n -> n.x).thenComparingDouble(n -> n.y)
                            .thenComparing(n -> n.id.toString()))
                    .forEach(n -> cachedOrder.add(n.id));
        }
    }

    /** How many existing nodes sort before a node at (x, y). */
    private static int rankOf(float x, float y, RenderContext ctx) {
        int rank = 0;
        for (ResearchNode n : ctx.tree().getNodes()) {
            if (n.x < x || (n.x == x && n.y < y)) rank++;
        }
        return rank;
    }

    private float[] slotPos(int idx, int total) {
        float angle = (float) idx / total * 6.28318f + ringAngle * 0.12f;
        return new float[] {
                ORBIT_R * (float) Math.cos(angle),
                ORBIT_R * (float) Math.sin(angle) * (DISK_SQSH + 0.28f)
        };
    }

    /**
     * The ring has no grid: a node's slot comes from where (x, y) sorts among the other nodes. Without this the
     * terminal falls back to measuring a plain grid from probe nodes, gets a zero spacing and refuses to drag a node or
     * open the "new node here" menu. Here we try the cells around the tree and pick the one whose slot is nearest the
     * pointer.
     */
    @Override
    public @Nullable float[] nearestGrid(float cx, float cy, RenderContext ctx, float step) {
        ensureOrder(ctx);
        float minX = 0, maxX = 0, minY = 0, maxY = 0;
        boolean first = true;
        for (ResearchNode n : ctx.tree().getNodes()) {
            if (first) {
                minX = maxX = n.x;
                minY = maxY = n.y;
                first = false;
            } else {
                minX = Math.min(minX, n.x);
                maxX = Math.max(maxX, n.x);
                minY = Math.min(minY, n.y);
                maxY = Math.max(maxY, n.y);
            }
        }
        int total = cachedOrder.size() + 1;
        float[] best = null;
        float bestCost = Float.MAX_VALUE;
        for (float gx = (float) Math.floor(minX) - 2; gx <= maxX + 2.001f; gx += step) {
            for (float gy = (float) Math.floor(minY) - 2; gy <= maxY + 2.001f; gy += step) {
                float[] p = slotPos(rankOf(gx, gy, ctx), total);
                float dx = p[0] - cx, dy = p[1] - cy;
                // Tiny pull towards the tree so equal slots resolve to a cell near the existing nodes.
                float cost = dx * dx + dy * dy + 0.001f * ((gx - minX) * (gx - minX) + (gy - minY) * (gy - minY));
                if (cost < bestCost) {
                    bestCost = cost;
                    best = new float[] { gx, gy };
                }
            }
        }
        return best;
    }

    @Override
    public boolean hitsNode(ResearchNode node, float mx, float my, RenderContext ctx) {
        float[] p = nodePos(node, ctx);
        return Math.abs(mx - p[0]) <= 20 * node.size && Math.abs(my - p[1]) <= 20 * node.size;
    }

    @Override
    public @Nullable ResourceLocation shaderLocation() {
        return ResourceLocation.fromNamespaceAndPath(PhoenixConflux.MOD_ID, "shaders/post/conflux_void.json");
    }

    private static void renderIcon(GuiGraphics g, String iconId, int x, int y) {
        net.phoenix.conflux.client.ConfluxIcons.draw(g, iconId, x, y);
    }
}