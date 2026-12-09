package net.phoenix.conflux.common.dimension.sky;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

public class PlanetOrbit {

    public enum PlanetType {
        PLANET,
        MOON,
        STAR,
        NEBULA
    }

    private final String name;
    private final PlanetType type;
    private final float orbitRadius;
    private final float orbitSpeed;
    private final float bodyRadius;
    private final Vec3 orbitCenter;
    private final int color;
    private final boolean hasGlow;
    private final float glowIntensity;

    public PlanetOrbit(String name, PlanetType type, float orbitRadius, float orbitSpeed,
                       float bodyRadius, Vec3 orbitCenter, int color, boolean hasGlow,
                       float glowIntensity) {
        this.name = name;
        this.type = type;
        this.orbitRadius = orbitRadius;
        this.orbitSpeed = orbitSpeed;
        this.bodyRadius = bodyRadius;
        this.orbitCenter = orbitCenter;
        this.color = color;
        this.hasGlow = hasGlow;
        this.glowIntensity = glowIntensity;
    }

    public Vec3 getPosition(long worldTime) {
        float angle = (worldTime * orbitSpeed) % 360f;
        float radians = (float) Math.toRadians(angle);

        float x = (float) Math.cos(radians) * orbitRadius;
        float z = (float) Math.sin(radians) * orbitRadius;
        float y = (float) Math.sin(radians * 0.5f) * (orbitRadius * 0.3f);

        return orbitCenter.add(x, y, z);
    }

    public void render(PoseStack poseStack, MultiBufferSource bufferSource, long worldTime) {
        Vec3 position = getPosition(worldTime);

        poseStack.pushPose();
        poseStack.translate(position.x, position.y, position.z);

        renderPlanetSphere(poseStack, bufferSource);

        if (hasGlow) {
            renderGlow(poseStack, bufferSource);
        }

        poseStack.popPose();
    }

    private static final Vec3 LIGHT_DIR = new Vec3(1.0, 0.25, -0.15).normalize();

    private static final double AMBIENT_FLOOR = 0.15;

    private void renderPlanetSphere(PoseStack poseStack, MultiBufferSource bufferSource) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(true);

        drawMesh(mesh(new MeshKey(bodyRadius, 16, 32, (color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, 255,
                true)), poseStack);

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private record MeshKey(float radius, int latSegments, int lonSegments, int r, int g, int b, int alpha,
                           boolean lit) {}

    private static final java.util.Map<MeshKey, VertexBuffer> MESHES = new java.util.HashMap<>();

    private static VertexBuffer mesh(MeshKey key) {
        return MESHES.computeIfAbsent(key, PlanetOrbit::buildMesh);
    }

    private static VertexBuffer buildMesh(MeshKey k) {
        BufferBuilder consumer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES,
                DefaultVertexFormat.POSITION_COLOR);

        for (int lat = 0; lat < k.latSegments(); lat++) {
            for (int lon = 0; lon < k.lonSegments(); lon++) {
                float lat1 = ((lat / (float) k.latSegments()) - 0.5f) * (float) Math.PI;
                float lat2 = (((lat + 1) / (float) k.latSegments()) - 0.5f) * (float) Math.PI;
                float lon1 = (lon / (float) k.lonSegments()) * 2f * (float) Math.PI;
                float lon2 = ((lon + 1) / (float) k.lonSegments()) * 2f * (float) Math.PI;
                float radius = k.radius();

                float x1 = (float) (radius * Math.cos(lat1) * Math.cos(lon1));
                float y1 = (float) (radius * Math.sin(lat1));
                float z1 = (float) (radius * Math.cos(lat1) * Math.sin(lon1));

                float x2 = (float) (radius * Math.cos(lat1) * Math.cos(lon2));
                float y2 = y1;
                float z2 = (float) (radius * Math.cos(lat1) * Math.sin(lon2));

                float x3 = (float) (radius * Math.cos(lat2) * Math.cos(lon2));
                float y3 = (float) (radius * Math.sin(lat2));
                float z3 = (float) (radius * Math.cos(lat2) * Math.sin(lon2));

                float x4 = (float) (radius * Math.cos(lat2) * Math.cos(lon1));
                float y4 = y3;
                float z4 = (float) (radius * Math.cos(lat2) * Math.sin(lon1));

                int[] c1 = vertexColor(k, x1, y1, z1, lat1);
                int[] c2 = vertexColor(k, x2, y2, z2, lat1);
                int[] c3 = vertexColor(k, x3, y3, z3, lat2);
                int[] c4 = vertexColor(k, x4, y4, z4, lat2);

                consumer.addVertex(x1, y1, z1).setColor(c1[0], c1[1], c1[2], k.alpha());
                consumer.addVertex(x2, y2, z2).setColor(c2[0], c2[1], c2[2], k.alpha());
                consumer.addVertex(x3, y3, z3).setColor(c3[0], c3[1], c3[2], k.alpha());

                consumer.addVertex(x1, y1, z1).setColor(c1[0], c1[1], c1[2], k.alpha());
                consumer.addVertex(x3, y3, z3).setColor(c3[0], c3[1], c3[2], k.alpha());
                consumer.addVertex(x4, y4, z4).setColor(c4[0], c4[1], c4[2], k.alpha());
            }
        }

        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(consumer.buildOrThrow());
        VertexBuffer.unbind();
        return buffer;
    }

    private static int[] vertexColor(MeshKey k, float x, float y, float z, float latitude) {
        return k.lit() ? litColor(x, y, z, latitude, k.r(), k.g(), k.b()) : new int[] { k.r(), k.g(), k.b() };
    }

    private static void drawMesh(VertexBuffer buffer, PoseStack poseStack) {
        ShaderInstance shader = GameRenderer.getPositionColorShader();
        if (shader == null) return;
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(poseStack.last().pose());
        buffer.bind();
        buffer.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
    }

    private static int[] litColor(float x, float y, float z, float latitude, int baseR, int baseG, int baseB) {
        double len = Math.sqrt(x * x + y * y + z * z);
        double nx = x / len;
        double ny = y / len;
        double nz = z / len;

        double dot = nx * LIGHT_DIR.x + ny * LIGHT_DIR.y + nz * LIGHT_DIR.z;
        double brightness = AMBIENT_FLOOR + (1.0 - AMBIENT_FLOOR) * Math.max(0.0, dot);
        double band = 0.92 + 0.08 * Math.sin(latitude * 7.0);
        double factor = brightness * band;

        return new int[] {
                clamp255(baseR * factor),
                clamp255(baseG * factor),
                clamp255(baseB * factor)
        };
    }

    private static int clamp255(double value) {
        return Math.max(0, Math.min(255, (int) Math.round(value)));
    }

    private void renderGlow(PoseStack poseStack, MultiBufferSource bufferSource) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(true);

        int r = (int) ((color >> 16 & 0xFF) * glowIntensity);
        int g = (int) ((color >> 8 & 0xFF) * glowIntensity);
        int b = (int) ((color & 0xFF) * glowIntensity);

        drawMesh(mesh(new MeshKey(bodyRadius * 1.35f, 8, 16, r, g, b, 60, false)), poseStack);

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public String getName() {
        return name;
    }

    public PlanetType getType() {
        return type;
    }

    public float getOrbitRadius() {
        return orbitRadius;
    }

    public float getBodyRadius() {
        return bodyRadius;
    }

    public Vec3 getOrbitCenter() {
        return orbitCenter;
    }

    @Override
    public String toString() {
        return String.format("PlanetOrbit[%s type=%s orbit=%.1f body=%.1f glow=%b]",
                name, type, orbitRadius, bodyRadius, hasGlow);
    }
}
