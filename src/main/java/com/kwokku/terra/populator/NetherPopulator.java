package com.kwokku.terra.populator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.structure.CustomStructureBuilder;
import com.kwokku.terra.structure.CustomTreeBuilder;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

public class NetherPopulator extends BlockPopulator {

    private final KwokkuTerraPlugin plugin;

    public NetherPopulator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        long seed = worldInfo.getSeed();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        double structFreq = plugin.getPluginConfig().getStructureFrequency();

        for (int i = 0; i < 4; i++) {
            int wx = baseX + 2 + random.nextInt(12);
            int wz = baseZ + 2 + random.nextInt(12);
            int floorY = findNetherFloor(region, wx, wz);
            if (floorY <= 33) continue;

            CustomBiome biome = BiomeSampler.sampleNether(seed, wx, wz);
            switch (biome) {
                case SANGUINE_CANOPY -> CustomTreeBuilder.buildGiantFungus(region, wx, floorY + 1, wz, random,
                        Material.CRIMSON_STEM, Material.NETHER_WART_BLOCK, Material.SHROOMLIGHT);
                case SOULGLASS_EXPANSE -> CustomTreeBuilder.buildCrystalSpike(region, wx, floorY + 1, wz, random,
                        Material.QUARTZ_BLOCK, Material.SOUL_LANTERN);
                case OBSIDIAN_SPIRE_SEA -> CustomTreeBuilder.buildCrystalSpike(region, wx, floorY + 1, wz, random,
                        Material.OBSIDIAN, Material.GLOWSTONE);
                case CINDER_FORGE -> {
                    if (random.nextInt(2) == 0) {
                        CustomTreeBuilder.buildCharredTree(region, wx, floorY + 1, wz, random);
                    }
                }
                default -> {}
            }
        }

        if (structFreq > 0.0 && random.nextDouble() < 0.012 * structFreq) {
            int cx = baseX + 8;
            int cz = baseZ + 8;
            int y = findNetherFloor(region, cx, cz);
            if (y > 35 && y < 86) {
                CustomStructureBuilder.buildNetherCitadel(region, cx, y, cz, random);
            }
        }
    }

    private int findNetherFloor(LimitedRegion region, int x, int z) {
        for (int y = 92; y >= 33; y--) {
            if (!region.isInRegion(x, y, z) || !region.isInRegion(x, y + 1, z)) continue;
            if (region.getType(x, y, z).isSolid() && region.getType(x, y + 1, z) == Material.AIR) {
                return y;
            }
        }
        return -1;
    }
}
