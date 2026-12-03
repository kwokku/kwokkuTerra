package com.kwokku.terra.biome;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class KwokkuBiomeProvider extends BiomeProvider {

    private final CustomBiome.DimensionType dimension;
    private final List<Biome> cachedBiomes;

    public KwokkuBiomeProvider(CustomBiome.DimensionType dimension) {
        this.dimension = dimension;
        Set<Biome> set = new LinkedHashSet<>();
        if (dimension == CustomBiome.DimensionType.END) {
            // CRITICAL: Keep vanilla THE_END biome on the main island so all 10 Obsidian Pillars & Ender Crystals generate!
            set.add(Biome.THE_END);
        }
        for (CustomBiome cb : CustomBiome.values()) {
            if (cb.getDimension() == dimension) {
                set.add(cb.getVanillaBiome());
            }
        }
        this.cachedBiomes = new ArrayList<>(set);
    }

    @Override
    public Biome getBiome(WorldInfo worldInfo, int x, int y, int z) {
        if (dimension == CustomBiome.DimensionType.END) {
            // Main Dragon Arena radius (~220 blocks) MUST stay THE_END so End Spikes generate naturally
            if ((long) x * x + (long) z * z <= 220L * 220L) {
                return Biome.THE_END;
            }
        }
        return BiomeSampler.sample(dimension, worldInfo.getSeed(), x, z).getVanillaBiome();
    }

    @Override
    public List<Biome> getBiomes(WorldInfo worldInfo) {
        return cachedBiomes;
    }
}
