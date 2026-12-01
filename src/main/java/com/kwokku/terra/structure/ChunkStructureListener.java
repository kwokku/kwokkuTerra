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

        populateAllChestsInChunk(chunk, env, random);

        int cx = (chunk.getX() << 4) + 8;
        int cz = (chunk.getZ() << 4) + 8;
        boolean allowBoss = plugin.getPluginConfig().isBossesEnabled() && plugin.getPluginConfig().isBossNaturalSpawn();

        if (env == World.Environment.NORMAL && plugin.getPluginConfig().isOverworldRuinsEnabled()) {
            if (random.nextInt(18) == 0) {
                int y = findOverworldSurface(world, cx, cz);
                if (y > plugin.getPluginConfig().getSeaLevel() + 1 && y < 126) {
                    CustomStructureBuilder.buildAbandonedOverworldRuin(world, cx, y, cz, random, lootHelper, bossManager, allowBoss);
                }
            }
        } else if (env == World.Environment.NETHER && plugin.getPluginConfig().isNetherRuinsEnabled()) {
            if (random.nextInt(20) == 0) {
                int y = findNetherFloor(world, cx, cz);
                if (y > 33 && y < 102) {
                    CustomStructureBuilder.buildAbandonedNetherRuin(world, cx, y, cz, random, lootHelper, bossManager, allowBoss);
                }
            }
        } else if (env == World.Environment.THE_END) {
            if (plugin.getPluginConfig().isEndDragonSupplyChests()) {
                int chX = chunk.getX();
                int chZ = chunk.getZ();
                if ((chX == 5 && chZ == 5) || (chX == -5 && chZ == 5) || (chX == 5 && chZ == -5) || (chX == -5 && chZ == -5)) {
                    int y = findEndSurface(world, cx, cz);
                    if (y > 35) {
                        CustomStructureBuilder.buildDragonSupplyCamp(world, cx, y, cz, random, lootHelper);
                    }
                }
            }
            if (plugin.getPluginConfig().isEndOuterRuinsEnabled()) {
                double dist = Math.hypot(cx, cz);
                if (dist > 360.0 && random.nextInt(22) == 0) {
                    int y = findEndSurface(world, cx, cz);
                    if (y > 25) {
                        CustomStructureBuilder.buildAbandonedEndRuin(world, cx, y, cz, random, lootHelper, bossManager, allowBoss);
                    }
                }
            }
        }
    }

    private void populateAllChestsInChunk(Chunk chunk, World.Environment env, Random random) {
        boolean upgrade = switch (env) {
            case NORMAL -> plugin.getPluginConfig().isUpgradeVanillaOverworld();
            case NETHER -> plugin.getPluginConfig().isUpgradeVanillaNether();
            case THE_END -> plugin.getPluginConfig().isUpgradeVanillaEnd();
            default -> false;
        };

        for (BlockState tile : chunk.getTileEntities()) {
            if (tile instanceof Chest chest) {
                Block b = chest.getBlock();
                LootHelper.LootTier tier = switch (env) {
                    case NETHER -> LootHelper.LootTier.NETHER_RUIN;
                    case THE_END -> LootHelper.LootTier.END_RUIN;
                    default -> LootHelper.LootTier.OVERWORLD_RUIN;
                };
                lootHelper.ensurePopulatedChest(b, random, tier, true);
                if (upgrade) {
                    lightNearChest(b, env);
                }
            }
        }
    }

    private void lightNearChest(Block chestBlock, World.Environment env) {
        Block above = chestBlock.getWorld().getBlockAt(chestBlock.getX(), chestBlock.getY() + 2, chestBlock.getZ());
        if (above.getType().isAir()) {
            Material light = switch (env) {
                case NETHER -> Material.SOUL_LANTERN;
                case THE_END -> Material.END_ROD;
                default -> Material.LANTERN;
            };
            above.setType(light, false);
        }
    }

    private int findOverworldSurface(World world, int x, int z) {
        int top = Math.min(world.getMaxHeight() - 14, 130);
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
                    && world.getBlockAt(x, y + 5, z).getType().isAir()) {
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
