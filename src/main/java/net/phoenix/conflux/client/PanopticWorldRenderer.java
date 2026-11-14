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
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        boolean drew = false;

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
        if (drew) buffers.endBatch(RenderType.entityCutoutNoCull(PanopticTreeRender.texture()));
    }
}
