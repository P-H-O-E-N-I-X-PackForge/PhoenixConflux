package net.phoenix.conflux.worldgen;

@FunctionalInterface
public interface TerrainSampler {

    double sample(int x, int y, int z);
}
