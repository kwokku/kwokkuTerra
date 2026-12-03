package com.kwokku.terra.structure;

import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Spawns cohesive biome-matched Village clusters & fortified Pillager Outpost complexes:
 * - Spacious collision-free building layout around the central well plaza
 * - Naturally curving 2-to-3 block wide paths mixing dirt_path, coarse_dirt, and cobblestone
 * - Roadside street lamps (oak_fence + lantern) along trails
 */
public final class SettlementPlacer {

    private SettlementPlacer() {
    }

    public static void placePillagerOutpostComplex(World world, int cx, int baseY, int cz,
                                                   BlueprintLoader loader, Random random,
                                                   LootHelper lootHelper, MobAndBossManager bossManager) {
        BlueprintLoader.Blueprint tower = loader.get("outpost_watchtower");
        if (tower == null) return;

        BlueprintStructurePlacer.placeBlueprint(
                world, cx, baseY, cz, tower, random,
                lootHelper, LootHelper.LootTier.OUTPOST_LOOT,
                bossManager, false, false, 0
        );

        for (int i = 0; i < 4; i++) {
            world.spawnEntity(new Location(world, cx + (random.nextInt(7) - 3) + 0.5, baseY + 1.2, cz + (random.nextInt(7) - 3) + 0.5), EntityType.PILLAGER);
        }
        if (random.nextBoolean()) {
            world.spawnEntity(new Location(world, cx + 0.5, baseY + 7.2, cz + 0.5), EntityType.VINDICATOR);
        }

        String[] satellites = {"outpost_tent", "outpost_cage", "outpost_wagon", "outpost_targets"};
        int[][] offsets = {{14, 3}, {-14, -4}, {4, 14}, {-4, -14}};

        for (int i = 0; i < satellites.length; i++) {
            if (random.nextInt(10) < 2) continue;
            int sx = cx + offsets[i][0] + random.nextInt(3) - 1;
            int sz = cz + offsets[i][1] + random.nextInt(3) - 1;
            int sy = findFlatSurface(world, sx, baseY, sz);
            if (sy < 0 || Math.abs(sy - baseY) > 7) continue;

            BlueprintLoader.Blueprint bp = loader.get(satellites[i]);
            if (bp == null) continue;
            BlueprintStructurePlacer.placeBlueprint(
                    world, sx, sy, sz, bp, random,
                    lootHelper, LootHelper.LootTier.OUTPOST_LOOT,
                    bossManager, false, false, 0
            );

            if (satellites[i].equals("outpost_cage")) {
                if (random.nextBoolean()) {
                    world.spawnEntity(new Location(world, sx + 0.5, sy + 1.2, sz + 0.5), EntityType.IRON_GOLEM);
                } else {
                    world.spawnEntity(new Location(world, sx + 0.5, sy + 1.5, sz + 0.5), EntityType.ALLAY);
                    world.spawnEntity(new Location(world, sx + 0.5, sy + 1.5, sz + 0.5), EntityType.ALLAY);
                }
            }
        }
    }

    public static void placeBiomeVillageCluster(World world, int cx, int baseY, int cz, String bKey,
                                                BlueprintLoader loader, Random random,
                                                LootHelper lootHelper, MobAndBossManager bossManager) {
        // 1. Central Town Well Plaza + organic surrounding path collar
        BlueprintLoader.Blueprint well = loader.get("village_well_plaza");
        if (well != null) {
            BlueprintStructurePlacer.placeBlueprint(
                    world, cx, baseY, cz, well, random,
                    lootHelper, LootHelper.LootTier.VILLAGE_HOUSE,
                    bossManager, false, false, 0
            );
            paintPlazaApron(world, cx, baseY, cz, random);
        }

        // 2. Pick rich biome-matched house templates
        List<String> housePool = new ArrayList<>();
        if (bKey.contains("SNOWY")) {
            housePool.add("village_snowy_christmas_cabin");
            housePool.add("village_taiga_lodge");
        } else if (bKey.contains("TAIGA")) {
            housePool.add("village_taiga_lodge");
            housePool.add("village_plains_blacksmith");
            housePool.add("village_plains_cottage");
        } else if (bKey.contains("CHERRY")) {
            housePool.add("village_cherry_pagoda");
            housePool.add("village_plains_cottage");
        } else if (bKey.contains("SWAMP")) {
            housePool.add("village_swamp_stilt_house");
        } else if (bKey.contains("DESERT") || bKey.contains("BADLANDS")) {
            housePool.add("village_desert_market");
            housePool.add("village_savanna_hut");
        } else if (bKey.contains("SAVANNA")) {
            housePool.add("village_savanna_hut");
            housePool.add("village_plains_blacksmith");
        } else {
            housePool.add("village_plains_cottage");
            housePool.add("village_plains_blacksmith");
            housePool.add("village_plains_library");
        }

        // 5 organically spaced slots at 16-20 blocks from center so 11x11 gable roofs never collide
        int[][] candidateSlots = {
                {17, 3},
                {-17, -2},
                {2, 18},
                {-3, -17},
                {14, -14}
        };

        List<int[]> placedCenters = new ArrayList<>();
        placedCenters.add(new int[]{cx, cz});
        int placedCount = 0;
        boolean placedFarm = false;
        boolean placedBlacksmith = false;

        for (int i = 0; i < candidateSlots.length; i++) {
            int hx = cx + candidateSlots[i][0] + random.nextInt(5) - 2;
            int hz = cz + candidateSlots[i][1] + random.nextInt(5) - 2;

            // Ensure generous separation between all buildings
            boolean tooClose = false;
            for (int[] prev : placedCenters) {
                if (Math.hypot(hx - prev[0], hz - prev[1]) < 14.0) {
                    tooClose = true;
                    break;
                }
            }
            if (tooClose) continue;

            int hy = findFlatSurface(world, hx, baseY, hz);
            if (hy < 0 || Math.abs(hy - baseY) > 7) continue;

            String bpName;
            if (!placedFarm && i >= 2 && !bKey.contains("DESERT") && !bKey.contains("SNOWY")) {
                bpName = "village_farm_plot";
                placedFarm = true;
            } else if (!placedBlacksmith && i == 1 && housePool.contains("village_plains_blacksmith")) {
                bpName = "village_plains_blacksmith";
                placedBlacksmith = true;
            } else {
                bpName = housePool.get(random.nextInt(housePool.size()));
                if (bpName.equals("village_plains_blacksmith")) placedBlacksmith = true;
            }

            BlueprintLoader.Blueprint bp = loader.get(bpName);
            if (bp == null) continue;

            BlueprintStructurePlacer.placeBlueprint(
                    world, hx, hy, hz, bp, random,
                    lootHelper, LootHelper.LootTier.VILLAGE_HOUSE,
                    bossManager, false, false, 0
            );
            placedCenters.add(new int[]{hx, hz});
            placedCount++;

            // 3. Connect with a wide (2-3 block), softly curving natural trail + roadside lanterns!
            drawCurvedNaturalPath(world, cx, cz, hx, hz, (baseY + hy) / 2, random);

            if (!bpName.equals("village_farm_plot")) {
                world.spawnEntity(new Location(world, hx + 0.5, hy + 1.2, hz + 0.5), EntityType.VILLAGER);
            }
        }

        if (placedCount > 0) {
            world.spawnEntity(new Location(world, cx + 3.5, baseY + 1.2, cz + 3.5), EntityType.IRON_GOLEM);
            world.spawnEntity(new Location(world, cx - 3.5, baseY + 1.2, cz - 3.5), EntityType.VILLAGER);
        }
    }

    /**
     * Paints an organic 2-block ring around the well plaza so curved roads merge seamlessly.
     */
    private static void paintPlazaApron(World world, int cx, int baseY, int cz, Random random) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 3.4 || d > 5.2 + (random.nextDouble() - 0.5) * 0.9) continue;
                int px = cx + dx;
                int pz = cz + dz;
                int py = findFlatSurface(world, px, baseY, pz);
                if (py > 0) {
                    applyRoadTile(world, px, py - 1, pz, random);
                }
            }
        }
    }

    /**
     * Draws a wide (2 to 3 blocks), gently curving organic village trail using a quadratic Bezier curve.
     * Mixes dirt_path (main), coarse_dirt, and cobblestone, and scatters street lamps (oak_fence + lantern) along edges.
     */
    private static void drawCurvedNaturalPath(World world, int x1, int z1, int x2, int z2, int hintY, Random random) {
        double dx = x2 - x1;
        double dz = z2 - z1;
        double len = Math.hypot(dx, dz);
        if (len < 6.0) return;

        // Perpendicular sway of ±2.5..4.5 blocks for natural gentle curvature
        double perpX = -dz / len;
        double perpZ = dx / len;
        double sway = (random.nextBoolean() ? 1.0 : -1.0) * (2.2 + random.nextDouble() * 2.4);
        double ctrlX = (x1 + x2) * 0.5 + perpX * sway;
        double ctrlZ = (z1 + z2) * 0.5 + perpZ * sway;

        int samples = (int) Math.ceil(len * 2.2);
        int lastLampX = x1;
        int lastLampZ = z1;

        for (int i = 0; i <= samples; i++) {
            double t = (double) i / samples;
            // Start cleanly outside the well (t >= 0.22) and stop cleanly at the building edge (t <= 0.78)
            if (t < 0.20 || t > 0.80) continue;

            double omt = 1.0 - t;
            double fx = omt * omt * x1 + 2.0 * omt * t * ctrlX + t * t * x2;
            double fz = omt * omt * z1 + 2.0 * omt * t * ctrlZ + t * t * z2;

            // Natural road half-width between 1.0 (2 blocks wide) and 1.45 (3 blocks wide)
            double radius = 1.05 + 0.40 * Math.sin(t * Math.PI);
            int minOff = (int) Math.floor(-radius);
            int maxOff = (int) Math.ceil(radius);

            int centerX = (int) Math.round(fx);
            int centerZ = (int) Math.round(fz);

            for (int ox = minOff; ox <= maxOff; ox++) {
                for (int oz = minOff; oz <= maxOff; oz++) {
                    if (Math.hypot(ox, oz) > radius + 0.15) continue;
                    int px = centerX + ox;
                    int pz = centerZ + oz;
                    int py = findFlatSurface(world, px, hintY, pz);
                    if (py > 0) {
                        applyRoadTile(world, px, py - 1, pz, random);
                    }
                }
            }

            // Place a warm street lamp (oak_fence + lantern) every ~8-10 blocks along the path edge
            if (Math.hypot(centerX - lastLampX, centerZ - lastLampZ) >= 8.5 && random.nextInt(3) == 0) {
                int side = random.nextBoolean() ? 1 : -1;
                int lx = (int) Math.round(fx + perpX * side * 2.3);
                int lz = (int) Math.round(fz + perpZ * side * 2.3);
                int ly = findFlatSurface(world, lx, hintY, lz);
                if (ly > 0 && tryPlaceStreetLamp(world, lx, ly, lz)) {
                    lastLampX = centerX;
                    lastLampZ = centerZ;
                }
            }
        }
    }

    private static void applyRoadTile(World world, int x, int y, int z, Random random) {
        Block ground = world.getBlockAt(x, y, z);
        Material g = ground.getType();
        if (g != Material.GRASS_BLOCK && g != Material.DIRT && g != Material.PODZOL
                && g != Material.SAND && g != Material.RED_SAND && g != Material.SNOW_BLOCK
                && g != Material.MUD && g != Material.DIRT_PATH && g != Material.COARSE_DIRT) {
            return;
        }
        Block above = world.getBlockAt(x, y + 1, z);
        Material up = above.getType();
        if (up.isSolid() && up != Material.SNOW) {
            return; // Never overwrite walls, fences, pillars, or bushes!
        }

        int roll = random.nextInt(100);
        Material roadMat;
        if (roll < 64) {
            roadMat = Material.DIRT_PATH;
        } else if (roll < 86) {
            roadMat = Material.COARSE_DIRT;
        } else {
            roadMat = Material.COBBLESTONE;
        }
        ground.setType(roadMat, false);

        // Clear clutter (grass/flowers/snow) above path
        if (!up.isAir()) {
            above.setType(Material.AIR, false);
        }
    }

    private static boolean tryPlaceStreetLamp(World world, int x, int y, int z) {
        Block base = world.getBlockAt(x, y - 1, z);
        if (!base.getType().isSolid()) return false;
        // Require 4 clear air blocks vertically so lamp never clips into roofs or trees
        for (int dy = 0; dy < 4; dy++) {
            Material m = world.getBlockAt(x, y + dy, z).getType();
            if (!m.isAir() && m != Material.SHORT_GRASS && m != Material.SNOW) {
                return false;
            }
        }
        world.getBlockAt(x, y, z).setType(Material.COBBLESTONE_WALL, false);
        world.getBlockAt(x, y + 1, z).setType(Material.OAK_FENCE, false);
        world.getBlockAt(x, y + 2, z).setType(Material.OAK_FENCE, false);
        world.getBlockAt(x, y + 3, z).setType(Material.LANTERN, false);
        return true;
    }

    private static int findFlatSurface(World world, int x, int hintY, int z) {
        for (int dy = 8; dy >= -8; dy--) {
            int y = hintY + dy;
            if (y <= 63 || y >= world.getMaxHeight() - 12) continue;
            Material m = world.getBlockAt(x, y, z).getType();
            Material up = world.getBlockAt(x, y + 1, z).getType();
            if ((m == Material.GRASS_BLOCK || m == Material.DIRT || m == Material.DIRT_PATH || m == Material.COARSE_DIRT
                    || m == Material.SAND || m == Material.RED_SAND || m == Material.PODZOL
                    || m == Material.SNOW_BLOCK || m == Material.MUD)
                    && (up.isAir() || up == Material.SNOW || up == Material.SHORT_GRASS || up == Material.TALL_GRASS)) {
                return y + 1;
            }
        }
        return -1;
    }
}
