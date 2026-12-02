package com.kwokku.terra.populator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.tree.FractalTreeBuilder;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

public class OverworldPopulator extends BlockPopulator {

    private final KwokkuTerraPlugin plugin;

    public OverworldPopulator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        if (plugin.getPluginConfig().isLuminousOceansEnabled()) {
            populateLuminousOcean(region, seaLevel, baseX, baseZ, random);
        }

        if (plugin.getPluginConfig().isCaveDecorationsEnabled()) {
            populateTerraCaveDetails(worldInfo, region, baseX, baseZ, random);
        }

        for (int i = 0; i < 8; i++) {
            int wx = baseX + 1 + random.nextInt(14);
            int wz = baseZ + 1 + random.nextInt(14);
            if (!region.isInRegion(wx, seaLevel + 3, wz)) continue;

            Material atSea = region.getType(wx, seaLevel, wz);
            if (atSea == Material.WATER) {
                if (region.getType(wx, seaLevel + 1, wz).isAir() && random.nextInt(5) == 0 && isNearLand(region, wx, seaLevel, wz)) {
                    region.setType(wx, seaLevel + 1, wz, Material.LILY_PAD);
                }
            } else if ((atSea == Material.GRASS_BLOCK || atSea == Material.SAND || atSea == Material.DIRT)
                    && region.getType(wx, seaLevel + 1, wz).isAir()
                    && isAdjacentToWater(region, wx, seaLevel, wz)) {
                if (random.nextInt(3) != 0) {
                    int h = 2 + random.nextInt(3);
                    for (int dy = 1; dy <= h; dy++) {
                        if (region.isInRegion(wx, seaLevel + dy, wz) && region.getType(wx, seaLevel + dy, wz).isAir()) {
                            region.setType(wx, seaLevel + dy, wz, Material.SUGAR_CANE);
                        }
                    }
                } else {
                    Material flower = switch (random.nextInt(4)) {
                        case 0 -> Material.CORNFLOWER;
                        case 1 -> Material.OXEYE_DAISY;
                        case 2 -> Material.AZURE_BLUET;
                        default -> Material.POPPY;
                    };
                    region.setType(wx, seaLevel + 1, wz, flower);
                }
            }
        }

        if (plugin.getPluginConfig().isDenseFractalTreesEnabled()) {
            int density = plugin.getPluginConfig().getFractalTreeDensity();
            double plainsChance = plugin.getPluginConfig().getPlainsTreeChance();
            double savannaChance = plugin.getPluginConfig().getSavannaTreeChance();
            double snowyChance = plugin.getPluginConfig().getSnowyTreeChance();

            for (int t = 0; t < density; t++) {
                int wx = baseX + 3 + random.nextInt(10);
                int wz = baseZ + 3 + random.nextInt(10);
                int surfY = findSurfaceY(region, worldInfo.getMaxHeight(), seaLevel, wx, wz);
                if (surfY <= seaLevel + 1 || surfY > 134) continue;

                Biome biome = region.getBiome(wx, surfY, wz);
                String bKey = CompatUtils.biomeKey(biome);

                // Clear top snow carpet at trunk spot before growing custom tree
                if (region.isInRegion(wx, surfY + 1, wz) && region.getType(wx, surfY + 1, wz) == Material.SNOW) {
                    region.setType(wx, surfY + 1, wz, Material.AIR);
                }

                if (bKey.contains("SNOWY_TAIGA")) {
                    FractalTreeBuilder.buildGiantSpruce(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("SNOWY_PLAINS") || bKey.contains("SNOWY_SLOPES")) {
                    // Fixed: Snowy plains & slopes now spawn scattered Giant Spruce trees instead of falling into Plains
                    if (t == 0 && random.nextDouble() < snowyChance) {
                        FractalTreeBuilder.buildGiantSpruce(region, wx, surfY + 1, wz, random);
                    }
                } else if (bKey.contains("FOREST")) {
                    FractalTreeBuilder.buildAncientOak(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("TAIGA")) {
                    FractalTreeBuilder.buildGiantSpruce(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("BIRCH") || bKey.contains("MEADOW")) {
                    if (t < 2) FractalTreeBuilder.buildTallBirch(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("JUNGLE")) {
                    FractalTreeBuilder.buildJungleCanopyTree(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("SAVANNA")) {
                    if (t == 0 && random.nextDouble() < savannaChance) {
                        FractalTreeBuilder.buildSavannaAcacia(region, wx, surfY + 1, wz, random);
                    }
                } else if (bKey.contains("SWAMP")) {
                    if (t < 2) FractalTreeBuilder.buildSwampWillow(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("PLAINS")) {
                    if (t == 0 && random.nextDouble() < plainsChance) {
                        FractalTreeBuilder.buildAncientOak(region, wx, surfY + 1, wz, random);
                    }
                }
            }
        }

        // Surface rocks / ice boulders / fallen logs
        if (random.nextInt(3) == 0) {
            int wx = baseX + 3 + random.nextInt(10);
            int wz = baseZ + 3 + random.nextInt(10);
            int surfY = findSurfaceY(region, worldInfo.getMaxHeight(), seaLevel, wx, wz);
            if (surfY > seaLevel && surfY < 132) {
                String bKey = CompatUtils.biomeKey(region.getBiome(wx, surfY, wz));
                if (bKey.contains("SNOWY")) {
                    placeSnowyIceOutcrop(region, wx, surfY + 1, wz, random);
                } else if (random.nextBoolean()) {
                    placeMossyBoulder(region, wx, surfY + 1, wz, random);
                } else {
                    placeFallenLog(region, wx, surfY + 1, wz, random);
                }
            }
        }

        if (plugin.getPluginConfig().isRichOresEnabled()) {
            spawnExtraOreVeins(worldInfo, region, baseX, baseZ, random);
        }
    }

    /**
     * Terra-style underground cave details:
     * Only touches natural stone/deepslate and cave_air so vanilla mineshafts,
     * dungeons, trial chambers, strongholds and ores remain 100% untouched.
     */
    private void populateTerraCaveDetails(WorldInfo info, LimitedRegion region, int baseX, int baseZ, Random random) {
        int minY = info.getMinHeight() + 10;
        int maxY = 48;

        for (int i = 0; i < 10; i++) {
            int wx = baseX + 2 + random.nextInt(12);
            int wz = baseZ + 2 + random.nextInt(12);
            int y = minY + random.nextInt(Math.max(1, maxY - minY));
            if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y + 1, wz) || !region.isInRegion(wx, y - 1, wz)) {
                continue;
            }

            Material here = region.getType(wx, y, wz);
            if (here != Material.CAVE_AIR) continue;

            Material above = region.getType(wx, y + 1, wz);
            Material below = region.getType(wx, y - 1, wz);

            // Ceiling stalactite / moss patch
            if (isNaturalRock(above) && y > 0 && random.nextInt(3) == 0) {
                if (random.nextBoolean()) {
                    region.setType(wx, y + 1, wz, Material.DRIPSTONE_BLOCK);
                    region.setType(wx, y, wz, Material.POINTED_DRIPSTONE);
                } else {
                    region.setType(wx, y + 1, wz, Material.MOSS_BLOCK);
                    region.setType(wx, y, wz, Material.GLOW_LICHEN);
                }
            }

            // Floor stalagmite / mossy cavern patch
            if (isNaturalRock(below) && random.nextInt(3) == 0) {
                if (y > 4 && random.nextInt(3) == 0) {
                    region.setType(wx, y - 1, wz, Material.MOSS_BLOCK);
                    region.setType(wx, y, wz, Material.MOSS_CARPET);
                } else {
                    region.setType(wx, y - 1, wz, Material.DRIPSTONE_BLOCK);
                    region.setType(wx, y, wz, Material.POINTED_DRIPSTONE);
                }
            }
        }
    }

    private boolean isNaturalRock(Material m) {
        return m == Material.STONE || m == Material.DEEPSLATE || m == Material.TUFF;
    }

    private void populateLuminousOcean(LimitedRegion region, int seaLevel, int baseX, int baseZ, Random random) {
        for (int i = 0; i < 10; i++) {
            int wx = baseX + 2 + random.nextInt(12);
            int wz = baseZ + 2 + random.nextInt(12);
            if (!region.isInRegion(wx, seaLevel, wz)) continue;
            if (region.getType(wx, seaLevel, wz) != Material.WATER) continue;

            for (int y = seaLevel - 1; y >= seaLevel - 38; y--) {
                if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y + 1, wz)) break;
                Material floor = region.getType(wx, y, wz);
                if (floor.isSolid() && floor != Material.WATER && region.getType(wx, y + 1, wz) == Material.WATER) {
                    String bKey = CompatUtils.biomeKey(region.getBiome(wx, y, wz));
                    if (bKey.contains("WARM_OCEAN") && random.nextInt(2) == 0) {
                        Material coral = switch (random.nextInt(5)) {
                            case 0 -> Material.BRAIN_CORAL_BLOCK;
                            case 1 -> Material.BUBBLE_CORAL_BLOCK;
                            case 2 -> Material.FIRE_CORAL_BLOCK;
                            case 3 -> Material.HORN_CORAL_BLOCK;
                            default -> Material.TUBE_CORAL_BLOCK;
                        };
                        region.setType(wx, y, wz, coral);
                        if (random.nextInt(3) == 0 && region.isInRegion(wx, y - 1, wz)) {
                            region.setType(wx, y - 1, wz, Material.SEA_LANTERN);
                        }
                        if (random.nextInt(2) == 0 && region.getType(wx, y + 1, wz) == Material.WATER) {
                            region.setType(wx, y + 1, wz, Material.SEA_PICKLE);
                        }
                    } else if (bKey.contains("DEEP_OCEAN") && random.nextInt(3) == 0) {
                        region.setType(wx, y, wz, Material.SEA_LANTERN);
                        if (region.isInRegion(wx, y + 1, wz) && region.getType(wx, y + 1, wz) == Material.WATER) {
                            region.setType(wx, y + 1, wz, Material.TALL_SEAGRASS);
                        }
                    } else {
                        if (random.nextInt(3) == 0) {
                            int kelpH = 2 + Math.min(6, random.nextInt(7));
                            for (int kh = 1; kh <= kelpH; kh++) {
                                if (!region.isInRegion(wx, y + kh, wz)) break;
                                if (region.getType(wx, y + kh, wz) == Material.WATER) {
                                    region.setType(wx, y + kh, wz, Material.KELP_PLANT);
                                } else {
                                    break;
                                }
                            }
                        } else if (random.nextBoolean()) {
                            region.setType(wx, y + 1, wz, Material.SEAGRASS);
                        }
                    }
                    break;
                }
            }
        }
    }

    private int findSurfaceY(LimitedRegion region, int maxH, int seaLevel, int x, int z) {
        for (int y = Math.min(maxH - 12, 136); y > seaLevel; y--) {
            if (!region.isInRegion(x, y, z) || !region.isInRegion(x, y + 1, z)) continue;
            Material m = region.getType(x, y, z);
            Material above = region.getType(x, y + 1, z);
            if ((m == Material.GRASS_BLOCK || m == Material.PODZOL || m == Material.MUD || m == Material.SNOW_BLOCK)
                    && (above.isAir() || above == Material.SNOW)) {
                return y;
            }
        }
        return -1;
    }

    private void spawnExtraOreVeins(WorldInfo info, LimitedRegion region, int baseX, int baseZ, Random random) {
        int minY = info.getMinHeight();
        placeVein(region, baseX + random.nextInt(16), 10 + random.nextInt(85), baseZ + random.nextInt(16), Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE, 7, random);
        placeVein(region, baseX + random.nextInt(16), 20 + random.nextInt(90), baseZ + random.nextInt(16), Material.COAL_ORE, Material.DEEPSLATE_COAL_ORE, 9, random);
        placeVein(region, baseX + random.nextInt(16), 5 + random.nextInt(65), baseZ + random.nextInt(16), Material.COPPER_ORE, Material.DEEPSLATE_COPPER_ORE, 7, random);
        placeVein(region, baseX + random.nextInt(16), minY + 12 + random.nextInt(60), baseZ + random.nextInt(16), Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE, 6, random);
        placeVein(region, baseX + random.nextInt(16), minY + 8 + random.nextInt(40), baseZ + random.nextInt(16), Material.REDSTONE_ORE, Material.DEEPSLATE_REDSTONE_ORE, 6, random);
        placeVein(region, baseX + random.nextInt(16), minY + 16 + random.nextInt(45), baseZ + random.nextInt(16), Material.LAPIS_ORE, Material.DEEPSLATE_LAPIS_ORE, 5, random);

        if (random.nextInt(2) == 0) {
            placeVein(region, baseX + random.nextInt(16), minY + 6 + random.nextInt(24), baseZ + random.nextInt(16), Material.DIAMOND_ORE, Material.DEEPSLATE_DIAMOND_ORE, 5, random);
        }
        if (random.nextInt(3) == 0) {
            placeVein(region, baseX + random.nextInt(16), 40 + random.nextInt(80), baseZ + random.nextInt(16), Material.EMERALD_ORE, Material.DEEPSLATE_EMERALD_ORE, 3, random);
        }
    }

    private void placeVein(LimitedRegion region, int sx, int sy, int sz, Material stoneOre, Material deepOre, int size, Random random) {
        int x = sx, y = sy, z = sz;
        for (int i = 0; i < size; i++) {
            if (region.isInRegion(x, y, z)) {
                Material cur = region.getType(x, y, z);
                // Only replace pure STONE or DEEPSLATE/TUFF so existing ores and vanilla structures are untouched
                if (cur == Material.STONE) {
                    region.setType(x, y, z, stoneOre);
                } else if (cur == Material.DEEPSLATE || cur == Material.TUFF) {
                    region.setType(x, y, z, deepOre);
                }
            }
            x += random.nextInt(3) - 1;
            y += random.nextInt(3) - 1;
            z += random.nextInt(3) - 1;
        }
    }

    private boolean isAdjacentToWater(LimitedRegion region, int x, int y, int z) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            if (region.isInRegion(x + d[0], y, z + d[1]) && region.getType(x + d[0], y, z + d[1]) == Material.WATER) {
                return true;
            }
        }
        return false;
    }

    private boolean isNearLand(LimitedRegion region, int x, int y, int z) {
        int[][] dirs = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int[] d : dirs) {
            if (region.isInRegion(x + d[0], y, z + d[1]) && region.getType(x + d[0], y, z + d[1]).isSolid()) {
                return true;
            }
        }
        return false;
    }

    private void placeSnowyIceOutcrop(LimitedRegion region, int x, int y, int z, Random random) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + dy > 2) continue;
                    if (!region.isInRegion(x + dx, y + dy, z + dz)) continue;
                    Material cur = region.getType(x + dx, y + dy, z + dz);
                    if (cur.isAir() || cur == Material.SNOW) {
                        region.setType(x + dx, y + dy, z + dz, random.nextBoolean() ? Material.PACKED_ICE : Material.COBBLESTONE);
                    }
                }
            }
        }
    }

    private void placeMossyBoulder(LimitedRegion region, int x, int y, int z, Random random) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + dy > 2) continue;
                    if (!region.isInRegion(x + dx, y + dy, z + dz)) continue;
                    region.setType(x + dx, y + dy, z + dz, random.nextBoolean() ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                }
            }
        }
    }

    private void placeFallenLog(LimitedRegion region, int x, int y, int z, Random random) {
        boolean alongX = random.nextBoolean();
        for (int i = 0; i < 4; i++) {
            int lx = alongX ? x + i : x;
            int lz = alongX ? z : z + i;
            if (!region.isInRegion(lx, y, lz) || !region.isInRegion(lx, y - 1, lz)) continue;
            if (region.getType(lx, y - 1, lz).isSolid() && region.getType(lx, y, lz).isAir()) {
                region.setType(lx, y, lz, Material.OAK_LOG);
                if (random.nextInt(3) == 0 && region.isInRegion(lx, y + 1, lz) && region.getType(lx, y + 1, lz).isAir()) {
                    region.setType(lx, y + 1, lz, Material.MOSS_CARPET);
                }
            }
        }
    }
}
