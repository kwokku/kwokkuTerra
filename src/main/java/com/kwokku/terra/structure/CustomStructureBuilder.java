package com.kwokku.terra.structure;

import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;

import java.util.Random;

public final class CustomStructureBuilder {

    private CustomStructureBuilder() {
    }

    public static void buildAbandonedOverworldRuin(World world, int cx, int baseY, int cz, Random random, LootHelper loot,
                                                  MobAndBossManager bossManager, boolean allowBoss) {
        if (baseY < world.getMinHeight() + 8 || baseY > world.getMaxHeight() - 16) return;

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 5 && random.nextBoolean()) continue;
                int wx = cx + dx;
                int wz = cz + dz;
                Block ground = world.getBlockAt(wx, baseY - 1, wz);
                if (!ground.getType().isSolid() || ground.getType() == Material.WATER) continue;

                if (random.nextInt(3) != 0) {
                    Material floor = switch (random.nextInt(4)) {
                        case 0 -> Material.MOSSY_COBBLESTONE;
                        case 1 -> Material.CRACKED_STONE_BRICKS;
                        case 2 -> Material.MOSSY_STONE_BRICKS;
                        default -> Material.COBBLESTONE;
                    };
                    world.getBlockAt(wx, baseY - 1, wz).setType(floor, false);
                }
                world.getBlockAt(wx, baseY, wz).setType(Material.AIR, false);
            }
        }

        int[][] wallSpots = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}, {0, -2}, {-2, 0}};
        for (int[] wPos : wallSpots) {
            if (random.nextInt(5) == 0) continue;
            int h = 1 + random.nextInt(4);
            for (int dy = 0; dy < h; dy++) {
                Material m = (dy == h - 1 && random.nextBoolean())
                        ? Material.COBBLESTONE_WALL
                        : (random.nextBoolean() ? Material.MOSSY_STONE_BRICKS : Material.STONE_BRICKS);
                world.getBlockAt(cx + wPos[0], baseY + dy, cz + wPos[1]).setType(m, false);
            }
        }

        world.getBlockAt(cx - 1, baseY, cz - 1).setType(Material.BARREL, false);
        loot.ensurePopulatedChest(world.getBlockAt(cx, baseY, cz), random, LootHelper.LootTier.OVERWORLD_RUIN, false);

        if (allowBoss && random.nextInt(6) == 0) {
            MobAndBossManager.BossType type = random.nextInt(3) == 0
                    ? MobAndBossManager.BossType.STRONG_OVERWORLD
                    : MobAndBossManager.BossType.WEAK_OVERWORLD;
            bossManager.spawnBoss(new Location(world, cx + 1.5, baseY + 0.5, cz + 1.5), type);
        }
    }

    public static void buildAbandonedNetherRuin(World world, int cx, int baseY, int cz, Random random, LootHelper loot,
                                               MobAndBossManager bossManager, boolean allowBoss) {
        if (baseY < 33 || baseY > 104) return;

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 5 && random.nextBoolean()) continue;
                int wx = cx + dx;
                int wz = cz + dz;
                Block g = world.getBlockAt(wx, baseY - 1, wz);
                if (!g.getType().isSolid() || g.getType() == Material.LAVA) continue;

                Material floor = switch (random.nextInt(4)) {
                    case 0 -> Material.GILDED_BLACKSTONE;
                    case 1 -> Material.CRACKED_NETHER_BRICKS;
                    case 2 -> Material.POLISHED_BLACKSTONE_BRICKS;
                    default -> Material.BLACKSTONE;
                };
                world.getBlockAt(wx, baseY - 1, wz).setType(floor, false);
                world.getBlockAt(wx, baseY, wz).setType(Material.AIR, false);
            }
        }

        int[][] pillars = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}, {2, 0}};
        for (int[] p : pillars) {
            if (random.nextInt(4) == 0) continue;
            int h = 2 + random.nextInt(4);
            for (int dy = 0; dy < h; dy++) {
                Material m = (dy == h - 1) ? Material.GILDED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS;
                world.getBlockAt(cx + p[0], baseY + dy, cz + p[1]).setType(m, false);
            }
        }

        loot.ensurePopulatedChest(world.getBlockAt(cx, baseY, cz), random, LootHelper.LootTier.NETHER_RUIN, false);
        if (random.nextBoolean()) {
            world.spawnEntity(new Location(world, cx + 1.5, baseY + 0.5, cz + 1.5), EntityType.WITHER_SKELETON);
        }

        if (allowBoss && random.nextInt(5) == 0) {
            MobAndBossManager.BossType type = random.nextInt(3) == 0
                    ? MobAndBossManager.BossType.STRONG_NETHER
                    : MobAndBossManager.BossType.WEAK_NETHER;
            bossManager.spawnBoss(new Location(world, cx - 1.5, baseY + 0.5, cz + 1.5), type);
        }
    }

    public static void buildDragonSupplyCamp(World world, int cx, int baseY, int cz, Random random, LootHelper loot) {
        if (baseY < 35 || baseY > 115) return;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                world.getBlockAt(cx + dx, baseY - 1, cz + dz).setType(Material.END_STONE_BRICKS, false);
                world.getBlockAt(cx + dx, baseY, cz + dz).setType(Material.AIR, false);
            }
        }
        loot.ensurePopulatedChest(world.getBlockAt(cx, baseY, cz), random, LootHelper.LootTier.DRAGON_SUPPLY, false);
    }

    public static void buildAbandonedEndRuin(World world, int cx, int baseY, int cz, Random random, LootHelper loot,
                                             MobAndBossManager bossManager, boolean allowBoss) {
        if (baseY < 25 || baseY > 130) return;

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 5 && random.nextBoolean()) continue;
                int wx = cx + dx;
                int wz = cz + dz;
                Block g = world.getBlockAt(wx, baseY - 1, wz);
                if (!g.getType().isSolid()) continue;

                Material floor = ((dx + dz) % 2 == 0) ? Material.END_STONE_BRICKS : Material.PURPUR_BLOCK;
                world.getBlockAt(wx, baseY - 1, wz).setType(floor, false);
                world.getBlockAt(wx, baseY, wz).setType(Material.AIR, false);
            }
        }

        int[][] brokenColumns = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        for (int[] c : brokenColumns) {
            if (random.nextInt(3) == 0) continue;
            int h = 1 + random.nextInt(3);
            for (int dy = 0; dy < h; dy++) {
                world.getBlockAt(cx + c[0], baseY + dy, cz + c[1]).setType(Material.PURPUR_PILLAR, false);
            }
        }

        loot.ensurePopulatedChest(world.getBlockAt(cx, baseY, cz), random, LootHelper.LootTier.END_RUIN, false);

        if (allowBoss && random.nextInt(5) == 0) {
            MobAndBossManager.BossType type = random.nextInt(3) == 0
                    ? MobAndBossManager.BossType.STRONG_END
                    : MobAndBossManager.BossType.WEAK_END;
            bossManager.spawnBoss(new Location(world, cx + 1.5, baseY + 0.5, cz + 1.5), type);
        }
    }
}
