package com.kwokku.terra.structure;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkPopulateEvent;

import java.util.Random;

public class ChunkStructureListener implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final LootHelper lootHelper;
    private final MobAndBossManager bossManager;

    public ChunkStructureListener(KwokkuTerraPlugin plugin, LootHelper lootHelper, MobAndBossManager bossManager) {
        this.plugin = plugin;
        this.lootHelper = lootHelper;
        this.bossManager = bossManager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkPopulate(ChunkPopulateEvent event) {
        Chunk chunk = event.getChunk();
        World world = event.getWorld();
        World.Environment env = world.getEnvironment();
        Random random = new Random(world.getSeed() ^ ((long) chunk.getX() * 341873128712L) ^ ((long) chunk.getZ() * 132897987541L));

        upgradeVanillaStructuresInChunk(chunk, env, random);

        int cx = (chunk.getX() << 4) + 8;
        int cz = (chunk.getZ() << 4) + 8;
        boolean allowBoss = plugin.getPluginConfig().isBossesEnabled() && plugin.getPluginConfig().isBossNaturalSpawn();

        if (env == World.Environment.NORMAL && plugin.getPluginConfig().isOverworldStructuresEnabled()) {
            if (random.nextInt(46) == 0) {
                int y = findOverworldSurface(world, cx, cz);
                if (y > plugin.getPluginConfig().getSeaLevel() + 2 && y < 126) {
                    CustomStructureBuilder.buildAncientWatchtower(world, cx, y, cz, random, lootHelper, bossManager, allowBoss);
                }
            }
        } else if (env == World.Environment.NETHER && plugin.getPluginConfig().isNetherStructuresEnabled()) {
            if (random.nextInt(40) == 0) {
                int y = findNetherFloor(world, cx, cz);
                if (y > 33 && y < 100) {
                    CustomStructureBuilder.buildCursedNetherSanctum(world, cx, y, cz, random, lootHelper, bossManager, allowBoss);
                }
            }
        } else if (env == World.Environment.THE_END) {
            if (plugin.getPluginConfig().isEndDragonSupplyChests()) {
                int chX = chunk.getX();
                int chZ = chunk.getZ();
                if ((chX == 4 && chZ == 4) || (chX == -4 && chZ == 4) || (chX == 4 && chZ == -4) || (chX == -4 && chZ == -4)) {
                    int y = findEndSurface(world, cx, cz);
                    if (y > 35) {
                        CustomStructureBuilder.buildDragonSupplyAltar(world, cx, y, cz, random, lootHelper);
                    }
                }
            }
            if (plugin.getPluginConfig().isEndStructuresEnabled()) {
                double distSq = (double) cx * cx + (double) cz * cz;
                if (distSq > 920.0 * 920.0 && random.nextInt(36) == 0) {
                    int y = findEndSurface(world, cx, cz);
                    if (y > 30) {
                        CustomStructureBuilder.buildEndSanctuaryCitadel(world, cx, y, cz, random, lootHelper, bossManager, allowBoss);
                    }
                }
            }
        }
    }

    private void upgradeVanillaStructuresInChunk(Chunk chunk, World.Environment env, Random random) {
        boolean allow = switch (env) {
            case NORMAL -> plugin.getPluginConfig().isUpgradeVanillaOverworld();
            case NETHER -> plugin.getPluginConfig().isUpgradeVanillaNether();
            case THE_END -> plugin.getPluginConfig().isUpgradeVanillaEnd();
            default -> false;
        };
        if (!allow) return;

        for (BlockState tile : chunk.getTileEntities()) {
            if (tile instanceof Chest chest) {
                Block b = chest.getBlock();
                LootHelper.LootTier tier = switch (env) {
                    case NETHER -> LootHelper.LootTier.NETHER_HORROR;
                    case THE_END -> LootHelper.LootTier.END_SANCTUARY;
                    default -> LootHelper.LootTier.OVERWORLD_TOWER;
                };
                if (chest.getLootTable() == null) {
                    lootHelper.fillChestLive(b, random, tier, true);
                }
                decorateAroundVanillaChest(b, env, random);
            }
        }
    }

    private void decorateAroundVanillaChest(Block chestBlock, World.Environment env, Random random) {
        World w = chestBlock.getWorld();
        int bx = chestBlock.getX();
        int by = chestBlock.getY();
        int bz = chestBlock.getZ();

        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    Block nb = w.getBlockAt(bx + dx, by + dy, bz + dz);
                    Material m = nb.getType();
                    if (env == World.Environment.NORMAL) {
                        if (m == Material.COBBLESTONE && random.nextInt(4) == 0) {
                            nb.setType(Material.MOSSY_STONE_BRICKS, false);
                        } else if (m == Material.STONE_BRICKS && random.nextInt(5) == 0) {
                            nb.setType(Material.CRACKED_STONE_BRICKS, false);
                        }
                    } else if (env == World.Environment.NETHER) {
                        if (m == Material.NETHER_BRICKS && random.nextInt(4) == 0) {
                            nb.setType(Material.CRACKED_NETHER_BRICKS, false);
                        } else if (m == Material.BLACKSTONE && random.nextInt(4) == 0) {
                            nb.setType(Material.GILDED_BLACKSTONE, false);
                        }
                    } else if (env == World.Environment.THE_END) {
                        if (m == Material.PURPUR_BLOCK && random.nextInt(5) == 0) {
                            nb.setType(Material.AMETHYST_BLOCK, false);
                        }
                    }
                }
            }
        }

        Block lightPos = w.getBlockAt(bx, by + 2, bz);
        if (lightPos.getType().isAir()) {
            Material light = switch (env) {
                case NETHER -> Material.SOUL_LANTERN;
                case THE_END -> Material.END_ROD;
                default -> Material.LANTERN;
            };
            lightPos.setType(light, false);
        }
    }

    private int findOverworldSurface(World world, int x, int z) {
        int top = Math.min(world.getMaxHeight() - 16, 132);
        for (int y = top; y > plugin.getPluginConfig().getSeaLevel(); y--) {
            Material m = world.getBlockAt(x, y, z).getType();
            if ((m == Material.GRASS_BLOCK || m == Material.SAND || m == Material.RED_SAND || m == Material.PODZOL || m == Material.STONE)
                    && world.getBlockAt(x, y + 1, z).getType().isAir()) {
                return y + 1;
            }
        }
        return -1;
    }

    private int findNetherFloor(World world, int x, int z) {
        for (int y = 34; y < 98; y++) {
            Material m = world.getBlockAt(x, y, z).getType();
            if ((m == Material.NETHERRACK || m == Material.BLACKSTONE || m == Material.SOUL_SOIL || m == Material.CRIMSON_NYLIUM || m == Material.WARPED_NYLIUM)
                    && world.getBlockAt(x, y + 1, z).getType().isAir()
                    && world.getBlockAt(x, y + 6, z).getType().isAir()) {
                return y + 1;
            }
        }
        return -1;
    }

    private int findEndSurface(World world, int x, int z) {
        for (int y = 135; y > 25; y--) {
            Material m = world.getBlockAt(x, y, z).getType();
            if ((m == Material.END_STONE || m == Material.END_STONE_BRICKS || m == Material.WARPED_NYLIUM || m == Material.OBSIDIAN)
                    && world.getBlockAt(x, y + 1, z).getType().isAir()) {
                return y + 1;
            }
        }
        return -1;
    }
}
