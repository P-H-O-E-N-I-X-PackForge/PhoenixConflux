package net.phoenix.conflux.common.dimension.shaders;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.phoenix.conflux.common.dimension.DisciplineKey;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import org.lwjgl.opengl.GL13;

/**
 * The full-screen post shaders of the discipline worlds: one pass per tick updates their uniforms, one pass after
 * the level draws each of the world's shaders over the frame.
 */
@EventBusSubscriber(modid = "phoenixconflux", value = Dist.CLIENT)
public class ShaderIntegration {

    private enum Profile {

        PHOENIX("phoenix", "phoenix_glow", null),
        SCULK("sculk", "sculk_biolum", "sound_ripples"),
        VOID("void", "void_space", "gravity_bridge"),
        SEALED_A("sealed_a", "neon_glow", "industrial_sky"),
        SEALED_B("sealed_b", "color_inversion", "reality_distortion");

        final String key;
        final String primary;
        final String secondary;

        Profile(String key, String primary, String secondary) {
            this.key = key;
            this.primary = primary;
            this.secondary = secondary;
        }

        static Profile of(Level level) {
            String key = DisciplineKey.of(level);
            for (Profile profile : values()) {
                if (profile.key.equals(key)) return profile;
            }
            return null;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) return;

        ShaderManager shaderManager = ShaderManager.getInstance();
        Profile profile = Profile.of(level);
        if (profile != null) {
            switch (profile) {
                case PHOENIX -> updatePhoenixShaders(shaderManager, level);
                case SCULK -> updateSculkShaders(shaderManager, level, player);
                case VOID -> updateVoidShaders(shaderManager, level, player);
                case SEALED_A -> updateSealedAShaders(shaderManager, level);
                case SEALED_B -> updateSealedBShaders(shaderManager, level, player);
            }
        }

        shaderManager.setUniform("all", "GameTime", level.getGameTime() * 0.05f);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;

        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || !DisciplineKey.isDiscipline(level)) return;
        if (!ClientSetupHandler.areShadersInitialized()) return;

        try {
            Profile profile = Profile.of(level);
            ShaderManager shaderManager = ShaderManager.getInstance();
            if (profile != null) {
                applyShaderEffect(shaderManager, profile.primary, event.getPoseStack());
                if (profile.secondary != null) applyShaderEffect(shaderManager, profile.secondary, event.getPoseStack());
            }
            shaderManager.stopUsingShader();
        } catch (Exception e) {
            System.err.println("[PhoenixConflux] Error applying shaders: " + e.getMessage());
        }
    }

    private static void applyShaderEffect(ShaderManager shaderManager, String shaderName, PoseStack poseStack) {
        CompiledShaderProgram shader = shaderManager.getShader(shaderName);
        if (shader == null || !shader.isValid()) return;

        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();

            RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            RenderSystem.bindTexture(mainTarget.getColorTextureId());

            shader.use();
            shader.setUniform1i("Sampler0", 0);
            poseStack.pushPose();
            shaderManager.getQuadRenderer().render(poseStack);
            poseStack.popPose();

            RenderSystem.disableBlend();
        } catch (Exception e) {
            System.err.println("[PhoenixConflux] Failed to apply shader " + shaderName + ": " + e.getMessage());
        }
    }

    private static void updatePhoenixShaders(ShaderManager manager, Level level) {
        float heat = 0.6f + (float) Math.sin(level.getGameTime() * 0.02f) * 0.4f;
        manager.setUniform("phoenix_glow", "HeatIntensity", heat);
    }

    private static void updateSculkShaders(ShaderManager manager, Level level, Player player) {
        manager.setUniform3f("sculk_biolum", "PlayerPos",
                (float) player.getX(),
                (float) player.getY(),
                (float) player.getZ());

        float soundIntensity = (float) Math.sin(level.getGameTime() * 0.1f) * 0.5f + 0.5f;
        manager.setUniform("sound_ripples", "SoundIntensity", soundIntensity);
    }

    private static void updateVoidShaders(ShaderManager manager, Level level, Player player) {
        manager.setUniform3f("gravity_bridge", "BridgeCenter",
                (float) player.getX(),
                (float) player.getY(),
                (float) player.getZ());

        float bridgePulse = (float) Math.sin(level.getGameTime() * 0.03f) * 0.3f + 0.7f;
        manager.setUniform("gravity_bridge", "BridgeRadius", bridgePulse * 15.0f);
    }

    private static void updateSealedAShaders(ShaderManager manager, Level level) {
        float neonPulse = 0.7f + (float) Math.sin(level.getGameTime() * 0.05f) * 0.3f;
        manager.setUniform("neon_glow", "NeonIntensity", neonPulse);

        manager.setUniform("industrial_sky", "SmogDensity", 0.6f);
    }

    private static void updateSealedBShaders(ShaderManager manager, Level level, Player player) {
        manager.setUniform3f("color_inversion", "InversionZoneCenter",
                (float) player.getX(),
                (float) player.getY(),
                (float) player.getZ());

        float zoneRadius = 15.0f + (float) Math.sin(level.getGameTime() * 0.02f) * 8.0f;
        manager.setUniform("color_inversion", "InversionZoneRadius", zoneRadius);

        float distortionStrength = 0.5f + (float) Math.sin(level.getGameTime() * 0.03f) * 0.3f;
        manager.setUniform("reality_distortion", "DistortionStrength", distortionStrength);
    }
}
