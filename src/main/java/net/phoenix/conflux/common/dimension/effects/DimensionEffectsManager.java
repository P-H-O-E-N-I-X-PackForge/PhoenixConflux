package net.phoenix.conflux.common.dimension.effects;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

public class DimensionEffectsManager {

    private static final DimensionEffectsManager INSTANCE = new DimensionEffectsManager();

    private BioluminescentLighting biolumSystem;
    private NeonLightingSystem neonSystem;
    private ParticleEffectSystem particleSystem;
    private PhysicsEffectsSystem physicsSystem;

    public static DimensionEffectsManager getInstance() {
        return INSTANCE;
    }

    public void initializeForDimension(String disciplineId) {
        switch (disciplineId) {
            case "phoenix" -> initializePhoenixEffects();
            case "sculk" -> initializeSculkEffects();
            case "void" -> initializeVoidEffects();
            case "sealed_a" -> initializeSealedAEffects();
            case "sealed_b" -> initializeSealedBEffects();
        }
    }

    private void initializePhoenixEffects() {
        particleSystem = new ParticleEffectSystem.AshRainParticles();
        physicsSystem = new PhysicsEffectsSystem.GravityAnomalies();
    }

    private void initializeSculkEffects() {
        biolumSystem = new BioluminescentLighting();
        particleSystem = new ParticleEffectSystem.SoundRipples();
        physicsSystem = new PhysicsEffectsSystem.SculkTendrilGrowth();
    }

    private void initializeVoidEffects() {
        particleSystem = new ParticleEffectSystem.CosmicDust();
        physicsSystem = new PhysicsEffectsSystem.GravityBridges();
    }

    private void initializeSealedAEffects() {
        neonSystem = new NeonLightingSystem();
        physicsSystem = new PhysicsEffectsSystem.MovingPlatforms();
    }

    private void initializeSealedBEffects() {
        particleSystem = new ParticleEffectSystem.GlitchEffects();
        physicsSystem = new PhysicsEffectsSystem.RealityGlitches();
    }

    public void tick(Level level, @Nullable Player player) {
        if (biolumSystem != null) {
            biolumSystem.update(level, player);
        }
        if (neonSystem != null) {
            neonSystem.update(level, player);
        }
        if (particleSystem != null) {
            particleSystem.update(level, player);
        }
        if (physicsSystem != null) {
            physicsSystem.update(level, player);
        }
    }

    @Nullable
    public BioluminescentLighting getBiolumSystem() {
        return biolumSystem;
    }

    @Nullable
    public NeonLightingSystem getNeonSystem() {
        return neonSystem;
    }

}
