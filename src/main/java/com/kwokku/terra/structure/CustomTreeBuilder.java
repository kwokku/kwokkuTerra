package com.kwokku.terra.structure;

import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

public final class CustomTreeBuilder {

    private CustomTreeBuilder() {}

    private static void setSafe(LimitedRegion r, int x, int y, int z, Material mat) {
        if (!r.isInRegion(x, y, z)) return;
        Material cur = r.getType(x, y, z);
        if (cur == Material.AIR || cur == Material.CAVE_AIR || cur == Material.SNOW
                || cur == CompatUtils.shortGrass() || cur == Material.TALL_GRASS) {
            r.setType(x, y, z, mat);
        }
    }

    private static void setLeaf(LimitedRegion r, int x, int y, int z, Material leafMat) {
        if (!r.isInRegion(x, y, z)) return;
        Material cur = r.getType(x, y, z);
        if (cur != Material.AIR && cur != Material.CAVE_AIR) return;
        try {
            BlockData data = Bukkit.createBlockData(leafMat);
            if (data instanceof Leaves leaves) {
                leaves.setPersistent(true);
            }
            r.setBlockData(x, y, z, data);
        } catch (Throwable e) {
            r.setType(x, y, z, leafMat);
        }
    }

    public static void buildSakuraTree(LimitedRegion r, int x, int y, int z, Random rand) {
        Material log = CompatUtils.cherryLog();
        Material leaf = CompatUtils.cherryLeaves();
        int height = 7 + rand.nextInt(5);
        int leanX = rand.nextBoolean() ? 1 : -1;
        int leanZ = rand.nextInt(3) - 1;

        int cx = x;
        int cz = z;
        setSafe(r, x + 1, y, z, log);
        setSafe(r, x - 1, y, z, log);
        setSafe(r, x, y, z + 1, log);

        for (int i = 0; i < height; i++) {
            if (i > 2 && rand.nextInt(3) == 0) cx += leanX;
            if (i > 3 && rand.nextInt(3) == 0) cz += leanZ;
            setSafe(r, cx, y + i, cz, log);
            if (i < 3) setSafe(r, cx + leanX, y + i, cz, log);
        }

        buildCanopyCloud(r, cx, y + height, cz, 4, 2, leaf, rand);
        buildCanopyCloud(r, cx + leanX * 2, y + height - 1, cz + leanZ * 2, 3, 2, leaf, rand);
        buildCanopyCloud(r, cx - leanX * 2, y + height - 2, cz - leanZ, 3, 2, leaf, rand);

        if (rand.nextInt(3) == 0) {
            setSafe(r, cx + leanX, y + height - 3, cz, Material.LANTERN);
        }
    }

    public static void buildCrystalTree(LimitedRegion r, int x, int y, int z, Random rand) {
        int height = 8 + rand.nextInt(6);
        for (int i = 0; i < height; i++) {
            setSafe(r, x, y + i, z, Material.WARPED_STEM);
            if (i < 2) {
                setSafe(r, x + 1, y + i, z, Material.WARPED_STEM);
                setSafe(r, x, y + i, z + 1, Material.WARPED_STEM);
            }
        }
        setSafe(r, x, y + height - 1, z, Material.SEA_LANTERN);
        buildCanopyCloud(r, x, y + height, z, 4, 3, Material.WARPED_WART_BLOCK, rand);

        for (int i = 0; i < 6; i++) {
            int dx = rand.nextInt(7) - 3;
            int dz = rand.nextInt(7) - 3;
            int dropLen = 1 + rand.nextInt(3);
            for (int d = 1; d <= dropLen; d++) {
                setSafe(r, x + dx, y + height - 1 - d, z + dz,
                        d == dropLen ? Material.AMETHYST_CLUSTER : Material.AMETHYST_BLOCK);
            }
        }
    }

    public static void buildAncientSpireTree(LimitedRegion r, int x, int y, int z, Random rand) {
        int height = 9 + rand.nextInt(7);
        int cx = x, cz = z;
        for (int i = 0; i < height; i++) {
            setSafe(r, cx, y + i, cz, Material.SPRUCE_LOG);
            if (i == height / 2) {
                cx += rand.nextInt(3) - 1;
                cz += rand.nextInt(3) - 1;
            }
            if (i > 3 && i % 3 == 0) {
                int rad = Math.max(2, 4 - (i - 3) / 3);
                buildCanopyCloud(r, cx, y + i, cz, rad, 1, Material.AZALEA_LEAVES, rand);
            }
        }
        buildCanopyCloud(r, cx, y + height, cz, 3, 2, Material.FLOWERING_AZALEA_LEAVES, rand);
    }

    public static void buildMireMegatree(LimitedRegion r, int x, int y, int z, Random rand) {
        int height = 8 + rand.nextInt(5);
        int[][] dirs = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int[] d : dirs) {
            setSafe(r, x + d[0], y - 1, z + d[1], Material.MANGROVE_ROOTS);
            setSafe(r, x + d[0], y, z + d[1], Material.MANGROVE_LOG);
            setSafe(r, x + d[0] / 2, y + 1, z + d[1] / 2, Material.MANGROVE_LOG);
            setSafe(r, x + d[0] / 2, y + 2, z + d[1] / 2, Material.MANGROVE_LOG);
        }
        for (int i = 2; i < height; i++) {
            setSafe(r, x, y + i, z, Material.MANGROVE_LOG);
            setSafe(r, x + 1, y + i, z, Material.MANGROVE_LOG);
        }
        buildCanopyCloud(r, x, y + height, z, 5, 2, Material.MANGROVE_LEAVES, rand);
        setSafe(r, x + 2, y + height - 2, z, Material.SHROOMLIGHT);
        setSafe(r, x - 2, y + height - 2, z + 1, Material.SHROOMLIGHT);
    }

    public static void buildCharredTree(LimitedRegion r, int x, int y, int z, Random rand) {
        int height = 5 + rand.nextInt(5);
        for (int i = 0; i < height; i++) {
            setSafe(r, x, y + i, z, Material.BASALT);
        }
        for (int b = 0; b < 3; b++) {
            int dx = rand.nextBoolean() ? 1 : -1;
            int dz = rand.nextBoolean() ? 1 : -1;
            int by = y + 3 + rand.nextInt(Math.max(1, height - 3));
            setSafe(r, x + dx, by, z, Material.BASALT);
            setSafe(r, x + dx * 2, by + 1, z + dz, Material.BASALT);
            if (rand.nextBoolean()) {
                setSafe(r, x + dx * 2, by + 2, z + dz, Material.MAGMA_BLOCK);
            }
        }
    }

    public static void buildCrystalSpike(LimitedRegion r, int x, int y, int z, Random rand,
                                         Material body, Material core) {
        int height = 6 + rand.nextInt(9);
        double leanX = (rand.nextDouble() - 0.5) * 0.65;
        double leanZ = (rand.nextDouble() - 0.5) * 0.65;
        for (int i = 0; i < height; i++) {
            int cx = x + (int) Math.round(i * leanX);
            int cz = z + (int) Math.round(i * leanZ);
            int rad = (i < height / 3) ? 2 : (i < (height * 2) / 3 ? 1 : 0);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx * dx + dz * dz <= rad * rad) {
                        Material mat = (dx == 0 && dz == 0 && i % 2 == 0) ? core : body;
                        setSafe(r, cx + dx, y + i, cz + dz, mat);
                    }
                }
            }
        }
    }

    public static void buildGiantFungus(LimitedRegion r, int x, int y, int z, Random rand,
                                        Material stem, Material cap, Material glow) {
        int height = 7 + rand.nextInt(8);
        for (int i = 0; i < height; i++) {
            setSafe(r, x, y + i, z, stem);
        }
        int rad = 3 + rand.nextInt(3);
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= rad + 0.3) {
                    int capY = y + height - (d > rad - 1.0 ? 1 : 0);
                    setSafe(r, x + dx, capY, z + dz, cap);
                    if (d < rad - 1.2 && rand.nextInt(4) == 0) {
                        setSafe(r, x + dx, capY - 1, z + dz, glow);
                    }
                }
            }
        }
    }

    private static void buildCanopyCloud(LimitedRegion r, int cx, int cy, int cz,
                                         int radius, int yRad, Material leaf, Random rand) {
        for (int dy = -yRad; dy <= yRad; dy++) {
            double rFactor = 1.0 - (Math.abs(dy) / (double) (yRad + 1.2)) * 0.45;
            double effR = radius * rFactor;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist <= effR + (rand.nextDouble() * 0.4 - 0.15)) {
                        if (leaf.name().endsWith("_LEAVES")) {
                            setLeaf(r, cx + dx, cy + dy, cz + dz, leaf);
                        } else {
                            setSafe(r, cx + dx, cy + dy, cz + dz, leaf);
                        }
                    }
                }
            }
        }
    }
}
