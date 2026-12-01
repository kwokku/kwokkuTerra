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

public class EndPopulator extends BlockPopulator {

    private final KwokkuTerraPlugin plugin;

    public EndPopulator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        long seed = worldInfo.getSeed();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        double structFreq = plugin.getPluginConfig().getStructureFrequency();

        if ((long) baseX * baseX + (long) baseZ * baseZ < 190L * 190L) {
            return;
        }

        for (int i = 0; i < 4; i++) {
            int wx = baseX + 2 + random.nextInt(12);
            int wz = baseZ + 2 + random.nextInt(12);
            int topY = findEndTop(region, wx, wz);
            if (topY < 30) continue;

            CustomBiome biome = BiomeSampler.sampleEnd(seed, wx, wz);
            switch (biome) {
                case CHORUS_NEBULA -> CustomTreeBuilder.buildGiantFungus(region, wx, topY + 1, wz, random,
                        Material.PURPUR_PILLAR, Material.MAGENTA_STAINED_GLASS, Material.END_ROD);
                case VOID_GLASS_SPIRES -> CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                        Material.OBSIDIAN, Material.SEA_LANTERN);
                case STARLIGHT_ARCHIPELAGO -> CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                        Material.AMETHYST_BLOCK, Material.END_ROD);
                case ASTRAL_RUINS_SHELF -> {
                    if (random.nextInt(2) == 0) {
                        CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                                Material.QUARTZ_PILLAR, Material.SEA_LANTERN);
                    }
                }
                default -> {}
            }
        }

        if (structFreq > 0.0 && random.nextDouble() < 0.015 * structFreq) {
            int cx = baseX + 8;
            int cz = baseZ + 8;
            int y = findEndTop(region, cx, cz);
            if (y > 45 && y < 140) {
                CustomStructureBuilder.buildAstralObservatory(region, cx, y, cz, random);
            }
        }
    }

    private int findEndTop(LimitedRegion region, int x, int z) {
        for (int y = 160; y >= 35; y--) {
            if (!region.isInRegion(x, y, z) || !region.isInRegion(x, y + 1, z)) continue;
            if (region.getType(x, y, z).isSolid() && region.getType(x, y + 1, z) == Material.AIR) {
                return y;
            }
        }
        return -1;
    }
}
