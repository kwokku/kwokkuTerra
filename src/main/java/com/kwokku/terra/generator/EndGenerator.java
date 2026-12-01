package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.populator.EndPopulator;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

public class EndGenerator extends ChunkGenerator {

    private final KwokkuTerraPlugin plugin;
    private FastNoise islandNoise;
    private FastNoise biomeNoise;
    private FastNoise topNoise;
    private FastNoise spireNoise;
    private long cachedSeed = Long.MIN_VALUE;

    public EndGenerator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    private synchronized void ensureNoise(long seed) {
        if (this.cachedSeed != seed || this.islandNoise == null) {
            this.islandNoise = new FastNoise(seed + 421L);
            this.biomeNoise = new FastNoise(seed + 911L);
            this.topNoise = new FastNoise(seed + 1877L);
            this.spireNoise = new FastNoise(seed + 3329L);
            this.cachedSeed = seed;
        }
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
        ensureNoise(worldInfo.getSeed());
        boolean openArena = plugin.getPluginConfig().isEndOpenDragonArena();

        for (int lx = 0; lx < 16; lx++) {
            int wx = (chunkX << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = (chunkZ << 4) + lz;

                double dist = Math.hypot(wx, wz);
                if (dist < 145.0) {
                    generateOpenDragonIsland(lx, lz, wx, wz, dist, openArena, chunkData);
                } else if (dist >= 760.0) {
                    generateOuterEndArchipelago(lx, lz, wx, wz, random, chunkData);
                } else if (dist > 200.0 && dist < 720.0) {
                    double hopIsland = islandNoise.fbm2D(wx * 0.015, wz * 0.015, 3, 2.0, 0.5);
                    if (hopIsland > 0.34) {
                        int topY = (int) Math.round(62 + topNoise.fbm2D(wx * 0.025, wz * 0.025, 2, 2.0, 0.5) * 14.0);
                        int thick = (int) Math.round((hopIsland - 0.34) * 38.0) + 5;
                        for (int y = Math.max(22, topY - thick); y <= topY; y++) {
                            chunkData.setBlock(lx, y, lz, Material.END_STONE);
                        }
                    }
                }
            }
        }
    }

    private void generateOpenDragonIsland(int lx, int lz, int wx, int wz, double dist, boolean openArena, ChunkData chunkData) {
        double edgeWave = islandNoise.fbm2D(wx * 0.02, wz * 0.02, 3, 2.0, 0.5) * 12.0;
        double effDist = dist + edgeWave;
        if (effDist > 128.0) return;

        int topY;
        int bottomY;
        if (!openArena) {
            topY = 60;
            bottomY = Math.max(18, (int) (35 + effDist * 0.16));
        } else {
            double rimRise = FastNoise.smoothstep(78.0, 124.0, effDist) * 7.0;
            double gentleWave = topNoise.fbm2D(wx * 0.018, wz * 0.018, 2, 2.0, 0.5) * 2.5;
            topY = (int) Math.round(62 + rimRise + gentleWave);
            bottomY = Math.max(18, (int) (34 + effDist * 0.14));
        }

        for (int y = bottomY; y <= topY; y++) {
            chunkData.setBlock(lx, y, lz, Material.END_STONE);
        }
    }

    private void generateOuterEndArchipelago(int lx, int lz, int wx, int wz, Random random, ChunkData chunkData) {
        double field = islandNoise.fbm2D(wx * 0.0038, wz * 0.0038, 4, 2.08, 0.5);
        double sub = topNoise.fbm2D(wx * 0.011, wz * 0.011, 3, 2.03, 0.5);
        double density = field * 0.85 + sub * 0.35 - 0.11;
        if (density <= 0.0) return;

        double zone = biomeNoise.fbm2D(wx * 0.0018, wz * 0.0018, 3, 2.05, 0.5);
        double elevationShift = biomeNoise.fbm2D((wx + 4096) * 0.0022, (wz - 4096) * 0.0022, 3, 2.0, 0.5) * 30.0;
        double ridge = spireNoise.ridged2D(wx * 0.014, wz * 0.014, 3);

        int baseTop = (int) Math.round(64 + elevationShift + density * 22.0);
        if (zone > 0.25 || zone < -0.25) {
            baseTop += (int) Math.round(ridge * 18.0 * density);
        }

        int topY = Math.max(38, Math.min(134, baseTop));
        int rootDepth = (int) Math.round(12 + density * 40.0 + ridge * 14.0);
        int bottomY = Math.max(12, topY - rootDepth);

        for (int y = bottomY; y <= topY; y++) {
            Material mat;
            if (zone > 0.25) {
                if (y == topY) {
                    mat = (ridge > 0.54) ? Material.AMETHYST_BLOCK : (random.nextInt(4) == 0 ? Material.CALCITE : Material.END_STONE);
                } else if (y >= topY - 2) {
                    mat = Material.CALCITE;
                } else {
                    mat = Material.END_STONE;
                }
            } else if (zone < -0.25) {
                if (y == topY) {
                    mat = (random.nextInt(5) == 0) ? Material.CRYING_OBSIDIAN : Material.END_STONE;
                } else if (y >= topY - 2) {
                    mat = Material.BLACKSTONE;
                } else {
                    mat = Material.END_STONE;
                }
            } else if (zone >= 0.0) {
                if (y == topY) {
                    mat = (sub > 0.06) ? Material.WARPED_NYLIUM : Material.END_STONE;
                } else {
                    mat = Material.END_STONE;
                }
            } else {
                if (y == topY) {
                    mat = ((wx + wz) % 6 == 0) ? Material.PURPUR_BLOCK : Material.END_STONE;
                } else {
                    mat = Material.END_STONE;
                }
            }
            chunkData.setBlock(lx, y, lz, mat);
        }
    }

    @Override
    public boolean shouldGenerateNoise() {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface() {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return true;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return true;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return true;
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(org.bukkit.World world) {
        return List.of(new EndPopulator());
    }
}
