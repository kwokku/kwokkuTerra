package com.kwokku.terra.structure;

import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Spawns cohesive biome-matched Village clusters & fortified Pillager Outpost complexes
 * with satellite details (tents, prisoner cages, war wagons, archery targets, farms, wells, shrines).
 */
public final class SettlementPlacer {

    private SettlementPlacer() {
    }

    public static void placePillagerOutpostComplex(World world, int cx, int baseY, int cz,
                                                   BlueprintLoader loader, Random random,
                                                   LootHelper lootHelper, MobAndBossManager bossManager) {
        BlueprintLoader.Blueprint tower = loader.get("outpost_watchtower");
        if (tower == null) return;

        // 1. Central Fortified Watchtower
        BlueprintStructurePlacer.placeBlueprint(
                world, cx, baseY, cz, tower, random,
                lootHelper, LootHelper.LootTier.OUTPOST_LOOT,
                bossManager, false, false, 0
        );

        // Spawn Pillager Garrison
        for (int i = 0; i < 4; i++) {
            world.spawnEntity(new Location(world, cx + (random.nextInt(7) - 3) + 0.5, baseY + 1.2, cz + (random.nextInt(7) - 3) + 0.5), EntityType.PILLAGER);
        }
        if (random.nextBoolean()) {
            world.spawnEntity(new Location(world, cx + 0.5, baseY + 7.2, cz + 0.5), EntityType.VINDICATOR);
        }

        // 2. Satellite Details around the watchtower (Tent, Prisoner/Golem Cage, War Wagon, Archery Targets)
        String[] satellites = {"outpost_tent", "outpost_cage", "outpost_wagon", "outpost_targets"};
        int[][] offsets = {{12, 3}, {-12, -4}, {4, 12}, {-4, -12}};

        for (int i = 0; i < satellites.length; i++) {
            if (random.nextInt(10) < 2) continue; // natural variation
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

            // Populate Prisoner Cage with an Iron Golem or Allays!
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
        // 1. Central Town Well Plaza
        BlueprintLoader.Blueprint well = loader.get("village_well_plaza");
        if (well != null) {
            BlueprintStructurePlacer.placeBlueprint(
                    world, cx, baseY, cz, well, random,
                    lootHelper, LootHelper.LootTier.VILLAGE_HOUSE,
                    bossManager, false, false, 0
            );
        }

        // 2. Pick biome-matched house templates
        List<String> housePool = new ArrayList<>();
        if (bKey.contains("SNOWY")) {
            housePool.add("village_snowy_christmas_cabin");
            housePool.add("village_taiga_lodge");
        } else if (bKey.contains("TAIGA")) {
            housePool.add("village_taiga_lodge");
            housePool.add("village_plains_blacksmith");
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

        int[][] slots = {{11, 2}, {-11, -2}, {2, 11}, {-2, -11}};
        int placedHouses = 0;

        for (int i = 0; i < slots.length; i++) {
            int hx = cx + slots[i][0] + random.nextInt(3) - 1;
            int hz = cz + slots[i][1] + random.nextInt(3) - 1;
            int hy = findFlatSurface(world, hx, baseY, hz);
            if (hy < 0 || Math.abs(hy - baseY) > 6) continue;

            String bpName;
            if (i == 3 && !bKey.contains("DESERT") && !bKey.contains("SNOWY")) {
                bpName = "village_farm_plot";
            } else {
                bpName = housePool.get(random.nextInt(housePool.size()));
            }

            BlueprintLoader.Blueprint bp = loader.get(bpName);
            if (bp == null) continue;
            BlueprintStructurePlacer.placeBlueprint(
                    world, hx, hy, hz, bp, random,
                    lootHelper, LootHelper.LootTier.VILLAGE_HOUSE,
                    bossManager, false, false, 0
            );
            placedHouses++;

            // Connect simple gravel footpath from plaza toward the house
            drawPath(world, cx, cz, hx, hz, baseY);

            // Spawn Villager resident
            if (!bpName.equals("village_farm_plot")) {
                world.spawnEntity(new Location(world, hx + 0.5, hy + 1.2, hz + 0.5), EntityType.VILLAGER);
            }
        }

        if (placedHouses > 0) {
            world.spawnEntity(new Location(world, cx + 2.5, baseY + 1.2, cz + 2.5), EntityType.IRON_GOLEM);
            world.spawnEntity(new Location(world, cx - 2.5, baseY + 1.2, cz - 2.5), EntityType.VILLAGER);
        }
    }

    private static void drawPath(World world, int x1, int z1, int x2, int z2, int hintY) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1));
        if (steps <= 0) return;
        for (int i = 3; i < steps - 3; i++) {
            double t = (double) i / steps;
            int px = (int) Math.round(x1 + (x2 - x1) * t);
            int pz = (int) Math.round(z1 + (z2 - z1) * t);
            int py = findFlatSurface(world, px, hintY, pz);
            if (py > 0) {
                Material g = world.getBlockAt(px, py - 1, pz).getType();
                if (g == Material.GRASS_BLOCK || g == Material.DIRT || g == Material.SAND || g == Material.SNOW_BLOCK) {
                    world.getBlockAt(px, py - 1, pz).setType(Material.DIRT_PATH, false);
                }
            }
        }
    }

    private static int findFlatSurface(World world, int x, int hintY, int z) {
        for (int dy = 7; dy >= -7; dy--) {
            int y = hintY + dy;
            if (y <= 63 || y >= world.getMaxHeight() - 12) continue;
            Material m = world.getBlockAt(x, y, z).getType();
            Material up = world.getBlockAt(x, y + 1, z).getType();
            if ((m == Material.GRASS_BLOCK || m == Material.SAND || m == Material.RED_SAND || m == Material.PODZOL || m == Material.SNOW_BLOCK || m == Material.MUD)
                    && (up.isAir() || up == Material.SNOW || up == Material.SHORT_GRASS)) {
                return y + 1;
            }
        }
        return -1;
    }
}
