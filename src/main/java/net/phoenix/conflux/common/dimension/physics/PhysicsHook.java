package net.phoenix.conflux.common.dimension.physics;

import net.phoenix.conflux.common.dimension.DisciplineChunkGenerator;
import net.phoenix.conflux.common.dimension.DisciplineKey;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = "phoenixconflux")
public class PhysicsHook {

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        event.getServer().getAllLevels().forEach(level -> {
            if (level.getChunkSource()
                    .getGenerator() instanceof DisciplineChunkGenerator generator) {
                generator.tickLandformPhysics(level);
            }
            applyPhysicsToLevel(level);
        });
    }

    private static void applyPhysicsToLevel(Level level) {
        String dimensionId = DisciplineKey.of(level);

        PhysicsRegistry registry = PhysicsRegistry.getInstance();
        var gravityZones = registry.getGravityZones(dimensionId);
        var platforms = registry.getPlatforms(dimensionId);

        if (gravityZones.isEmpty() && platforms.isEmpty()) {
            return;
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.getAllEntities().forEach(entity -> {
                applyGravityZones(entity, gravityZones);
                applyMovingPlatforms(entity, platforms);
            });
        }
    }

    static void applyPhysicsToEntity(Entity entity, Level level) {
        String dimensionId = DisciplineKey.of(level);

        PhysicsRegistry registry = PhysicsRegistry.getInstance();
        var gravityZones = registry.getGravityZones(dimensionId);
        var platforms = registry.getPlatforms(dimensionId);

        applyGravityZones(entity, gravityZones);
        applyMovingPlatforms(entity, platforms);
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> IGNORES_PHYSICS = net.minecraft.tags.TagKey
            .create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("phoenixconflux",
                            "ignores_conflux_physics"));

    public static boolean exempt(Entity entity) {
        if (entity.getType().is(IGNORES_PHYSICS)) return true;
        Entity vehicle = entity.getVehicle();
        return vehicle != null && vehicle.getType().is(IGNORES_PHYSICS);
    }

    private static void applyGravityZones(Entity entity, java.util.List<GravityZone> zones) {
        if (exempt(entity)) return;
        float maxMultiplier = 1.0f;

        for (GravityZone zone : zones) {
            float multiplier = zone.getGravityMultiplierForEntity(entity);
            if (multiplier < maxMultiplier) {
                maxMultiplier = multiplier;
            }
        }

        if (maxMultiplier < 1.0f) {
            applyGravityModifier(entity, maxMultiplier);
        }
    }

    private static void applyGravityModifier(Entity entity, float gravityMultiplier) {
        if (entity.onGround() && gravityMultiplier > 0.8f) {
            return;
        }

        Vec3 velocity = entity.getDeltaMovement();
        double newY = velocity.y * gravityMultiplier;

        newY = Math.max(newY, -0.5);

        entity.setDeltaMovement(velocity.x, newY, velocity.z);
    }

    private static void applyMovingPlatforms(Entity entity, java.util.List<MovingPlatform> platforms) {
        if (exempt(entity)) return;
        for (MovingPlatform platform : platforms) {
            if (platform.isEntityOnPlatform(entity)) {
                platform.applyVelocity(entity);
            }
        }
    }

}
