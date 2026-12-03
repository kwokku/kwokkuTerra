package com.kwokku.terra.end;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.structure.LootHelper;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collection;
import java.util.Random;

public class EndArenaUpgrader implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final LootHelper lootHelper;
    private final NamespacedKey upgradedKey;

    public EndArenaUpgrader(KwokkuTerraPlugin plugin, LootHelper lootHelper) {
        this.plugin = plugin;
        this.lootHelper = lootHelper;
        this.upgradedKey = new NamespacedKey(plugin, "end_arena_v570");
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        if (event.getWorld().getEnvironment() == World.Environment.THE_END) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> upgradeMainArena(event.getWorld(), false), 30L);
        }
    }

    @EventHandler
    public void onPlayerEnterEnd(PlayerChangedWorldEvent event) {
        if (event.getPlayer().getWorld().getEnvironment() == World.Environment.THE_END) {
            World endWorld = event.getPlayer().getWorld();
            Bukkit.getScheduler().runTaskLater(plugin, () -> upgradeMainArena(endWorld, false), 15L);
        }
    }

    @EventHandler
    public void onDragonSpawn(CreatureSpawnEvent event) {
        if (event.getEntityType() == EntityType.ENDER_DRAGON && event.getLocation().getWorld() != null) {
            World endWorld = event.getLocation().getWorld();
            Bukkit.getScheduler().runTaskLater(plugin, () -> upgradeMainArena(endWorld, false), 10L);
        }
    }

    public void upgradeMainArena(World endWorld, boolean force) {
        if (endWorld == null || endWorld.getEnvironment() != World.Environment.THE_END) return;
        if (!plugin.getPluginConfig().isEndArenaOverhaul()) return;

        for (int cx = -7; cx <= 7; cx++) {
            for (int cz = -7; cz <= 7; cz++) {
                endWorld.getChunkAt(cx, cz);
            }
        }

        Collection<EnderCrystal> crystals = endWorld.getEntitiesByClass(EnderCrystal.class);
        if (!force && endWorld.getPersistentDataContainer().has(upgradedKey, PersistentDataType.BYTE) && crystals.isEmpty()) {
            return;
        }

        Random random = new Random(endWorld.getSeed() ^ 0x4B574F4B4B55L);
        decorateCenterPortal(endWorld);

        // If pillars are missing (e.g., world was generated before the THE_END biome fix), restore all 10 pillars + crystals
        if (crystals.isEmpty() && force) {
            restoreTenObsidianPillars(endWorld, random);
            crystals = endWorld.getEntitiesByClass(EnderCrystal.class);
        }


        int cagedCount = 0;
        for (EnderCrystal crystal : crystals) {
            Location loc = crystal.getLocation();
            if (loc.getX() * loc.getX() + loc.getZ() * loc.getZ() > 130.0 * 130.0) continue;
            fortifyPillarAndCrystal(endWorld, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), random);
            cagedCount++;
        }

        if (plugin.getPluginConfig().isEndDragonSupplyChests()) {
            int[][] supplyCoords = {{58, 58}, {-58, 58}, {58, -58}, {-58, -58}};
            for (int[] sc : supplyCoords) {
                buildSupplyShrine(endWorld, sc[0], sc[1], random);
            }
        }

        if (cagedCount > 0 || force) {
            endWorld.getPersistentDataContainer().set(upgradedKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    private void restoreTenObsidianPillars(World world, Random random) {
        for (int i = 0; i < 10; i++) {
            double angle = (2.0 * Math.PI * i) / 10.0;
            int px = (int) Math.round(43.0 * Math.cos(angle));
            int pz = (int) Math.round(43.0 * Math.sin(angle));
            int radius = 2 + (i % 3);
            int topY = 76 + (i * 3);

            for (int y = 45; y <= topY; y++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx * dx + dz * dz <= radius * radius + 1) {
                            world.getBlockAt(px + dx, y, pz + dz).setType(Material.OBSIDIAN, false);
                        }
                    }
                }
            }
            world.getBlockAt(px, topY + 1, pz).setType(Material.BEDROCK, false);
            world.spawnEntity(new Location(world, px + 0.5, topY + 2.0, pz + 0.5), EntityType.END_CRYSTAL);
        }
    }

    private void decorateCenterPortal(World world) {
        int topBedrockY = -1;
        for (int y = 90; y >= 50; y--) {
            if (world.getBlockAt(0, y, 0).getType() == Material.BEDROCK) {
                topBedrockY = y;
                break;
            }
        }
        int floorY = (topBedrockY > 0) ? (topBedrockY - 4) : 62;

        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist <= 3.6 || dist > 9.2) continue;

                Block floor = world.getBlockAt(dx, floorY, dz);
                Material tile;
                if (dist > 8.2) {
                    tile = ((dx + dz) % 2 == 0) ? Material.CRYING_OBSIDIAN : Material.PURPUR_BLOCK;
                } else if (dist > 6.5) {
                    tile = Material.END_STONE_BRICKS;
                } else {
                    tile = ((dx + dz) % 2 == 0) ? Material.PURPUR_BLOCK : Material.AMETHYST_BLOCK;
                }
                floor.setType(tile, false);

                for (int dy = 1; dy <= 5; dy++) {
                    Block above = world.getBlockAt(dx, floorY + dy, dz);
                    if (above.getType() != Material.BEDROCK && above.getType() != Material.END_PORTAL) {
                        above.setType(Material.AIR, false);
                    }
                }
            }
        }

        int[][] obelisks = {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}};
        for (int[] ob : obelisks) {
            int ox = ob[0], oz = ob[1];
            world.getBlockAt(ox, floorY + 1, oz).setType(Material.CRYING_OBSIDIAN, false);
            world.getBlockAt(ox, floorY + 2, oz).setType(Material.PURPUR_PILLAR, false);
            world.getBlockAt(ox, floorY + 3, oz).setType(Material.AMETHYST_BLOCK, false);
            world.getBlockAt(ox, floorY + 4, oz).setType(Material.END_ROD, false);
        }
    }

    private void fortifyPillarAndCrystal(World world, int cx, int crystalY, int cz, Random random) {
        int baseBlockY = crystalY - 1;
        for (int dy = 1; dy <= 22; dy++) {
            int y = baseBlockY - dy;
            if (y < 45) break;
            boolean ring = (dy % 5 == 0);
            Material accent = ring ? Material.AMETHYST_BLOCK : Material.CRYING_OBSIDIAN;

            int[][] sides = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {2, 2}, {-2, 2}, {2, -2}, {-2, -2}};
            for (int[] s : sides) {
                Block b = world.getBlockAt(cx + s[0], y, cz + s[1]);
                if (b.getType() == Material.OBSIDIAN || b.getType().isAir()) {
                    b.setType(accent, false);
                }
            }
        }

        if (!plugin.getPluginConfig().isEndFortifiedCrystals()) return;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean inner = Math.abs(dx) == 1 || Math.abs(dz) == 1;

                if (outer) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        for (int dy = 0; dy <= 3; dy++) {
                            world.getBlockAt(cx + dx, crystalY + dy, cz + dz).setType(
                                    dy == 3 ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN, false);
                        }
                        world.getBlockAt(cx + dx, crystalY + 4, cz + dz).setType(Material.END_ROD, false);
                    } else {
                        world.getBlockAt(cx + dx, crystalY, cz + dz).setType(Material.IRON_BARS, false);
                    }
                } else if (inner) {
                    for (int dy = 0; dy <= 2; dy++) {
                        world.getBlockAt(cx + dx, crystalY + dy, cz + dz).setType(Material.IRON_BARS, false);
                    }
                    world.getBlockAt(cx + dx, crystalY + 3, cz + dz).setType(Material.OBSIDIAN, false);
                } else {
                    world.getBlockAt(cx, crystalY + 3, cz).setType(Material.OBSIDIAN, false);
                }
            }
        }

        Block guardSpot = world.getBlockAt(cx + 2, crystalY + 1, cz);
        if (guardSpot.getType().isAir() && random.nextInt(2) == 0) {
            world.spawnEntity(new Location(world, cx + 2.5, crystalY + 1.0, cz + 0.5), EntityType.SHULKER);
        }
    }

    private void buildSupplyShrine(World world, int cx, int cz, Random random) {
        int surfaceY = 62;
        for (int y = 95; y >= 45; y--) {
            if (world.getBlockAt(cx, y, cz).getType().isSolid()) {
                surfaceY = y + 1;
                break;
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                world.getBlockAt(cx + dx, surfaceY - 1, cz + dz).setType(Material.END_STONE_BRICKS, false);
                world.getBlockAt(cx + dx, surfaceY, cz + dz).setType(Material.AIR, false);
            }
        }
        world.getBlockAt(cx - 1, surfaceY, cz - 1).setType(Material.END_ROD, false);
        world.getBlockAt(cx + 1, surfaceY, cz + 1).setType(Material.END_ROD, false);
        Block chestBlock = world.getBlockAt(cx, surfaceY, cz);
        lootHelper.populateContainerBlock(chestBlock, random, LootHelper.LootTier.DRAGON_SUPPLY, false);
    }
}
