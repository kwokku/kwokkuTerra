package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.populator.NetherPopulator;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/**
 * Dia Nguc kinh di & nguy hiem:
 * - Hem nui da den & bazan sac nhon, cau xuong & da tu nhien bac qua bien dung nham
 * - Thung lung xuong & lua linh hon, vung Crimson mau do tham, ho magma chet choc
 */
public class NetherGenerator extends ChunkGenerator {

    private final KwokkuTerraPlugin plugin;
    private FastNoise cavernNoise;
    private FastNoise shelfNoise;
    private FastNoise zoneNoise;
    private FastNoise detailNoise;
    private long cachedSeed = Long.MIN_VALUE;

    public NetherGenerator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    private synchronized void ensureNoise(long seed) {
        if (this.cachedSeed != seed || this.cavernNoise == null) {
            this.cavernNoise = new FastNoise(seed + 317L);
            this.shelfNoise = new FastNoise(seed + 823L);
            this.zoneNoise = new FastNoise(seed + 1601L);
            this.detailNoise = new FastNoise(seed + 2909L);
            this.cachedSeed = seed;
        }
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
        ensureNoise(worldInfo.getSeed());

        int lavaLevel = 31;
        for (int lx = 0; lx < 16; lx++) {
            int wx = (chunkX << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = (chunkZ << 4) + lz;

                double zone = zoneNoise.fbm2D(wx * 0.0028, wz * 0.0028, 3, 2.05, 0.5);
                double floorWave = shelfNoise.fbm2D(wx * 0.0065, wz * 0.0065, 3, 2.07, 0.5) * 20.0;
                double ceilWave = detailNoise.fbm2D(wx * 0.006, wz * 0.006, 3, 2.05, 0.5) * 16.0;

                int floorTop = (int) Math.round(35 + floorWave);
                int ceilBottom = (int) Math.round(110 - ceilWave);

                for (int y = 0; y < 128; y++) {
                    if (y == 0 || y == 127 || (y <= 3 && random.nextInt(y + 1) == 0) || (y >= 124 && random.nextInt(128 - y) == 0)) {
                        chunkData.setBlock(lx, y, lz, Material.BEDROCK);
                        continue;
                    }

                    double caveBig = cavernNoise.noise3D(wx * 0.013, y * 0.020, wz * 0.013);
                    double caveDetail = cavernNoise.noise3D(wx * 0.034, y * 0.046, wz * 0.034);
                    boolean isBridge = y >= 54 && y <= 62 && Math.abs(shelfNoise.noise2D(wx * 0.011, wz * 0.011)) < 0.05;

                    boolean solid = (y <= floorTop) || (y >= ceilBottom) || isBridge || (caveBig * 0.78 + caveDetail * 0.34 > 0.27);

                    if (solid) {
                        Material block;
                        if (zone > 0.24) {
                            // Vuc Den & Gilded Blackstone
                            block = (y >= floorTop - 3 && random.nextInt(15) == 0) ? Material.GILDED_BLACKSTONE : Material.BLACKSTONE;
                        } else if (zone < -0.22) {
                            // Thung lung Xuong & Linh Hon kinh di
                            if (y >= floorTop - 1 && y <= floorTop + 2) {
                                block = (random.nextInt(6) == 0) ? Material.SOUL_SAND : Material.SOUL_SOIL;
                            } else {
                                block = Material.BASALT;
                            }
                        } else if (zone > 0.02 && y == floorTop && y > lavaLevel + 1) {
                            // Rung Mau Tham & Nam Ma
                            block = (detailNoise.noise2D(wx * 0.014, wz * 0.014) > -0.1) ? Material.CRIMSON_NYLIUM : Material.WARPED_NYLIUM;
                        } else if (y <= lavaLevel + 3 && y >= lavaLevel - 1 && random.nextInt(3) == 0) {
                            block = Material.MAGMA_BLOCK;
                        } else {
                            block = Material.NETHERRACK;
                        }
                        chunkData.setBlock(lx, y, lz, block);
                    } else if (y <= lavaLevel) {
                        chunkData.setBlock(lx, y, lz, Material.LAVA);
                    }
                }
            }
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
        return true;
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
        return List.of(new NetherPopulator());
    }
}
