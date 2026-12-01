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

    /**
     * Phao dai Thap canh Co dai (Overworld) + 2 ruong loot + co hoi gap Boss Ancient Earth Titan
     */
    public static void buildAncientWatchtower(World world, int cx, int baseY, int cz, Random random, LootHelper loot,
                                              MobAndBossManager bossManager, boolean allowBoss) {
        if (baseY < world.getMinHeight() + 8 || baseY > world.getMaxHeight() - 18) return;

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -5; dy <= -1; dy++) {
                    Block b = world.getBlockAt(cx + dx, baseY + dy, cz + dz);
                    if (!b.getType().isSolid()) {
                        b.setType(random.nextInt(3) == 0 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE, false);
                    }
                }
                world.getBlockAt(cx + dx, baseY, cz + dz).setType(
                        random.nextInt(4) == 0 ? Material.MOSSY_STONE_BRICKS : Material.STONE_BRICKS, false);
                for (int dy = 1; dy <= 12; dy++) {
                    world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(Material.AIR, false);
                }
            }
        }

        for (int dy = 1; dy <= 10; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean edgeX = Math.abs(dx) == 3;
                    boolean edgeZ = Math.abs(dz) == 3;
                    if (!edgeX && !edgeZ) continue;
                    if (dy <= 2 && dz == 3 && Math.abs(dx) <= 1) continue;
                    if ((dy == 3 || dy == 7) && (dx == 0 || dz == 0)) {
                        world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(Material.IRON_BARS, false);
                        continue;
                    }
                    if (edgeX && edgeZ) {
                        world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(Material.DARK_OAK_LOG, false);
                    } else {
                        Material wall = switch (random.nextInt(5)) {
                            case 0 -> Material.MOSSY_STONE_BRICKS;
                            case 1 -> Material.CRACKED_STONE_BRICKS;
                            default -> Material.STONE_BRICKS;
                        };
                        world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(wall, false);
                    }
                }
            }
        }

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.getBlockAt(cx + dx, baseY + 5, cz + dz).setType(Material.SPRUCE_PLANKS, false);
                world.getBlockAt(cx + dx, baseY + 10, cz + dz).setType(Material.SPRUCE_PLANKS, false);
            }
        }
        for (int dy = 1; dy <= 10; dy++) {
            world.getBlockAt(cx - 2, baseY + dy, cz - 2).setType(Material.AIR, false);
            world.getBlockAt(cx - 2, baseY + dy, cz - 1).setType(Material.LADDER, false);
        }

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if ((Math.abs(dx) == 3 || Math.abs(dz) == 3) && (dx + dz) % 2 == 0) {
                    world.getBlockAt(cx + dx, baseY + 11, cz + dz).setType(Material.STONE_BRICK_WALL, false);
                }
            }
        }
        world.getBlockAt(cx - 3, baseY + 12, cz - 3).setType(Material.LANTERN, false);
        world.getBlockAt(cx + 3, baseY + 12, cz - 3).setType(Material.LANTERN, false);
        world.getBlockAt(cx - 3, baseY + 12, cz + 3).setType(Material.LANTERN, false);
        world.getBlockAt(cx + 3, baseY + 12, cz + 3).setType(Material.LANTERN, false);

        world.getBlockAt(cx + 2, baseY + 1, cz - 2).setType(Material.BOOKSHELF, false);
        world.getBlockAt(cx + 2, baseY + 6, cz - 2).setType(Material.ANVIL, false);
        world.getBlockAt(cx, baseY + 4, cz).setType(Material.LANTERN, false);
        world.getBlockAt(cx, baseY + 9, cz).setType(Material.LANTERN, false);

        loot.fillChestLive(world.getBlockAt(cx + 2, baseY + 1, cz), random, LootHelper.LootTier.OVERWORLD_TOWER, false);
        loot.fillChestLive(world.getBlockAt(cx, baseY + 6, cz - 2), random, LootHelper.LootTier.OVERWORLD_TOWER, false);

        if (allowBoss && random.nextInt(4) == 0) {
            bossManager.spawnBoss(new Location(world, cx + 0.5, baseY + 11.2, cz + 0.5), MobAndBossManager.BossType.OVERWORLD_TITAN);
        }
    }

    /**
     * Thanh dia Xuong & Da Den Kinh di (Nether): bay magma, lua xanh, linh gac Wither Skeleton + Boss Infernal Abyss Lord
     */
    public static void buildCursedNetherSanctum(World world, int cx, int baseY, int cz, Random random, LootHelper loot,
                                                MobAndBossManager bossManager, boolean allowBoss) {
        if (baseY < 33 || baseY > 102) return;

        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = -4; dy <= -1; dy++) {
                    Block b = world.getBlockAt(cx + dx, baseY + dy, cz + dz);
                    if (!b.getType().isSolid()) b.setType(Material.BLACKSTONE, false);
                }
                Material floor;
                if (Math.abs(dx) == 5 || Math.abs(dz) == 5) {
                    floor = Material.GILDED_BLACKSTONE;
                } else if (Math.abs(dx) == 3 && Math.abs(dz) <= 2 || Math.abs(dz) == 3 && Math.abs(dx) <= 2) {
                    // Bay magma & soul sand nguy hiem
                    floor = (dx + dz) % 2 == 0 ? Material.MAGMA_BLOCK : Material.SOUL_SAND;
                } else {
                    floor = Material.POLISHED_BLACKSTONE_BRICKS;
                }
                world.getBlockAt(cx + dx, baseY, cz + dz).setType(floor, false);
                for (int dy = 1; dy <= 10; dy++) {
                    world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(Material.AIR, false);
                }
            }
        }

        // 4 tru xuong & crying obsidian kinh di + xich sat + den linh hon
        int[][] corners = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] c : corners) {
            for (int dy = 1; dy <= 8; dy++) {
                Material m = (dy % 3 == 0) ? Material.BONE_BLOCK : ((dy == 8) ? Material.CRYING_OBSIDIAN : Material.POLISHED_BLACKSTONE_BRICKS);
                world.getBlockAt(cx + c[0], baseY + dy, cz + c[1]).setType(m, false);
            }
            world.getBlockAt(cx + c[0], baseY + 9, cz + c[1]).setType(Material.SOUL_FIRE, false);
        }

        // Khung vom xuong o tren
        for (int dx = -4; dx <= 4; dx++) {
            world.getBlockAt(cx + dx, baseY + 8, cz - 4).setType(Material.RED_NETHER_BRICKS, false);
            world.getBlockAt(cx + dx, baseY + 8, cz + 4).setType(Material.RED_NETHER_BRICKS, false);
        }
        for (int dz = -4; dz <= 4; dz++) {
            world.getBlockAt(cx - 4, baseY + 8, cz + dz).setType(Material.RED_NETHER_BRICKS, false);
            world.getBlockAt(cx + 4, baseY + 8, cz + dz).setType(Material.RED_NETHER_BRICKS, false);
        }

        // Ban tho giua + 2 ruong Nether loot sieu ngon
        world.getBlockAt(cx, baseY + 1, cz).setType(Material.CRYING_OBSIDIAN, false);
        world.getBlockAt(cx, baseY + 2, cz).setType(Material.SOUL_LANTERN, false);
        loot.fillChestLive(world.getBlockAt(cx + 1, baseY + 1, cz), random, LootHelper.LootTier.NETHER_HORROR, false);
        loot.fillChestLive(world.getBlockAt(cx - 1, baseY + 1, cz), random, LootHelper.LootTier.NETHER_HORROR, false);

        // Quai canh gac + Boss Nether
        world.spawnEntity(new Location(world, cx + 2.5, baseY + 1.2, cz + 2.5), EntityType.WITHER_SKELETON);
        world.spawnEntity(new Location(world, cx - 2.5, baseY + 1.2, cz - 2.5), EntityType.WITHER_SKELETON);
        if (allowBoss && random.nextInt(3) == 0) {
            bossManager.spawnBoss(new Location(world, cx + 0.5, baseY + 1.2, cz + 2.5), MobAndBossManager.BossType.NETHER_OVERLORD);
        }
    }

    /**
     * Tram tiep te danh Rong o dao chinh The End
     */
    public static void buildDragonSupplyAltar(World world, int cx, int baseY, int cz, Random random, LootHelper loot) {
        if (baseY < 35 || baseY > 115) return;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -2; dy <= -1; dy++) {
                    world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(Material.OBSIDIAN, false);
                }
                world.getBlockAt(cx + dx, baseY, cz + dz).setType(
                        (Math.abs(dx) == 2 || Math.abs(dz) == 2) ? Material.PURPUR_BLOCK : Material.END_STONE_BRICKS, false);
                for (int dy = 1; dy <= 5; dy++) {
                    world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(Material.AIR, false);
                }
            }
        }
        int[][] corners = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        for (int[] c : corners) {
            world.getBlockAt(cx + c[0], baseY + 1, cz + c[1]).setType(Material.CRYING_OBSIDIAN, false);
            world.getBlockAt(cx + c[0], baseY + 2, cz + c[1]).setType(Material.AMETHYST_BLOCK, false);
            world.getBlockAt(cx + c[0], baseY + 3, cz + c[1]).setType(Material.END_ROD, false);
        }
        loot.fillChestLive(world.getBlockAt(cx, baseY + 1, cz), random, LootHelper.LootTier.DRAGON_FIGHT_SUPPLY, false);
    }

    /**
     * Thanh dia Hư Không (The End) + 2 ruong End loot + Boss Void Sovereign
     */
    public static void buildEndSanctuaryCitadel(World world, int cx, int baseY, int cz, Random random, LootHelper loot,
                                                MobAndBossManager bossManager, boolean allowBoss) {
        if (baseY < 25 || baseY > 130) return;

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -3; dy <= -1; dy++) {
                    Block b = world.getBlockAt(cx + dx, baseY + dy, cz + dz);
                    if (!b.getType().isSolid()) b.setType(Material.END_STONE_BRICKS, false);
                }
                Material floor = ((dx + dz) % 2 == 0) ? Material.PURPUR_BLOCK : Material.END_STONE_BRICKS;
                world.getBlockAt(cx + dx, baseY, cz + dz).setType(floor, false);
                for (int dy = 1; dy <= 11; dy++) {
                    world.getBlockAt(cx + dx, baseY + dy, cz + dz).setType(Material.AIR, false);
                }
            }
        }

        int[][] corners = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] c : corners) {
            for (int dy = 1; dy <= 8; dy++) {
                Material m = (dy == 4 || dy == 8) ? Material.AMETHYST_BLOCK : Material.PURPUR_PILLAR;
                world.getBlockAt(cx + c[0], baseY + dy, cz + c[1]).setType(m, false);
            }
            world.getBlockAt(cx + c[0], baseY + 9, cz + c[1]).setType(Material.END_ROD, false);
            world.getBlockAt(cx + c[0], baseY + 10, cz + c[1]).setType(Material.END_ROD, false);
        }

        for (int dx = -3; dx <= 3; dx++) {
            world.getBlockAt(cx + dx, baseY + 7, cz - 3).setType(Material.PURPUR_BLOCK, false);
            world.getBlockAt(cx + dx, baseY + 7, cz + 3).setType(Material.PURPUR_BLOCK, false);
        }
        for (int dz = -3; dz <= 3; dz++) {
            world.getBlockAt(cx - 3, baseY + 7, cz + dz).setType(Material.PURPUR_BLOCK, false);
            world.getBlockAt(cx + 3, baseY + 7, cz + dz).setType(Material.PURPUR_BLOCK, false);
        }

        world.getBlockAt(cx, baseY + 1, cz).setType(Material.CRYING_OBSIDIAN, false);
        world.getBlockAt(cx, baseY + 2, cz).setType(Material.AMETHYST_BLOCK, false);
        world.getBlockAt(cx, baseY + 3, cz).setType(Material.SEA_LANTERN, false);
        world.getBlockAt(cx, baseY + 4, cz).setType(Material.END_ROD, false);

        loot.fillChestLive(world.getBlockAt(cx + 1, baseY + 1, cz), random, LootHelper.LootTier.END_SANCTUARY, false);
        loot.fillChestLive(world.getBlockAt(cx - 1, baseY + 1, cz), random, LootHelper.LootTier.END_SANCTUARY, false);

        if (allowBoss && random.nextInt(3) == 0) {
            bossManager.spawnBoss(new Location(world, cx + 0.5, baseY + 1.2, cz + 2.0), MobAndBossManager.BossType.END_SOVEREIGN);
        }
    }
}
