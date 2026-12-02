package com.kwokku.terra.structure;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.boss.MobAndBossManager;
import com.kwokku.terra.end.EndArenaUpgrader;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.world.ChunkPopulateEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;
import java.util.Random;

public class ChunkStructureListener implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final BlueprintLoader blueprintLoader;
    private final LootHelper lootHelper;
    private final MobAndBossManager bossManager;
    private final EndArenaUpgrader endArenaUpgrader;

    public ChunkStructureListener(KwokkuTerraPlugin plugin, BlueprintLoader blueprintLoader,
                                  LootHelper lootHelper, MobAndBossManager bossManager,
                                  EndArenaUpgrader endArenaUpgrader) {
        this.plugin = plugin;
        this.blueprintLoader = blueprintLoader;
        this.lootHelper = lootHelper;
        this.bossManager = bossManager;
        this.endArenaUpgrader = endArenaUpgrader;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkPopulate(ChunkPopulateEvent event) {
        Chunk chunk = event.getChunk();
        World world = event.getWorld();
        World.Environment env = world.getEnvironment();
        Random random = new Random(world.getSeed() ^ ((long) chunk.getX() * 341873128712L) ^ ((long) chunk.getZ() * 132897987541L));

        populateAllContainersInChunk(chunk, env, random);

        int cx = (chunk.getX() << 4) + 8;
        int cz = (chunk.getZ() << 4) + 8;
        boolean allowBoss = plugin.getPluginConfig().isBossesEnabled() && plugin.getPluginConfig().isBossNaturalSpawn();

        if (env == World.Environment.NORMAL && plugin.getPluginConfig().isOverworldStructuresEnabled()) {
            double chance = plugin.getPluginConfig().getRuinSpawnChance();
            if (random.nextDouble() < chance) {
                int y = findOverworldSurface(world, cx, cz);
                if (y > plugin.getPluginConfig().getSeaLevel() + 1 && y < 126) {
                    String bKey = CompatUtils.biomeKey(world.getBiome(cx, y, cz));
                    BlueprintLoader.Blueprint chosen;
                    LootHelper.LootTier tier = LootHelper.LootTier.OVERWORLD_RUIN;

                    if (bKey.contains("SNOWY") && plugin.getPluginConfig().isChristmasModeEnabled()) {
                        chosen = blueprintLoader.get("village_snowy_christmas_cabin");
                        tier = LootHelper.LootTier.FESTIVE_CABIN;
                    } else {
                        List<BlueprintLoader.Blueprint> list = blueprintLoader.getOverworldBlueprints();
                        chosen = list.isEmpty() ? null : list.get(random.nextInt(list.size()));
                    }

                    if (chosen != null) {
                        boolean shiftBiome = plugin.getPluginConfig().isBiomeShiftingStructuresEnabled()
                                && (chosen.name().startsWith("biome_") || random.nextInt(4) == 0);
                        BlueprintStructurePlacer.placeBlueprint(
                                world, cx, y, cz, chosen, random,
                                lootHelper, tier,
                                bossManager, allowBoss,
                                shiftBiome, plugin.getPluginConfig().getBiomeShiftRadius()
                        );
                    }
                }
            }
        } else if (env == World.Environment.NETHER && plugin.getPluginConfig().isNetherStructuresEnabled()) {
            if (random.nextDouble() < plugin.getPluginConfig().getNetherRuinSpawnChance()) {
                int y = findNetherFloor(world, cx, cz);
                if (y > 33 && y < 98) {
                    boolean altar = plugin.getPluginConfig().isBiomeShiftingStructuresEnabled() && random.nextInt(3) == 0;
                    BlueprintLoader.Blueprint bp = altar
                            ? blueprintLoader.get("biome_crimson_altar")
                            : blueprintLoader.get("ne_obsidian_fort");
                    BlueprintStructurePlacer.placeBlueprint(
                            world, cx, y, cz, bp, random,
                            lootHelper, LootHelper.LootTier.NETHER_RUIN,
                            bossManager, allowBoss,
                            altar, plugin.getPluginConfig().getBiomeShiftRadius()
                    );
                }
            }
        } else if (env == World.Environment.THE_END) {
            if (chunk.getX() == 0 && chunk.getZ() == 0) {
                endArenaUpgrader.upgradeMainArena(world, false);
            }
            if (plugin.getPluginConfig().isEndStructuresEnabled()) {
                double dist = Math.hypot(cx, cz);
                if (dist > 340.0 && random.nextDouble() < plugin.getPluginConfig().getEndRuinSpawnChance()) {
                    int y = findEndSurface(world, cx, cz);
                    if (y > 26) {
                        BlueprintLoader.Blueprint bp = blueprintLoader.get("end_crystal_observatory");
                        BlueprintStructurePlacer.placeBlueprint(
                                world, cx, y, cz, bp, random,
                                lootHelper, LootHelper.LootTier.END_RUIN,
                                bossManager, allowBoss,
                                false, 0
                        );
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryOpen(InventoryOpenEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof Chest) && !(holder instanceof Barrel)) return;

        World world = event.getPlayer().getWorld();
        LootHelper.LootTier tier = switch (world.getEnvironment()) {
            case NETHER -> LootHelper.LootTier.NETHER_RUIN;
            case THE_END -> (event.getPlayer().getLocation().lengthSquared() < 140.0 * 140.0)
                    ? LootHelper.LootTier.DRAGON_SUPPLY
                    : LootHelper.LootTier.END_RUIN;
            default -> LootHelper.LootTier.OVERWORLD_RUIN;
        };
        lootHelper.fillOpenInventoryIfEmpty(event.getInventory(), new Random(), tier);
    }

    private void populateAllContainersInChunk(Chunk chunk, World.Environment env, Random random) {
        boolean upgrade = switch (env) {
            case NORMAL -> plugin.getPluginConfig().isUpgradeVanillaOverworld();
            case NETHER -> plugin.getPluginConfig().isUpgradeVanillaNether();
            case THE_END -> plugin.getPluginConfig().isUpgradeVanillaEnd();
            default -> false;
        };

        for (BlockState tile : chunk.getTileEntities()) {
            if (tile instanceof Chest || tile instanceof Barrel) {
                Block b = tile.getBlock();
                LootHelper.LootTier tier = switch (env) {
                    case NETHER -> LootHelper.LootTier.NETHER_RUIN;
                    case THE_END -> LootHelper.LootTier.END_RUIN;
                    default -> LootHelper.LootTier.OVERWORLD_RUIN;
                };
                lootHelper.populateContainerBlock(b, random, tier, true);
                if (upgrade) {
                    lightNearContainer(b, env);
                }
            }
        }
    }

    private void lightNearContainer(Block block, World.Environment env) {
        Block above = block.getWorld().getBlockAt(block.getX(), block.getY() + 2, block.getZ());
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
        int top = Math.min(world.getMaxHeight() - 16, 130);
        for (int y = top; y > plugin.getPluginConfig().getSeaLevel(); y--) {
            Material m = world.getBlockAt(x, y, z).getType();
            Material above = world.getBlockAt(x, y + 1, z).getType();
            if ((m == Material.GRASS_BLOCK || m == Material.SAND || m == Material.RED_SAND || m == Material.PODZOL || m == Material.STONE || m == Material.SNOW_BLOCK)
                    && (above.isAir() || above == Material.SNOW)) {
                return y + 1;
            }
        }
        return -1;
    }

    private int findNetherFloor(World world, int x, int z) {
        for (int y = 34; y < 96; y++) {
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
        for (int y = 136; y > 26; y--) {
            Material m = world.getBlockAt(x, y, z).getType();
            if ((m == Material.END_STONE || m == Material.END_STONE_BRICKS || m == Material.WARPED_NYLIUM || m == Material.CALCITE || m == Material.OBSIDIAN)
                    && world.getBlockAt(x, y + 1, z).getType().isAir()) {
                return y + 1;
            }
        }
        return -1;
    }
}
