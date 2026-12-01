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

/**
 * Dai tu dau truong Rong The End:
 * 1. Nang cap cong trung tam (0, y, 0) thanh Thanh dia Purpur - Crying Obsidian - Amethyst - End Rod
 *    (van giu nguyen khung Bedrock de Rong dap & cong ve hoat dong 100%).
 * 2. Trang tri toan bo 10 tru Obsidian & boc long sat + Obsidian 2 lop quanh moi Ender Crystal
 *    de kho pha qua cau hon, kem Shulker/Enderman canh gac.
 * 3. Dat 4 tram tiep te danh Rong day du do ngon quanh ria san dau.
 */
public class EndArenaUpgrader implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final LootHelper lootHelper;
    private final NamespacedKey upgradedKey;

    public EndArenaUpgrader(KwokkuTerraPlugin plugin, LootHelper lootHelper) {
        this.plugin = plugin;
        this.lootHelper = lootHelper;
        this.upgradedKey = new NamespacedKey(plugin, "end_arena_v5");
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

        // Preload vung trung tam 140x140 quanh (0,0)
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

        // 1. Nang cap khu vuc cong trung tam (0, y, 0)
        decorateCenterPortal(endWorld);

        // 2. Nang cap toan bo tru Obsidian & boc long bao ve 2 lop quanh qua cau Ender Crystal
        int cagedCount = 0;
        for (EnderCrystal crystal : crystals) {
            Location loc = crystal.getLocation();
            if (loc.getX() * loc.getX() + loc.getZ() * loc.getZ() > 130.0 * 130.0) continue;
            fortifyPillarAndCrystal(endWorld, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), random);
            cagedCount++;
        }

        // 3. Dat 4 tram tiep te danh Rong o 4 goc ria san dau
        if (plugin.getPluginConfig().isEndDragonSupplyChests()) {
            int[][] supplyCoords = {{58, 58}, {-58, 58}, {58, -58}, {-58, -58}};
            for (int[] sc : supplyCoords) {
                buildSupplyShrine(endWorld, sc[0], sc[1], random);
            }
        }

        if (cagedCount > 0 || force) {
            endWorld.getPersistentDataContainer().set(upgradedKey, PersistentDataType.BYTE, (byte) 1);
            plugin.getLogger().info("Upgraded End Dragon Arena: decorated center sanctuary & fortified " + cagedCount + " Ender Crystals.");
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

        // Vong san nghi le quanh cong (ban kinh 4..9, khong cham vao ban kinh <= 3 cua cong Bedrock)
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

        // 4 dai pha le canh gac quanh cong trung tam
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
        int baseBlockY = crystalY - 1; // Khoi Bedrock duoi chan qua cau

        // 1. Trang tri than tru Obsidian voi gan Crying Obsidian, Purpur & Amethyst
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

        // 2. Boc long sat + Obsidian 2 lop quanh qua cau de khong the ban cung vo tu duoi dat
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean inner = Math.abs(dx) == 1 || Math.abs(dz) == 1;

                if (outer) {
                    // 4 goc ngoai la tru Obsidian + Crying Obsidian cao 4 block
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        for (int dy = 0; dy <= 3; dy++) {
                            world.getBlockAt(cx + dx, crystalY + dy, cz + dz).setType(
                                    dy == 3 ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN, false);
                        }
                        world.getBlockAt(cx + dx, crystalY + 4, cz + dz).setType(Material.END_ROD, false);
                    } else {
                        // Chan vien duoi bang Iron Bars de chan goc ban thap
                        world.getBlockAt(cx + dx, crystalY, cz + dz).setType(Material.IRON_BARS, false);
                    }
                } else if (inner) {
                    // Lop trong boc kin 3 tang Iron Bars + mai che Obsidian o tren dinh
                    for (int dy = 0; dy <= 2; dy++) {
                        world.getBlockAt(cx + dx, crystalY + dy, cz + dz).setType(Material.IRON_BARS, false);
                    }
                    world.getBlockAt(cx + dx, crystalY + 3, cz + dz).setType(Material.OBSIDIAN, false);
                } else {
                    // O giua (0,0) phia tren qua cau dat nap Obsidian
                    world.getBlockAt(cx, crystalY + 3, cz).setType(Material.OBSIDIAN, false);
                }
            }
        }

        // 3. Dat 1 Shulker canh gac ngay canh dinh tru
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
