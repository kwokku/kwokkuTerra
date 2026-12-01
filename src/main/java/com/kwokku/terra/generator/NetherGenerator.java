package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.populator.NetherPopulator;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class NetherGenerator extends ChunkGenerator {

    private final KwokkuTerraPlugin plugin;
    private final BiomeProvider biomeProvider;

    public NetherGenerator(KwokkuTerraPlugin plugin, BiomeProvider biomeProvider) {
        this.plugin = plugin;
        this.biomeProvider = biomeProvider;
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunk) {
        long seed = worldInfo.getSeed();
        int s = (int) (seed ^ (seed >>> 32)) + 6661;
        int lavaLevel = 32;
        int ceilingMax = Math.min(127, worldInfo.getMaxHeight() - 1);
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                CustomBiome biome = BiomeSampler.sampleNether(seed, wx, wz);

                double continent = FastNoise.warpedFbm2D(s + 101, wx * 0.008, wz * 0.008, 0.6, 3);
                double ridge = FastNoise.ridged2D(s + 202, wx * 0.015, wz * 0.015, 2);
                double ceilNoise = FastNoise.fbm2D(s + 303, wx * 0.014, wz * 0.014, 2, 2.0, 0.5);

                int floorY;
                switch (biome) {
                    case OBSIDIAN_SPIRE_SEA -> {
                        double spireCell = FastNoise.voronoiF1(s + 404, wx * 0.032, wz * 0.032);
                        double spire = FastNoise.smoothstep(0.42, 0.14, spireCell) * 52.0;
                        floorY = (int) (24 + continent * 16 + spire);
                    }
                    case SANGUINE_CANOPY -> {
                        double raw = 44 + continent * 22 + ridge * 16;
                        floorY = (int) (Math.floor(raw / 6.0) * 6.0);
                    }
                    case SOULGLASS_EXPANSE -> {
                        floorY = (int) (40 + continent * 18 + ridge * 12);
                    }
                    default -> {
                        double raw = 38 + continent * 20 + ridge * 24;
                        floorY = (int) (Math.floor(raw / 5.0) * 5.0);
                    }
                }
                floorY = (int) FastNoise.clamp(floorY, 12, 88);

                double stalactite = FastNoise.smoothstep(0.32, 0.12, FastNoise.voronoiF1(s + 505, wx * 0.04, wz * 0.04)) * 22.0;
                int ceilingY = (int) FastNoise.clamp(112 + ceilNoise * 10 - stalactite, floorY + 14, ceilingMax - 3);

                for (int y = 1; y < ceilingMax; y++) {
                    boolean isFloor = (y <= floorY);
                    boolean isCeiling = (y >= ceilingY);
                    boolean isBridge = false;

                    if (!isFloor && !isCeiling && y > lavaLevel + 6 && y < ceilingY - 8) {
                        double arch = FastNoise.fbm3D(s + 707, wx * 0.025, y * 0.045, wz * 0.025, 2);
                        if (arch > 0.56) {
                            isBridge = true;
                        }
                    }

                    if (isFloor || isCeiling || isBridge) {
                        Material block = pickNetherBlock(biome, s, wx, y, wz, y == floorY, isCeiling);
                        chunk.setBlock(lx, y, lz, block);
                    } else if (y <= lavaLevel) {
                        chunk.setBlock(lx, y, lz, Material.LAVA);
                    }
                }
            }
        }
    }

    private Material pickNetherBlock(CustomBiome biome, int s, int wx, int y, int wz,
                                     boolean isSurface, boolean isCeiling) {
        if (isSurface && y > 32) {
            return biome.getTopBlock();
        }
        int h = FastNoise.hash3(s + 999, wx, y, wz) & 0xFFFF;
        if (!isSurface && !isCeiling && y >= 8 && y <= 24 && h < 22) {
            return Material.ANCIENT_DEBRIS;
        }
        if (h < 180) {
            return Material.NETHER_QUARTZ_ORE;
        }
        if (h < 280) {
            return Material.NETHER_GOLD_ORE;
        }
        if (isCeiling && h < 420) {
            return Material.GLOWSTONE;
        }

        return switch (biome) {
            case OBSIDIAN_SPIRE_SEA -> (h % 5 == 0) ? Material.OBSIDIAN : Material.BLACKSTONE;
            case SANGUINE_CANOPY -> Material.NETHERRACK;
            case SOULGLASS_EXPANSE -> (y < 46 && !isCeiling) ? Material.SOUL_SOIL : Material.BASALT;
            default -> (h % 6 == 0) ? Material.MAGMA_BLOCK : Material.BLACKSTONE;
        };
    }

    @Override
    public void generateBedrock(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunk) {
        int ceil = Math.min(127, worldInfo.getMaxHeight() - 1);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                chunk.setBlock(x, 0, z, Material.BEDROCK);
                chunk.setBlock(x, ceil, z, Material.BEDROCK);
                for (int i = 1; i <= 3; i++) {
                    if (random.nextInt(i + 1) == 0) chunk.setBlock(x, i, z, Material.BEDROCK);
                    if (random.nextInt(i + 1) == 0) chunk.setBlock(x, ceil - i, z, Material.BEDROCK);
                }
            }
        }
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return biomeProvider;
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(World world) {
        return Collections.singletonList(new NetherPopulator(plugin));
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return false; }
    @Override public boolean shouldGenerateMobs() { return plugin.getPluginConfig().isVanillaMobs(); }
    @Override public boolean shouldGenerateStructures() { return plugin.getPluginConfig().isVanillaStructures(); }
}
