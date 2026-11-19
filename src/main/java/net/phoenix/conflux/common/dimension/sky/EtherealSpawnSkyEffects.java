package net.phoenix.conflux.common.dimension.sky;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/** The sky of the ethereal spawn: the ordinary day sky, without clouds, which the screens there showed through. */
public class EtherealSpawnSkyEffects extends DimensionSpecialEffects {

    public EtherealSpawnSkyEffects() {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor.multiply(brightness * 0.94f + 0.06f, brightness * 0.94f + 0.06f, brightness * 0.91f + 0.09f);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
