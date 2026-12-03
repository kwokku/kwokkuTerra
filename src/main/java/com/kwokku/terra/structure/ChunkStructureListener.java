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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ChunkStructureListener implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final BlueprintLoader blueprintLoader;
    private final LootHelper lootHelper;
    private final MobAndBossManager bossManager;
    private final EndArenaUpgrader endArenaUpgrader;
    private final MineshaftOverhaulManager mineshaftOverhaulManager;
    private final RuinedPortalOverhaulManager ruinedPortalOverhaulManager;
    private final DesertTempleOverhaulManager desertTempleOverhaulManager;

    public ChunkStructureListener(KwokkuTerraPlugin plugin, BlueprintLoader blueprintLoader,
                                  LootHelper lootHelper, MobAndBossManager bossManager,
                                  EndArenaUpgrader endArenaUpgrader,
                                  MineshaftOverhaulManager mineshaftOverhaulManager,
                                  RuinedPortalOverhaulManager ruinedPortalOverhaulManager,
                                  DesertTempleOverhaulManager desertTempleOverhaulManager) {
        this.plugin = plugin;
        this.blueprintLoader = blueprintLoader;
        this.lootHelper = lootHelper;
        this.bossManager = bossManager;
        this.endArenaUpgrader = endArenaUpgrader;
        this.mineshaftOverhaulManager = mineshaftOverhaulManager;
        this.ruinedPortalOverhaulManager = ruinedPortalOverhaulManager;
        this.desertTempleOverhaulManager = desertTempleOverhaulManager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkPopulate(ChunkPopulateEvent event) {
        Chunk chunk = event.getChunk();
        World world = event.getWorld();
        World.Environment env = world.getEnvironment();
        Random random = new Random(world.getSeed() ^ ((long) chunk.getX() * 341873128712L) ^ ((long) chunk.getZ() * 132897987541L));

        int cx = (chunk.getX() << 4) + 8;
        int cz = (chunk.getZ() << 4) + 8;
        boolean replacedVanillaPyramid = false;

        if (env == World.Environment.NORMAL) {
            // 1. Overhaul & beautify Ruined Nether Portals first (marks their vanilla chests as protected!)
            ruinedPortalOverhaulManager.overhaulChunk(chunk, random);
            // 2. Overhaul abandoned mineshafts (stealth traps + balanced v5.7.1 loot)
            mineshaftOverhaulManager.overhaulChunk(chunk, random);
            // 3. Detect & upgrade small vanilla Desert Pyramids into the Grand Egyptian Temple complex!
            String centerBiomeKey = CompatUtils.biomeKey(world.getBiome(cx, plugin.getPluginConfig().getSeaLevel() + 4, cz));
            if (centerBiomeKey.contains("DESERT")) {
                replacedVanillaPyramid = desertTempleOverhaulManager.tryOverhaulVanillaPyramidInChunk(chunk, random);
            }
        }

        // Only populate non-vanilla/empty custom containers; vanilla LootTables stay untouched
        populateAllContainersInChunk(chunk, env, random);

        boolean allowBoss = plugin.getPluginConfig().isBossesEnabled() && plugin.getPluginConfig().isBossNaturalSpawn();

        if (env == World.Environment.NORMAL && plugin.getPluginConfig().isOverworldStructuresEnabled() && !replacedVanillaPyramid) {
            int seaLevel = plugin.getPluginConfig().getSeaLevel();
            String oceanCheckKey = CompatUtils.biomeKey(world.getBiome(cx, seaLevel - 4, cz));

            // UNDERWATER SUNKEN OCEAN RUIN (ow_aqueduct_arch moved strictly underwater in OCEAN / DEEP_OCEAN at Y < 55!)
            if (oceanCheckKey.equals("OCEAN") || oceanCheckKey.contains("DEEP_OCEAN")) {
                if (random.nextDouble() < plugin.getPluginConfig().getOceanRuinChance()) {
                    int floorY = findOceanFloor(world, cx, cz);
                    if (floorY > world.getMinHeight() + 12 && floorY < 55) {
                        BlueprintLoader.Blueprint sunken = blueprintLoader.get("ow_aqueduct_arch");
                        if (sunken != null) {
                            BlueprintStructurePlacer.placeBlueprint(
                                    world, cx, floorY, cz, sunken, random,
                                    lootHelper, LootHelper.LootTier.OVERWORLD_RUIN,
                                    bossManager, false, false, 0
                            );
                        }
                    }
                }
                return;
            }

            // SURFACE LAND STRUCTURES
            int y = findOverworldSurface(world, cx, cz);
            if (y > seaLevel + 1 && y < 145) {
                String bKey = CompatUtils.biomeKey(world.getBiome(cx, y, cz));
                if (!bKey.contains("OCEAN") && !bKey.contains("RIVER")) {
                    // Standalone Grand Egyptian Temple spawn in open Deserts
                    if (bKey.contains("DESERT") && random.nextDouble() < plugin.getPluginConfig().getDesertTempleChance()) {
                        if (desertTempleOverhaulManager.trySpawnStandaloneInDesert(world, cx, y - 1, cz, random)) {
                            return;
                        }
                    }

                    double roll = random.nextDouble();
                    double villageCutoff = plugin.getPluginConfig().getVillageClusterChance();
                    double outpostCutoff = villageCutoff + plugin.getPluginConfig().getOutpostComplexChance();
                    double ruinCutoff = outpostCutoff + plugin.getPluginConfig().getRuinSpawnChance();

                    if (roll < villageCutoff && !bKey.contains("BEACH") && !bKey.contains("PEAKS")) {
                        SettlementPlacer.placeBiomeVillageCluster(world, cx, y, cz, bKey, blueprintLoader, random, lootHelper, bossManager);
                    } else if (roll < outpostCutoff && !bKey.contains("BEACH") && !bKey.contains("SWAMP")) {
                        SettlementPlacer.placePillagerOutpostComplex(world, cx, y, cz, blueprintLoader, random, lootHelper, bossManager);
                    } else if (roll < ruinCutoff) {
                        BlueprintLoader.Blueprint chosen = pickStrictBiomeBlueprint(bKey, random);
                        if (chosen != null) {
                            LootHelper.LootTier tier = chosen.name().equals("village_snowy_christmas_cabin")
                                    ? LootHelper.LootTier.FESTIVE_CABIN
                                    : LootHelper.LootTier.OVERWORLD_RUIN;
                            boolean shiftBiome = plugin.getPluginConfig().isBiomeShiftingStructuresEnabled()
                                    && chosen.name().startsWith("biome_");
                            BlueprintStructurePlacer.placeBlueprint(
                                    world, cx, y, cz, chosen, random,
                                    lootHelper, tier,
                                    bossManager, allowBoss,
                                    shiftBiome, plugin.getPluginConfig().getBiomeShiftRadius()
                            );
                        }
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

    private BlueprintLoader.Blueprint pickStrictBiomeBlueprint(String bKey, Random random) {
        if (bKey.contains("OCEAN") || bKey.contains("RIVER")) {
            return null;
        }
        if (bKey.contains("BEACH")) {
            return random.nextInt(3) == 0 ? blueprintLoader.get("ow_ranger_camp") : null;
        }
        if (bKey.contains("SNOWY")) {
            return plugin.getPluginConfig().isChristmasModeEnabled()
                    ? blueprintLoader.get("village_snowy_christmas_cabin")
                    : blueprintLoader.get("ow_watchtower");
        }
        if (bKey.contains("DESERT") || bKey.contains("BADLANDS")) {
            return random.nextBoolean() ? blueprintLoader.get("village_desert_market") : blueprintLoader.get("detail_road_shrine");
        }
        if (bKey.contains("SWAMP")) {
            return blueprintLoader.get("village_swamp_stilt_house");
        }
        if (bKey.contains("CHERRY")) {
            return blueprintLoader.get("village_cherry_pagoda");
        }
        if (bKey.contains("JUNGLE")) {
            return random.nextBoolean() ? blueprintLoader.get("biome_lush_sanctuary") : blueprintLoader.get("ow_sunken_chapel");
        }
        if (bKey.contains("TAIGA") || bKey.contains("PEAKS") || bKey.contains("MEADOW")) {
            return random.nextBoolean() ? blueprintLoader.get("ow_watchtower") : blueprintLoader.get("detail_road_shrine");
        }
        if (bKey.contains("FOREST")) {
            List<String> pool = List.of("ow_sunken_chapel", "ow_watchtower", "detail_road_shrine");
            return blueprintLoader.get(pool.get(random.nextInt(pool.size())));
        }
        // NOTE: ow_aqueduct_arch has been permanently moved out of Plains and strictly placed underwater in Oceans (Y < 55)!
        List<String> plainsPool = new ArrayList<>(List.of("village_plains_library", "ow_ranger_camp", "detail_road_shrine"));
        return blueprintLoader.get(plainsPool.get(random.nextInt(plainsPool.size())));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryOpen(InventoryOpenEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof Chest) && !(holder instanceof Barrel)) return;

        // Never overwrite vanilla LootTables (e.g., Ruined Nether Portals, Dungeons, Villages)
        if (holder instanceof Chest chest && chest.getLootTable() != null) return;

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
        for (BlockState tile : chunk.getTileEntities()) {
            if (tile instanceof Chest chest) {
                if (chest.getLootTable() != null) continue;
                Block b = tile.getBlock();
                LootHelper.LootTier tier = switch (env) {
                    case NETHER -> LootHelper.LootTier.NETHER_RUIN;
                    case THE_END -> LootHelper.LootTier.END_RUIN;
                    default -> LootHelper.LootTier.OVERWORLD_RUIN;
                };
                lootHelper.populateContainerBlock(b, random, tier, true);
            }
        }
    }

    private int findOceanFloor(World world, int x, int z) {
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        for (int y = Math.min(54, seaLevel - 4); y > world.getMinHeight() + 10; y--) {
            Material m = world.getBlockAt(x, y, z).getType();
            Material above = world.getBlockAt(x, y + 1, z).getType();
            if ((m == Material.SAND || m == Material.GRAVEL || m == Material.CLAY || m == Material.STONE || m == Material.SANDSTONE || m == Material.CALCITE)
                    && above == Material.WATER) {
                return y;
            }
        }
        return -1;
    }

    private int findOverworldSurface(World world, int x, int z) {
        int top = Math.min(world.getMaxHeight() - 16, 165);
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
