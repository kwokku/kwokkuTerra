package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.populator.EndPopulator;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class EndGenerator extends ChunkGenerator {

    private final KwokkuTerraPlugin plugin;
    private final BiomeProvider biomeProvider;

    public EndGenerator(KwokkuTerraPlugin plugin, BiomeProvider biomeProvider) {
        this.plugin = plugin;
        this.biomeProvider = biomeProvider;
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunk) {
        long seed = worldInfo.getSeed();
        int s = (int) (seed ^ (seed >>> 32)) + 31337;
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                double distSq = (double) wx * wx + (double) wz * wz;

                if (distSq < 115.0 * 115.0) {
                    generateMainIslandColumn(s, wx, wz, lx, lz, Math.sqrt(distSq), chunk);
                    continue;
                }
                if (distSq < 200.0 * 200.0) {
                    double ring = FastNoise.noise2D(s + 99, wx * 0.04, wz * 0.04);
                    if (ring > 0.58) {
                        for (int y = 58; y <= 63; y++) {
                            chunk.setBlock(lx, y, lz, y == 63 ? Material.PURPUR_BLOCK : Material.OBSIDIAN);
                        }
                    }
                    continue;
                }

                CustomBiome biome = BiomeSampler.sampleEnd(seed, wx, wz);
                generateOuterIslandColumn(s, biome, wx, wz, lx, lz, chunk);
            }
        }
    }

    private void generateMainIslandColumn(int s, int wx, int wz, int lx, int lz,
                                          double dist, ChunkData chunk) {
        double edgeNoise = FastNoise.fbm2D(s + 41, wx * 0.025, wz * 0.025, 2, 2.0, 0.5) * 14.0;
        double effectiveRadius = 96.0 + edgeNoise;
        if (dist > effectiveRadius) return;

        double falloff = FastNoise.smoothstep(effectiveRadius, 18.0, dist);
        int topY = 60 + (int) (falloff * 6.0 + FastNoise.noise2D(s + 73, wx * 0.04, wz * 0.04) * 3.0);
        int bottomY = 54 - (int) (falloff * 28.0);

        for (int y = bottomY; y <= topY; y++) {
            Material mat = Material.END_STONE;
            if (y == topY && dist > 38 && dist < 44) {
                mat = Material.END_STONE_BRICKS;
            } else if (y == topY && dist > 72 && dist < 76) {
                mat = Material.PURPUR_BLOCK;
            } else if (y == bottomY && FastNoise.hashDouble(s, wx, wz) < 0.15) {
                mat = Material.AMETHYST_BLOCK;
            }
            chunk.setBlock(lx, y, lz, mat);
        }
    }

    private void generateOuterIslandColumn(int s, CustomBiome biome, int wx, int wz,
                                           int lx, int lz, ChunkData chunk) {
        double primary = FastNoise.warpedFbm2D(s + 301, wx * 0.0085, wz * 0.0085, 0.45, 3);
        double secondary = FastNoise.fbm2D(s + 601, wx * 0.015 + 11.2, wz * 0.015 - 7.3, 2, 2.0, 0.5);

        if (primary > 0.12) {
            double strength = FastNoise.smoothstep(0.12, 0.55, primary);
            int centerY = biome.getBaseHeight()
                    + (int) (FastNoise.noise2D(s + 409, wx * 0.005, wz * 0.005) * biome.getHeightVariation());
            int topThick = 2 + (int) (strength * 10.0);
            int tail = 5 + (int) (strength * 28.0 * (0.5 + 0.5 * FastNoise.ridged2D(s + 433, wx * 0.045, wz * 0.045, 2)));

            int topY = centerY + topThick;
            int botY = centerY - tail;
            for (int y = botY; y <= topY; y++) {
                chunk.setBlock(lx, y, lz, pickEndBlock(biome, s, wx, y, wz, y == topY, y <= botY + 2));
            }
        }

        if (secondary > 0.42) {
            double st = FastNoise.smoothstep(0.42, 0.68, secondary);
            int highCenter = 128 + (int) (FastNoise.noise2D(s + 719, wx * 0.01, wz * 0.01) * 18.0);
            int topY = highCenter + 2 + (int) (st * 5.0);
            int botY = highCenter - 4 - (int) (st * 16.0);
            for (int y = botY; y <= topY; y++) {
                Material m = (y == topY) ? Material.END_STONE_BRICKS
                        : (y <= botY + 1 ? Material.AMETHYST_BLOCK : Material.OBSIDIAN);
                chunk.setBlock(lx, y, lz, m);
            }
        }
    }

    private Material pickEndBlock(CustomBiome biome, int s, int wx, int y, int wz,
                                  boolean isTop, boolean isTail) {
        if (isTail) {
            return switch (biome) {
                case VOID_GLASS_SPIRES -> Material.PRISMARINE;
                case STARLIGHT_ARCHIPELAGO -> Material.AMETHYST_BLOCK;
                default -> Material.OBSIDIAN;
            };
        }
        if (isTop) {
            return biome.getTopBlock();
        }
        return switch (biome) {
            case VOID_GLASS_SPIRES -> (FastNoise.hashDouble(s + y, wx, wz) < 0.25)
                    ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN;
            case CHORUS_NEBULA -> (y % 5 == 0) ? Material.PURPUR_BLOCK : Material.END_STONE;
            case ASTRAL_RUINS_SHELF -> (y % 4 == 0) ? Material.QUARTZ_BLOCK : Material.END_STONE_BRICKS;
            default -> Material.END_STONE;
        };
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return biomeProvider;
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(World world) {
        return Collections.singletonList(new EndPopulator(plugin));
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 0.5, world.getHighestBlockYAt(0, 0) + 1.5, 0.5);
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return false; }
    @Override public boolean shouldGenerateMobs() { return plugin.getPluginConfig().isVanillaMobs(); }
    @Override public boolean shouldGenerateStructures() { return plugin.getPluginConfig().isVanillaStructures(); }
}
