package com.kwokku.terra.populator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.structure.CustomStructureBuilder;
import com.kwokku.terra.structure.CustomTreeBuilder;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.PointedDripstone;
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
        long seed = worldInfo.getSeed();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int minY = worldInfo.getMinHeight();
        int maxY = worldInfo.getMaxHeight();
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        double structFreq = plugin.getPluginConfig().getStructureFrequency();

        CustomBiome centerBiome = BiomeSampler.sampleOverworld(seed, baseX + 8, baseZ + 8);

        if (CustomStructureBuilder.isSanctumChunk(seed, chunkX, chunkZ)) {
            int sanctumY = Math.max(minY + 18, -18);
            CustomStructureBuilder.buildEndRiftSanctum(region, baseX + 8, sanctumY, baseZ + 8, random);
        }

        int attempts = switch (centerBiome) {
            case LUMINOUS_CRYSTALWOOD, SAKURA_HIGHLANDS, WHISPERING_MIRE -> 6;
            case EMERALD_KARST, AETHER_SPIRES -> 5;
            case FROSTSPIRE_GLACIER, ASHEN_CALDERA, OBSIDIAN_RIFT -> 3;
            default -> 2;
        };

        for (int i = 0; i < attempts; i++) {
            int wx = baseX + 2 + random.nextInt(12);
            int wz = baseZ + 2 + random.nextInt(12);
            int topY = findGroundY(region, wx, wz, Math.min(maxY - 20, 145), seaLevel);
            if (topY <= seaLevel) continue;

            Material ground = region.getType(wx, topY, wz);
            CustomBiome biome = BiomeSampler.sampleOverworld(seed, wx, wz);

            switch (biome) {
                case SAKURA_HIGHLANDS -> {
                    if (ground == Material.GRASS_BLOCK && random.nextInt(2) == 0) {
                        CustomTreeBuilder.buildSakuraTree(region, wx, topY + 1, wz, random);
                    }
                }
                case LUMINOUS_CRYSTALWOOD -> {
                    if (random.nextInt(3) == 0) {
                        CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                                Material.AMETHYST_BLOCK, Material.SEA_LANTERN);
                    } else if (ground == Material.GRASS_BLOCK || ground == Material.WARPED_NYLIUM || ground == Material.MOSS_BLOCK) {
                        CustomTreeBuilder.buildCrystalTree(region, wx, topY + 1, wz, random);
                    }
                }
                case AETHER_SPIRES, EMERALD_KARST -> {
                    if (ground == Material.GRASS_BLOCK || ground == Material.MOSS_BLOCK) {
                        CustomTreeBuilder.buildAncientSpireTree(region, wx, topY + 1, wz, random);
                    }
                }
                case WHISPERING_MIRE -> {
                    if (ground == Material.MUD || ground == Material.MOSS_BLOCK) {
                        CustomTreeBuilder.buildMireMegatree(region, wx, topY + 1, wz, random);
                    }
                }
                case ASHEN_CALDERA -> {
                    if (ground == Material.BASALT || ground == Material.BLACKSTONE) {
                        if (random.nextInt(3) == 0) {
                            CustomTreeBuilder.buildCharredTree(region, wx, topY + 1, wz, random);
                        } else {
                            CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                                    Material.OBSIDIAN, Material.MAGMA_BLOCK);
                        }
                    }
                }
                case FROSTSPIRE_GLACIER -> {
                    if (ground == Material.SNOW_BLOCK || ground == Material.PACKED_ICE || ground == Material.BLUE_ICE) {
                        CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                                Material.PACKED_ICE, Material.BLUE_ICE);
                    }
                }
                case OBSIDIAN_RIFT -> {
                    CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                            Material.OBSIDIAN, Material.CRYING_OBSIDIAN);
                }
                case SALTFLAT_MIRAGE -> {
                    if (random.nextInt(4) == 0) {
                        CustomTreeBuilder.buildCrystalSpike(region, wx, topY + 1, wz, random,
                                Material.BONE_BLOCK, Material.SMOOTH_QUARTZ);
                    }
                }
                case CRIMSON_CANYONLANDS -> {
                    if (random.nextInt(4) == 0) {
                        CustomTreeBuilder.buildCharredTree(region, wx, topY + 1, wz, random);
                    }
                }
                default -> {}
            }
        }

        populateGroundFoliage(region, seed, baseX, baseZ, seaLevel, maxY, random);

        if (plugin.getPluginConfig().isRealisticCaves()) {
            populateCaveSpeleothems(region, baseX, baseZ, minY, random);
        }

        if (structFreq > 0.0) {
            double roll = random.nextDouble();
            int cx = baseX + 8;
            int cz = baseZ + 8;
            int surfY = findGroundY(region, cx, cz, Math.min(maxY - 25, 140), seaLevel);

            if (surfY > seaLevel + 2 && roll < 0.0085 * structFreq) {
                CustomStructureBuilder.buildWatchtower(region, cx, surfY, cz, random);
            } else if (surfY > seaLevel + 1 && roll >= 0.0085 * structFreq && roll < 0.0175 * structFreq) {
                CustomStructureBuilder.buildRelicShrine(region, cx, surfY, cz, random);
            } else if (plugin.getPluginConfig().isFloatingIslands() && maxY >= 200
                    && roll >= 0.0175 * structFreq && roll < 0.0235 * structFreq) {
                int skyY = 152 + random.nextInt(26);
                CustomStructureBuilder.buildFloatingMonolith(region, cx, skyY, cz, random);
            } else if (roll >= 0.0235 * structFreq && roll < 0.0325 * structFreq) {
                int vaultY = -28 + random.nextInt(26);
                CustomStructureBuilder.buildDwarfVault(region, cx, vaultY, cz, random);
            }
        }
    }

    private void populateGroundFoliage(LimitedRegion region, long seed, int baseX, int baseZ,
                                       int seaLevel, int maxY, Random random) {
        Material petals = CompatUtils.pinkPetals();
        Material grass = CompatUtils.shortGrass();
        for (int i = 0; i < 24; i++) {
            int wx = baseX + random.nextInt(16);
            int wz = baseZ + random.nextInt(16);
            int topY = findGroundY(region, wx, wz, Math.min(maxY - 10, 145), seaLevel);
            if (topY <= seaLevel || !region.isInRegion(wx, topY + 1, wz)) continue;
            if (region.getType(wx, topY + 1, wz) != Material.AIR) continue;

            Material ground = region.getType(wx, topY, wz);
            CustomBiome biome = BiomeSampler.sampleOverworld(seed, wx, wz);

            if (biome == CustomBiome.SAKURA_HIGHLANDS && ground == Material.GRASS_BLOCK) {
                region.setType(wx, topY + 1, wz, random.nextInt(3) == 0 ? petals : grass);
            } else if (biome == CustomBiome.EMERALD_KARST && ground == Material.GRASS_BLOCK) {
                if (random.nextInt(5) == 0) {
                    int bamH = 3 + random.nextInt(6);
                    for (int b = 1; b <= bamH; b++) {
                        if (region.isInRegion(wx, topY + b, wz) && region.getType(wx, topY + b, wz) == Material.AIR) {
                            region.setType(wx, topY + b, wz, Material.BAMBOO);
                        }
                    }
                } else {
                    region.setType(wx, topY + 1, wz, random.nextInt(4) == 0 ? Material.AZURE_BLUET : grass);
                }
            } else if (biome == CustomBiome.LUMINOUS_CRYSTALWOOD && (ground == Material.WARPED_NYLIUM || ground == Material.GRASS_BLOCK)) {
                region.setType(wx, topY + 1, wz, random.nextBoolean() ? Material.WARPED_ROOTS : Material.WARPED_FUNGUS);
            } else if (biome == CustomBiome.AETHER_SPIRES && (ground == Material.GRASS_BLOCK || ground == Material.MOSS_BLOCK)) {
                region.setType(wx, topY + 1, wz, random.nextInt(5) == 0 ? Material.BLUE_ORCHID : grass);
            } else if (biome == CustomBiome.OBSIDIAN_RIFT && ground == Material.OBSIDIAN && random.nextInt(6) == 0) {
                region.setType(wx, topY, wz, Material.SOUL_SOIL);
                region.setType(wx, topY + 1, wz, Material.SOUL_FIRE);
            }
        }
    }

    private void populateCaveSpeleothems(LimitedRegion region, int baseX, int baseZ, int minY, Random random) {
        for (int i = 0; i < 14; i++) {
            int wx = baseX + random.nextInt(16);
            int wz = baseZ + random.nextInt(16);
            for (int y = minY + 12; y < 38; y += 3) {
                if (!region.isInRegion(wx, y, wz)) continue;
                if (region.getType(wx, y, wz) != Material.AIR) continue;

                if (region.getType(wx, y + 1, wz).isSolid() && random.nextInt(5) == 0) {
                    int len = 1 + random.nextInt(4);
                    placeDripstoneColumn(region, wx, y, wz, len, BlockFace.DOWN);
                }
                if (region.getType(wx, y - 1, wz).isSolid() && random.nextInt(6) == 0) {
                    int len = 1 + random.nextInt(3);
                    placeDripstoneColumn(region, wx, y, wz, len, BlockFace.UP);
                }
            }
        }
    }

    private void placeDripstoneColumn(LimitedRegion region, int x, int startY, int z, int len, BlockFace dir) {
        int step = (dir == BlockFace.DOWN) ? -1 : 1;
        for (int i = 0; i < len; i++) {
            int cy = startY + i * step;
            if (!region.isInRegion(x, cy, z) || region.getType(x, cy, z) != Material.AIR) break;
            try {
                BlockData bd = Bukkit.createBlockData(Material.POINTED_DRIPSTONE);
                if (bd instanceof PointedDripstone pd) {
                    pd.setVerticalDirection(dir);
                    pd.setThickness(i == len - 1 ? PointedDripstone.Thickness.TIP
                            : (i == 0 ? PointedDripstone.Thickness.BASE : PointedDripstone.Thickness.MIDDLE));
                }
                region.setBlockData(x, cy, z, bd);
            } catch (Throwable e) {
                region.setType(x, cy, z, Material.POINTED_DRIPSTONE);
            }
        }
    }

    private int findGroundY(LimitedRegion region, int x, int z, int startY, int minSearchY) {
        for (int y = startY; y >= minSearchY - 4; y--) {
            if (!region.isInRegion(x, y, z)) continue;
            Material m = region.getType(x, y, z);
            if (m.isSolid() && m != Material.AIR) {
                return y;
            }
        }
        return -999;
    }
}
