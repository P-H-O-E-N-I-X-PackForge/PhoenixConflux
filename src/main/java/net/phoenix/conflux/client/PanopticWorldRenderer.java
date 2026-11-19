package net.phoenix.conflux.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.phoenix.conflux.PhoenixConflux;
import net.phoenix.conflux.common.panoptic.PanopticEngineMachine;

import com.mojang.blaze3d.vertex.PoseStack;
import net.phoenix.conflux.common.panoptic.PanopticEngineShape;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = PhoenixConflux.MOD_ID, value = Dist.CLIENT)
public final class PanopticWorldRenderer {

    private PanopticWorldRenderer() {}

    private static final double RANGE = 256.0;
    private static final Set<PanopticEngineMachine> ENGINES = new LinkedHashSet<>();

    public static synchronized void add(PanopticEngineMachine engine) {
        ENGINES.add(engine);
    }

    public static synchronized void remove(PanopticEngineMachine engine) {
        ENGINES.remove(engine);
    }

    private static synchronized List<PanopticEngineMachine> all() {
        return new ArrayList<>(ENGINES);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        synchronized (PanopticWorldRenderer.class) {
            ENGINES.clear();
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES &&
                stage != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        boolean drew = false;
        var shader = ConfluxShaders.FX_TREE;
        boolean useShader = shader != null && !PanopticStyleCommand.classic;
        // The shader tree is drawn after the translucent blocks, from a copy of the depth taken before them, so water
        // and glass lie over it and only solid things hide it. The model-built one is drawn before, as it always was.
        if (useShader && stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            if (!all().isEmpty() || TreeVolume.preview != null) SceneDepth.capture();
            return;
        }
        if (!useShader && stage != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        Runnable restore = useShader ?
                TreeVolume.stageMatrices(new org.joml.Matrix4f(event.getModelViewMatrix()), event.getProjectionMatrix()) :
                null;
        if (useShader) TreeVolume.adapt(mc.getFps());

        for (PanopticEngineMachine engine : all()) {
            if (!engine.isFormed() || engine.getLevel() != mc.level) continue;
            BlockPos pos = engine.getBlockPos();
            if (pos.distToCenterSqr(camera) > RANGE * RANGE) continue;

            BlockPos well = pos.relative(engine.getFrontFacing().getOpposite(),
                    PanopticEngineShape.WELL_DEPTH);
            AABB reach = new AABB(well).inflate(34, 0, 34).expandTowards(0, 62, 0);
            if (!event.getFrustum().isVisible(reach)) continue;

            PoseStack ps = event.getPoseStack();
            ps.pushPose();
            ps.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);

            var back = engine.getFrontFacing().getOpposite();
            if (useShader) {
                drawShader(shader, engine, ps, back, event.getPartialTick().getGameTimeDeltaPartialTick(false));
                ps.popPose();
                drew = true;
                continue;
            }
            BlockPos above = pos
                    .relative(back, PanopticEngineShape.WELL_DEPTH)
                    .above(PanopticEngineShape.HEIGHT);
            int sampled = LevelRenderer.getLightColor(mc.level, above);
            int light = net.minecraft.client.renderer.LightTexture.pack(
                    Math.max(net.minecraft.client.renderer.LightTexture.block(sampled), 9),
                    Math.max(net.minecraft.client.renderer.LightTexture.sky(sampled), 11));
            PanopticTreeRender.draw(engine, event.getPartialTick().getGameTimeDeltaPartialTick(false), ps, buffers,
                    light, Math.sqrt(pos.distToCenterSqr(camera)));
            ps.popPose();
            drew = true;
        }
        var preview = TreeVolume.preview;
        if (preview != null) {
            if (System.currentTimeMillis() > preview.until()) {
                TreeVolume.preview = null;
            } else {
                PoseStack ps = event.getPoseStack();
                ps.pushPose();
                ps.translate(preview.x() - camera.x, preview.y() - camera.y, preview.z() - camera.z);
                String discipline = TreeVolume.discipline != null ? TreeVolume.discipline : "phoenix";
                float clock = (mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20f;
                if (useShader) {
                    shadeTree(shader, ps, 0f, 0f, discipline, preview.growth(), preview.seed(), clock);
                } else {
                    BlockPos at = BlockPos.containing(preview.x(), preview.y() + 2.0, preview.z());
                    int sampled = LevelRenderer.getLightColor(mc.level, at);
                    int light = net.minecraft.client.renderer.LightTexture.pack(
                            Math.max(net.minecraft.client.renderer.LightTexture.block(sampled), 9),
                            Math.max(net.minecraft.client.renderer.LightTexture.sky(sampled), 11));
                    PanopticTreeRender.drawTree(preview.seed(), discipline, preview.growth(), clock, ps, buffers, light,
                            camera.distanceTo(new Vec3(preview.x(), preview.y(), preview.z())));
                }
                ps.popPose();
                drew = true;
            }
        }
        if (restore != null) restore.run();
        if (useShader) SceneDepth.release();
        if (drew) buffers.endBatch(RenderType.entityCutoutNoCull(PanopticTreeRender.texture()));
    }

    private static float[] rgb(int argb) {
        return new float[] { (argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f };
    }

    /**
     * The shader tree. The box round it is 60 blocks across and 56 high, with the ground two blocks above its floor,
     * standing where the old tree stood, at the bottom of the well behind the controller.
     */
    private static void drawShader(net.minecraft.client.renderer.ShaderInstance shader, PanopticEngineMachine engine,
                                   PoseStack ps, net.minecraft.core.Direction back, float partial) {
        float depth = PanopticEngineShape.WELL_DEPTH;
        shadeTree(shader, ps, 0.5f + back.getStepX() * depth, 0.5f + back.getStepZ() * depth,
                TreeVolume.discipline != null ? TreeVolume.discipline : engine.getDiscipline(), engine.shownGrowth(),
                engine.getTreeSeed(), (engine.getOffsetTimer() + partial) / 20f);
    }

    /** The shader tree with its foot at the given place in the pose, however it came to be there. */
    private static void shadeTree(net.minecraft.client.renderer.ShaderInstance shader, PoseStack ps, float footX,
                                  float footZ, String discipline, float growth, long seed, float clock) {
        var params = net.phoenix.conflux.common.panoptic.PanopticTreeModel.params(discipline, growth);
        float k = TreeVolume.size;
        // the ground stays where it was, so the box grows up from it
        var centre = new org.joml.Vector3f(footX, 26f * k, footZ);
        var half = new org.joml.Vector3f(30f * k, 28f * k, 30f * k);
        float seconds = clock * TreeVolume.speed;
        float[] leafA = rgb(params.leafColorA());
        float[] leafB = rgb(params.leafColorB());
        float[] glow = rgb(params.glowColor());
        float[] tint = TreeVolume.colour;
        if (tint != null) {
            leafA = tint;
            leafB = new float[] { tint[0] + (1f - tint[0]) * 0.55f, tint[1] + (1f - tint[1]) * 0.55f,
                    tint[2] + (1f - tint[2]) * 0.55f };
            glow = tint;
        }
        TreeVolume.draw(shader, ps.last().pose(), centre, half, seconds, TreeVolume.power, (seed & 1023L) / 100f, leafA,
                leafB, rgb(params.trunkColor()), glow,
                new float[] { params.glow(), params.height(), params.trunkRadius(), params.leafDensity() },
                new float[] { params.glow(), params.leafFallPerSecond(), 0f, 0f });
    }
}
