package com.kwokku.terra.tree;

import org.bukkit.Material;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

public final class FractalTreeBuilder {

    private FractalTreeBuilder() {
    }

    public static void buildAncientOak(LimitedRegion region, int x, int y, int z, Random random) {
        int height = 7 + random.nextInt(5);
        placeRoots(region, x, y, z, Material.OAK_LOG, random);

        double leanX = (random.nextDouble() - 0.5) * 0.45;
        double leanZ = (random.nextDouble() - 0.5) * 0.45;
        int topX = x, topZ = z;

        for (int dy = 0; dy < height; dy++) {
            topX = (int) Math.round(x + leanX * dy);
            topZ = (int) Math.round(z + leanZ * dy);
            setSafe(region, topX, y + dy, topZ, Material.OAK_LOG);
            if (height >= 9 && dy < height - 2) {
                setSafe(region, topX + 1, y + dy, topZ, Material.OAK_LOG);
            }
        }

        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}};
        for (int i = 0; i < 4; i++) {
            int[] d = dirs[(i + random.nextInt(dirs.length)) % dirs.length];
            int bLen = 3 + random.nextInt(3);
            int bx = topX, by = y + height - 2, bz = topZ;
            for (int step = 1; step <= bLen; step++) {
                bx += d[0];
                bz += d[1];
                if (step % 2 == 0) by++;
                setSafe(region, bx, by, bz, Material.OAK_LOG);
            }
            placeCanopyBlob(region, bx, by + 1, bz, 3, 2, Material.OAK_LEAVES, Material.AZALEA_LEAVES, true, random);
        }
        placeCanopyBlob(region, topX, y + height + 1, topZ, 4, 2, Material.OAK_LEAVES, Material.FLOWERING_AZALEA_LEAVES, true, random);
    }

    public static void buildGiantSpruce(LimitedRegion region, int x, int y, int z, Random random) {
        int height = 13 + random.nextInt(7);
        placeRoots(region, x, y, z, Material.SPRUCE_LOG, random);

        for (int dy = 0; dy < height; dy++) {
            setSafe(region, x, y + dy, z, Material.SPRUCE_LOG);
        }

        int startLeaf = Math.max(3, height / 3);
        for (int dy = startLeaf; dy <= height + 1; dy++) {
            double progress = (double) (dy - startLeaf) / Math.max(1, (height + 1 - startLeaf));
            int radius = (int) Math.round((1.0 - progress) * 4.2);
            if ((dy - startLeaf) % 2 == 1 && radius > 1) radius--;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0 && dy < height) continue;
                    if (dx * dx + dz * dz <= radius * radius + 1) {
                        setIfAir(region, x + dx, y + dy, z + dz, Material.SPRUCE_LEAVES);
                    }
                }
            }
        }
        setIfAir(region, x, y + height + 2, z, Material.SPRUCE_LEAVES);
    }

    /**
     * Festive Christmas Spruce Tree:
     * Tiered spruce canopy dusted with snow, red/gold/cyan ornaments,
     * warm hanging lanterns, glowing star topper, and colorful gift boxes under the base.
     */
    public static void buildChristmasSpruce(LimitedRegion region, int x, int y, int z, Random random) {
        int height = 11 + random.nextInt(5);
        placeRoots(region, x, y, z, Material.SPRUCE_LOG, random);

        for (int dy = 0; dy < height; dy++) {
            setSafe(region, x, y + dy, z, Material.SPRUCE_LOG);
        }

        int startLeaf = 3;
        for (int dy = startLeaf; dy <= height; dy++) {
            double progress = (double) (dy - startLeaf) / Math.max(1, (height - startLeaf));
            int radius = (int) Math.round((1.0 - progress) * 4.4);
            if ((dy - startLeaf) % 2 == 1 && radius > 1) radius--;

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0 && dy < height) continue;
                    int d2 = dx * dx + dz * dz;
                    if (d2 <= radius * radius + 1) {
                        boolean outerRing = radius >= 2 && d2 >= (radius - 1) * (radius - 1);
                        Material block = Material.SPRUCE_LEAVES;

                        if (outerRing && random.nextInt(8) == 0) {
                            block = switch (random.nextInt(4)) {
                                case 0 -> Material.RED_CONCRETE;
                                case 1 -> Material.GOLD_BLOCK;
                                case 2 -> Material.YELLOW_CONCRETE;
                                default -> Material.OCHRE_FROGLIGHT;
                            };
                        }
                        setIfAir(region, x + dx, y + dy, z + dz, block);

                        // Dust snow on exposed leaf edges
                        if (block == Material.SPRUCE_LEAVES && outerRing && random.nextInt(3) == 0) {
                            setIfAir(region, x + dx, y + dy + 1, z + dz, Material.SNOW);
                        }
                    }
                }
            }

            // Hang warm lanterns beneath the lowest wide branch tier
            if (dy == startLeaf && radius >= 3) {
                int[][] hangers = {{radius - 1, 0}, {-(radius - 1), 0}, {0, radius - 1}, {0, -(radius - 1)}};
                for (int[] h : hangers) {
                    if (random.nextBoolean()) {
                        setIfAir(region, x + h[0], y + dy - 1, z + h[1], Material.LANTERN);
                    }
                }
            }
        }

        // Glowing Christmas star topper
        setSafe(region, x, y + height + 1, z, Material.SHROOMLIGHT);
        setIfAir(region, x, y + height + 2, z, Material.END_ROD);

        // Gift boxes tucked around the roots
        int[][] giftSpots = {{2, 1}, {-2, 1}, {1, -2}, {-1, -2}, {2, -1}};
        for (int[] g : giftSpots) {
            if (random.nextInt(5) < 3) {
                int gx = x + g[0];
                int gz = z + g[1];
                if (region.isInRegion(gx, y, gz) && region.isInRegion(gx, y - 1, gz) && region.getType(gx, y - 1, gz).isSolid()) {
                    Material giftMat = switch (random.nextInt(4)) {
                        case 0 -> Material.RED_WOOL;
                        case 1 -> Material.GREEN_WOOL;
                        case 2 -> Material.YELLOW_WOOL;
                        default -> Material.RED_GLAZED_TERRACOTTA;
                    };
                    setIfAir(region, gx, y, gz, giftMat);
                }
            }
        }
    }

    public static void buildTallBirch(LimitedRegion region, int x, int y, int z, Random random) {
        int height = 9 + random.nextInt(5);
        double leanX = (random.nextDouble() - 0.5) * 0.35;
        double leanZ = (random.nextDouble() - 0.5) * 0.35;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            tx = (int) Math.round(x + leanX * dy);
            tz = (int) Math.round(z + leanZ * dy);
            setSafe(region, tx, y + dy, tz, Material.BIRCH_LOG);
        }
        placeCanopyBlob(region, tx, y + height, tz, 3, 3, Material.BIRCH_LEAVES, Material.BIRCH_LEAVES, false, random);
    }

    public static void buildJungleCanopyTree(LimitedRegion region, int x, int y, int z, Random random) {
        int height = 14 + random.nextInt(8);
        placeRoots(region, x, y, z, Material.JUNGLE_LOG, random);
        for (int dy = 0; dy < height; dy++) {
            setSafe(region, x, y + dy, z, Material.JUNGLE_LOG);
            setSafe(region, x + 1, y + dy, z, Material.JUNGLE_LOG);
            setSafe(region, x, y + dy, z + 1, Material.JUNGLE_LOG);
            setSafe(region, x + 1, y + dy, z + 1, Material.JUNGLE_LOG);
        }
        placeCanopyBlob(region, x, y + height, z, 5, 2, Material.JUNGLE_LEAVES, Material.AZALEA_LEAVES, true, random);
        placeCanopyBlob(region, x + 3, y + height - 2, z + 2, 3, 2, Material.JUNGLE_LEAVES, Material.JUNGLE_LEAVES, true, random);
        placeCanopyBlob(region, x - 2, y + height - 2, z - 2, 3, 2, Material.JUNGLE_LEAVES, Material.JUNGLE_LEAVES, true, random);
    }

    public static void buildSavannaAcacia(LimitedRegion region, int x, int y, int z, Random random) {
        int height = 6 + random.nextInt(3);
        int dxDir = random.nextBoolean() ? 1 : -1;
        int dzDir = random.nextBoolean() ? 1 : -1;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            if (dy >= 2) {
                tx += dxDir;
                if (dy % 2 == 0) tz += dzDir;
            }
            setSafe(region, tx, y + dy, tz, Material.ACACIA_LOG);
        }
        placeFlatUmbrella(region, tx, y + height, tz, 4, Material.ACACIA_LEAVES);
        placeFlatUmbrella(region, x - dxDir * 2, y + height - 1, z - dzDir * 2, 3, Material.ACACIA_LEAVES);
    }

    public static void buildSwampWillow(LimitedRegion region, int x, int y, int z, Random random) {
        int height = 6 + random.nextInt(3);
        placeRoots(region, x, y, z, Material.MANGROVE_LOG, random);
        for (int dy = 0; dy < height; dy++) {
            setSafe(region, x, y + dy, z, Material.MANGROVE_LOG);
        }
        placeCanopyBlob(region, x, y + height, z, 4, 2, Material.OAK_LEAVES, Material.MANGROVE_LEAVES, true, random);
    }

    public static void buildBetterEndCanopyTree(LimitedRegion region, int x, int y, int z, boolean amberVariant, Random random) {
        int height = 8 + random.nextInt(6);
        Material trunk = amberVariant ? Material.STRIPPED_ACACIA_WOOD : Material.WARPED_STEM;
        Material leafMain = amberVariant ? Material.YELLOW_TERRACOTTA : Material.WARPED_WART_BLOCK;
        Material leafAccent = amberVariant ? Material.HONEYCOMB_BLOCK : Material.AMETHYST_BLOCK;
        Material fruit = amberVariant ? Material.SHROOMLIGHT : Material.PEARLESCENT_FROGLIGHT;

        double leanX = (random.nextDouble() - 0.5) * 0.5;
        double leanZ = (random.nextDouble() - 0.5) * 0.5;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            tx = (int) Math.round(x + leanX * dy);
            tz = (int) Math.round(z + leanZ * dy);
            setSafe(region, tx, y + dy, tz, trunk);
        }

        int rad = 4 + random.nextInt(2);
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= rad) {
                    Material m = (random.nextInt(5) == 0) ? leafAccent : leafMain;
                    setIfAir(region, tx + dx, y + height, tz + dz, m);
                    if (d <= rad - 1.5) {
                        setIfAir(region, tx + dx, y + height + 1, tz + dz, leafMain);
                    }
                    if (d > 1.8 && d < rad - 0.5 && random.nextInt(7) == 0) {
                        setIfAir(region, tx + dx, y + height - 1, tz + dz, fruit);
                    }
                }
            }
        }
    }

    private static void placeRoots(LimitedRegion region, int x, int y, int z, Material log, Random random) {
        int[][] roots = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] r : roots) {
            if (random.nextBoolean()) {
                setSafe(region, x + r[0], y, z + r[1], log);
                setSafe(region, x + r[0], y - 1, z + r[1], log);
            }
        }
    }

    private static void placeFlatUmbrella(LimitedRegion region, int cx, int cy, int cz, int radius, Material leaf) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= radius) {
                    setIfAir(region, cx + dx, cy, cz + dz, leaf);
                    if (d <= radius - 1.5) {
                        setIfAir(region, cx + dx, cy + 1, cz + dz, leaf);
                    }
                }
            }
        }
    }

    private static void placeCanopyBlob(LimitedRegion region, int cx, int cy, int cz, int rx, int ry,
                                        Material mainLeaf, Material accentLeaf, boolean vines, Random random) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dy = -ry; dy <= ry; dy++) {
                for (int dz = -rx; dz <= rx; dz++) {
                    double norm = (double) (dx * dx) / (rx * rx) + (double) (dy * dy) / (ry * ry) + (double) (dz * dz) / (rx * rx);
                    if (norm <= 1.05) {
                        Material m = (random.nextInt(5) == 0) ? accentLeaf : mainLeaf;
                        setIfAir(region, cx + dx, cy + dy, cz + dz, m);
                        if (vines && dy == -ry + 1 && random.nextInt(5) == 0) {
                            for (int v = 1; v <= 2 + random.nextInt(2); v++) {
                                setIfAir(region, cx + dx, cy + dy - v, cz + dz, Material.VINE);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void setSafe(LimitedRegion region, int x, int y, int z, Material mat) {
        if (region.isInRegion(x, y, z)) region.setType(x, y, z, mat);
    }

    private static void setIfAir(LimitedRegion region, int x, int y, int z, Material mat) {
        if (region.isInRegion(x, y, z)) {
            Material cur = region.getType(x, y, z);
            if (cur.isAir() || cur == Material.SNOW) {
                region.setType(x, y, z, mat);
            }
        }
    }
}
