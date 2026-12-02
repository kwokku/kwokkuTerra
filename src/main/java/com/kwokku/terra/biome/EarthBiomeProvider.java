package com.kwokku.terra.biome;

import com.kwokku.terra.KwokkuTerraPlugin;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class EarthBiomeProvider extends BiomeProvider {

    private static final List<Biome> ALL_BIOMES;

    static {
        Set<Biome> set = new LinkedHashSet<>(List.of(
                Biome.OCEAN,
                Biome.DEEP_OCEAN,
                Biome.WARM_OCEAN,
                Biome.FROZEN_OCEAN,
                Biome.BEACH,
                Biome.SNOWY_BEACH,
                Biome.RIVER,
                Biome.FROZEN_RIVER,
                Biome.PLAINS,
                Biome.SUNFLOWER_PLAINS,
                Biome.SAVANNA,
                Biome.DESERT,
                Biome.BADLANDS,
                Biome.ERODED_BADLANDS,
                Biome.FOREST,
                Biome.FLOWER_FOREST,
                Biome.BIRCH_FOREST,
                Biome.DARK_FOREST,
                Biome.CHERRY_GROVE,
                Biome.JUNGLE,
                Biome.SWAMP,
                Biome.MANGROVE_SWAMP,
                Biome.TAIGA,
                Biome.SNOWY_TAIGA,
                Biome.SNOWY_PLAINS,
                Biome.ICE_SPIKES,
                Biome.MEADOW,
                Biome.GROVE,
                Biome.SNOWY_SLOPES,
                Biome.STONY_PEAKS,
                Biome.JAGGED_PEAKS,
                Biome.FROZEN_PEAKS,
                Biome.LUSH_CAVES
        ));
        for (CustomBiome cb : CustomBiome.values()) {
            if (cb.getDimension() == CustomBiome.DimensionType.OVERWORLD) {
                set.add(cb.getVanillaBiome());
            }
        }
        ALL_BIOMES = new ArrayList<>(set);
    }

    private final KwokkuTerraPlugin plugin;
    private EarthClimate climate;
    private long cachedSeed = Long.MIN_VALUE;

    public EarthBiomeProvider(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    private synchronized EarthClimate getClimate(long seed) {
        if (this.climate == null || this.cachedSeed != seed) {
            this.climate = new EarthClimate(seed);
            this.cachedSeed = seed;
        }
        return this.climate;
    }

    @Override
    public Biome getBiome(WorldInfo worldInfo, int x, int y, int z) {
        EarthClimate c = getClimate(worldInfo.getSeed());
        EarthClimate.Sample s = c.sample(
                x, z,
                plugin.getPluginConfig().getSeaLevel(),
                plugin.getPluginConfig().getBaseHeight(),
                plugin.getPluginConfig().getMountainBoost(),
                plugin.getPluginConfig().getDeepOceanDepth(),
                plugin.getPluginConfig().isRiversEnabled(),
                plugin.getPluginConfig().isClassicBiomesMerged(),
                plugin.getPluginConfig().isExoticBiomesEnabled(),
                plugin.getPluginConfig().getExoticBiomeRarity()
        );
        return s.biome();
    }

    @Override
    public List<Biome> getBiomes(WorldInfo worldInfo) {
        return ALL_BIOMES;
    }
}
