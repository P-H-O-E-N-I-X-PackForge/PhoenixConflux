package net.phoenix.conflux.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Draws the shader tree as a volume: a box round the tree that the shader marches through from the camera. The tree is
 * far too big for a block entity, so it is drawn from the level stage, with the matrices set here.
 */
public final class TreeVolume {

    private TreeVolume() {}

    /** How much of the full look is drawn, 0.3 to 1, lowered by {@link #adapt} when the frame rate is low. */
    private static float adaptive = 1f;
    private static int lastFps = -1;

    /** The detail the player asked for with {@code /panoptic detail}. */
    public static volatile float userDetail = 1f;

    /** The settings of {@code /pftfx panoptic_tree}. Colour is null for the discipline's own colours. */
    public static volatile float speed = 1f;
    public static volatile float size = 1f;
    public static volatile float power = 1f;
    public static volatile float[] colour = null;

    /** A discipline to draw the tree as, whatever the engine's own is, or null for the engine's. */
    public static volatile String discipline = null;

    /** The disciplines a tree can be drawn as. */
    public static final java.util.List<String> DISCIPLINES = java.util.List.of("phoenix", "sculk", "void", "sealed_a",
            "sealed_b", "sealed");

    /** A tree put down by {@code /pftfx panoptic_tree spawn}, with nothing built round it, until it runs out. */
    public record Preview(double x, double y, double z, float growth, long seed, long until) {}

    public static volatile Preview preview = null;

    public static void reset() {
        preview = null;
        speed = 1f;
        size = 1f;
        power = 1f;
        colour = null;
        discipline = null;
        userDetail = 1f;
    }

    public static void adapt(int fps) {
        if (fps == lastFps || fps <= 0) return;
        lastFps = fps;
        if (fps < 40) adaptive = Math.max(0.3f, adaptive * 0.85f);
        else if (fps > 58) adaptive = Math.min(1f, adaptive * 1.08f);
    }

    /** Sets the view and projection of the frame, and returns what puts them back. */
    public static Runnable stageMatrices(Matrix4f view, Matrix4f projection) {
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(new Matrix4f(view));
        RenderSystem.applyModelViewMatrix();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f(projection), VertexSorting.DISTANCE_TO_ORIGIN);
        return () -> {
            stack.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
        };
    }

    /**
     * @param m the pose that puts block-local coordinates relative to the camera
     * @param c the middle of the box, and h its half size, both in blocks
     */
    public static void draw(ShaderInstance shader, Matrix4f m, Vector3f c, Vector3f h, float time, float power, float seed,
                            float[] leafA, float[] leafB, float[] trunk, float[] glow, float[] p0, float[] p1) {
        Vector3f centre = m.transformPosition(c.x, c.y, c.z, new Vector3f());
        RenderSystem.setShader(() -> shader);
        shader.safeGetUniform("Time").set(time);
        shader.safeGetUniform("Power").set(power);
        shader.safeGetUniform("Seed").set(seed);
        shader.safeGetUniform("Scale").set(size);
        shader.safeGetUniform("Detail").set(Math.max(0.3f, Math.min(1f, userDetail * adaptive)));
        shader.safeGetUniform("Centre").set(centre.x, centre.y, centre.z);
        shader.safeGetUniform("ColorA").set(leafA[0], leafA[1], leafA[2]);
        shader.safeGetUniform("ColorB").set(leafB[0], leafB[1], leafB[2]);
        shader.safeGetUniform("Trunk").set(trunk[0], trunk[1], trunk[2]);
        shader.safeGetUniform("Glow").set(glow[0], glow[1], glow[2]);
        shader.safeGetUniform("P0").set(p0[0], p0[1], p0[2], p0[3]);
        shader.safeGetUniform("P1").set(p1[0], p1[1], p1[2], p1[3]);

        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        float x0 = c.x - h.x, x1 = c.x + h.x, y0 = c.y - h.y, y1 = c.y + h.y, z0 = c.z - h.z, z1 = c.z + h.z;
        face(bb, m, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
        face(bb, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(bb, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(bb, m, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
        face(bb, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(bb, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
        additive(shader, bb.buildOrThrow());
    }

    private static void face(BufferBuilder bb, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        bb.addVertex(m, ax, ay, az);
        bb.addVertex(m, bx, by, bz);
        bb.addVertex(m, cx, cy, cz);
        bb.addVertex(m, dx, dy, dz);
    }

    /**
     * Draws with the blend set here. A shader's own json blend is cached by the game and skipped if unchanged, which
     * leaves later frames opaque once blending has been turned off after a draw; apply() also does not fill in the
     * matrices, which drawWithShader does through setDefaultUniforms.
     */
    private static void additive(ShaderInstance shader, MeshData mesh) {
        // the shader reads the depth itself and stops its rays at the first thing in the way, so no depth test
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        shader.setSampler("DepthSampler", SceneDepth.textureId());
        shader.setDefaultUniforms(mesh.drawState().mode(), RenderSystem.getModelViewMatrix(),
                RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
        shader.apply();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        BufferUploader.draw(mesh);
        shader.clear();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
    }
}
