package com.kwokku.terra.populator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.tree.FractalTreeBuilder;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.CaveVinesPlant;
import org.bukkit.block.data.type.PointedDripstone;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

public class OverworldPopulator extends BlockPopulator {

    private final KwokkuTerraPlugin plugin;
    private FastNoise caveZoneNoise;
    private long cachedSeed = Long.MIN_VALUE;

    public OverworldPopulator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    private synchronized FastNoise getCaveZoneNoise(long seed) {
        if (this.caveZoneNoise == null || this.cachedSeed != seed) {
            this.caveZoneNoise = new FastNoise(seed + 918273L);
            this.cachedSeed = seed;
        }
        return this.caveZoneNoise;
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
            populateTerraCaveBiomes(worldInfo, region, baseX, baseZ, random);
        }
        if (plugin.getPluginConfig().isMountainWaterfallsEnabled()) {
            tryPlaceMountainWaterfall(worldInfo, region, baseX, baseZ, random);
        }
        if (plugin.getPluginConfig().isExoticBiomesEnabled()) {
            populateExoticBiomeFeatures(worldInfo, region, seaLevel, baseX, baseZ, random);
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

        boolean christmas = plugin.getPluginConfig().isChristmasModeEnabled();

        if (plugin.getPluginConfig().isDenseFractalTreesEnabled()) {
            int density = plugin.getPluginConfig().getFractalTreeDensity();
            double plainsChance = plugin.getPluginConfig().getPlainsTreeChance();
            double savannaChance = plugin.getPluginConfig().getSavannaTreeChance();
            double snowyChance = plugin.getPluginConfig().getSnowyTreeChance();
            double palmChance = plugin.getPluginConfig().getPalmTreeChance();

            for (int t = 0; t < density; t++) {
                int wx = baseX + 3 + random.nextInt(10);
                int wz = baseZ + 3 + random.nextInt(10);
                int surfY = findSurfaceY(region, worldInfo.getMaxHeight(), seaLevel, wx, wz);
                if (surfY <= seaLevel + 1 || surfY > 152) continue;

                Biome biome = region.getBiome(wx, surfY, wz);
                String bKey = CompatUtils.biomeKey(biome);

                // Clear top snow carpet at trunk spot before growing custom tree
                if (region.isInRegion(wx, surfY + 1, wz) && region.getType(wx, surfY + 1, wz) == Material.SNOW) {
                    region.setType(wx, surfY + 1, wz, Material.AIR);
                }

                if (bKey.equals("BEACH") || bKey.contains("WARM_OCEAN")) {
                    if (t == 0 && random.nextDouble() < palmChance && surfY <= seaLevel + 4) {
                        FractalTreeBuilder.buildPalmTree(region, wx, surfY + 1, wz, random);
                    }
                } else if (bKey.contains("CHERRY")) {
                    if (t < 2) FractalTreeBuilder.buildGiantSakura(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("WARPED")) {
                    if (t < 2) FractalTreeBuilder.buildCrystalTree(region, wx, surfY + 1, wz, random);
                } else if (bKey.contains("SNOWY_TAIGA")) {
                    if (christmas && t == 0 && random.nextInt(3) == 0) {
                        FractalTreeBuilder.buildChristmasSpruce(region, wx, surfY + 1, wz, random);
                    } else {
                        FractalTreeBuilder.buildGiantSpruce(region, wx, surfY + 1, wz, random);
                    }
                } else if (bKey.contains("SNOWY_PLAINS") || bKey.contains("SNOWY_SLOPES") || bKey.contains("GROVE")) {
                    // Fixed snowy biome tree spawning + optional Christmas spruce trees
                    if (t == 0 && random.nextDouble() < snowyChance) {
                        if (christmas && random.nextInt(10) < 7) {
                            FractalTreeBuilder.buildChristmasSpruce(region, wx, surfY + 1, wz, random);
                        } else {
                            FractalTreeBuilder.buildGiantSpruce(region, wx, surfY + 1, wz, random);
                        }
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

        // Surface details: Christmas lampposts & holly berry bushes in snowy biomes, boulders & fallen logs elsewhere
        if (random.nextInt(2) == 0) {
            int wx = baseX + 3 + random.nextInt(10);
            int wz = baseZ + 3 + random.nextInt(10);
            int surfY = findSurfaceY(region, worldInfo.getMaxHeight(), seaLevel, wx, wz);
            if (surfY > seaLevel && surfY < 132) {
                String bKey = CompatUtils.biomeKey(region.getBiome(wx, surfY, wz));
                if (bKey.contains("SNOWY")) {
                    if (christmas && random.nextInt(3) == 0) {
                        placeChristmasLampPost(region, wx, surfY + 1, wz);
                    } else if (christmas && random.nextBoolean()) {
                        placeSnowyBerryPatch(region, wx, surfY, wz, random);
                    } else {
                        placeSnowyIceOutcrop(region, wx, surfY + 1, wz, random);
                    }
                } else if (random.nextInt(3) == 0) {
                    if (random.nextBoolean()) {
                        placeMossyBoulder(region, wx, surfY + 1, wz, random);
                    } else {
                        placeFallenLog(region, wx, surfY + 1, wz, random);
                    }
                }
            }
        }

        if (plugin.getPluginConfig().isRichOresEnabled()) {
            spawnExtraOreVeins(worldInfo, region, baseX, baseZ, random);
        }
    }

    /**
     * Terra-style clustered underground cave biomes:
     * - Frozen Caves under snowy surface biomes
     * - Lush Caves (moss ceilings, glowing cave vines, spore blossoms, azaleas)
     * - Dripstone Caves (multi-block stalactites & stalagmites)
     * - Crystalline Deep Caves (amethyst, calcite, glow lichen, magma pools)
     * Strictly replaces only STONE/DEEPSLATE/TUFF/CAVE_AIR -> 100% safe for vanilla structures & ores.
     */
    private void populateTerraCaveBiomes(WorldInfo info, LimitedRegion region, int baseX, int baseZ, Random random) {
        FastNoise zoneNoise = getCaveZoneNoise(info.getSeed());
        int minY = info.getMinHeight() + 10;
        int maxY = 48;

        for (int lx = 1; lx < 16; lx += 2) {
            int wx = baseX + lx;
            for (int lz = 1; lz < 16; lz += 2) {
                int wz = baseZ + lz;
                double zone = zoneNoise.fbm2D(wx * 0.0085, wz * 0.0085, 3, 2.0, 0.5);
                String surfBiome = CompatUtils.biomeKey(region.getBiome(wx, 70, wz));
                boolean isFrozenZone = surfBiome.contains("SNOWY") || surfBiome.contains("FROZEN");

                for (int y = minY; y <= maxY; y++) {
                    if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y + 1, wz) || !region.isInRegion(wx, y - 1, wz)) {
                        continue;
                    }
                    if (region.getType(wx, y, wz) != Material.CAVE_AIR) continue;

                    Material above = region.getType(wx, y + 1, wz);
                    Material below = region.getType(wx, y - 1, wz);

                    boolean isCeiling = isNaturalRock(above);
                    boolean isFloor = isNaturalRock(below);
                    if (!isCeiling && !isFloor) continue;

                    if (isFrozenZone && y > -12) {
                        if (isCeiling && random.nextInt(3) == 0) {
                            region.setType(wx, y + 1, wz, random.nextInt(4) == 0 ? Material.BLUE_ICE : Material.PACKED_ICE);
                            int icicleLen = 1 + random.nextInt(3);
                            for (int k = 0; k < icicleLen; k++) {
                                if (region.isInRegion(wx, y - k, wz) && region.getType(wx, y - k, wz) == Material.CAVE_AIR) {
                                    region.setType(wx, y - k, wz, Material.ICE);
                                } else {
                                    break;
                                }
                            }
                        }
                        if (isFloor && random.nextInt(2) == 0) {
                            region.setType(wx, y - 1, wz, random.nextBoolean() ? Material.SNOW_BLOCK : Material.PACKED_ICE);
                            if (random.nextBoolean()) {
                                region.setType(wx, y, wz, Material.SNOW);
                            }
                        }
                    } else if (zone > 0.16 && y > -14) {
                        // LUSH CAVE CLUSTER
                        if (isCeiling && random.nextInt(2) == 0) {
                            region.setType(wx, y + 1, wz, Material.MOSS_BLOCK);
                            int roll = random.nextInt(10);
                            if (roll < 4) {
                                placeGlowVine(region, wx, y, wz, 2 + random.nextInt(5), random);
                            } else if (roll == 4) {
                                region.setType(wx, y, wz, Material.SPORE_BLOSSOM);
                            } else if (roll == 5) {
                                region.setType(wx, y, wz, Material.GLOW_LICHEN);
                            }
                        }
                        if (isFloor && random.nextInt(2) == 0) {
                            region.setType(wx, y - 1, wz, random.nextInt(6) == 0 ? Material.CLAY : Material.MOSS_BLOCK);
                            int fRoll = random.nextInt(10);
                            if (fRoll < 4) {
                                region.setType(wx, y, wz, Material.MOSS_CARPET);
                            } else if (fRoll == 4) {
                                region.setType(wx, y, wz, random.nextBoolean() ? Material.AZALEA : Material.FLOWERING_AZALEA);
                            } else if (fRoll == 5) {
                                region.setType(wx, y, wz, Material.SHORT_GRASS);
                            }
                        }
                    } else if (zone < -0.14) {
                        // DRIPSTONE CAVE CLUSTER
                        if (isCeiling && random.nextInt(3) == 0) {
                            region.setType(wx, y + 1, wz, Material.DRIPSTONE_BLOCK);
                            placeDripstoneColumn(region, wx, y, wz, BlockFace.DOWN, 1 + random.nextInt(4));
                        }
                        if (isFloor && random.nextInt(3) == 0) {
                            region.setType(wx, y - 1, wz, Material.DRIPSTONE_BLOCK);
                            placeDripstoneColumn(region, wx, y, wz, BlockFace.UP, 1 + random.nextInt(3));
                        }
                    } else if (y < -8) {
                        // CRYSTALLINE DEEP CAVERN CLUSTER
                        if (isCeiling && random.nextInt(5) == 0) {
                            region.setType(wx, y + 1, wz, random.nextInt(3) == 0 ? Material.AMETHYST_BLOCK : Material.CALCITE);
                            if (random.nextInt(3) == 0) {
                                region.setType(wx, y, wz, Material.GLOW_LICHEN);
                            }
                        }
                        if (isFloor && random.nextInt(5) == 0) {
                            if (y <= minY + 4 && random.nextInt(3) == 0) {
                                region.setType(wx, y - 1, wz, Material.MAGMA_BLOCK);
                            } else {
                                region.setType(wx, y - 1, wz, random.nextInt(3) == 0 ? Material.AMETHYST_BLOCK : Material.CALCITE);
                                if (random.nextInt(4) == 0) {
                                    region.setType(wx, y, wz, Material.AMETHYST_CLUSTER);
                                }
                            }
                        }
                    } else {
                        // Classic stone cave accents: light glow lichen & occasional stalactite
                        if (isCeiling && random.nextInt(9) == 0) {
                            region.setType(wx, y, wz, Material.GLOW_LICHEN);
                        } else if (isFloor && random.nextInt(10) == 0) {
                            region.setType(wx, y - 1, wz, Material.MOSSY_COBBLESTONE);
                        }
                    }
                }
            }
        }
    }

    private void placeGlowVine(LimitedRegion region, int x, int startY, int z, int length, Random random) {
        int placed = 0;
        for (int i = 0; i < length; i++) {
            int cy = startY - i;
            if (!region.isInRegion(x, cy, z) || region.getType(x, cy, z) != Material.CAVE_AIR) break;
            placed++;
        }
        for (int i = 0; i < placed; i++) {
            int cy = startY - i;
            boolean isTip = (i == placed - 1);
            Material mat = isTip ? Material.CAVE_VINES : Material.CAVE_VINES_PLANT;
            BlockData data = mat.createBlockData();
            if (data instanceof CaveVinesPlant cvp && random.nextInt(3) == 0) {
                cvp.setBerries(true);
            }
            region.setBlockData(x, cy, z, data);
        }
    }

    private void placeDripstoneColumn(LimitedRegion region, int x, int startY, int z, BlockFace dir, int maxLen) {
        int step = (dir == BlockFace.DOWN) ? -1 : 1;
        int actualLen = 0;
        for (int i = 0; i < maxLen; i++) {
            int cy = startY + i * step;
            if (!region.isInRegion(x, cy, z) || region.getType(x, cy, z) != Material.CAVE_AIR) break;
            actualLen++;
        }
        for (int i = 0; i < actualLen; i++) {
            int cy = startY + i * step;
            BlockData data = Material.POINTED_DRIPSTONE.createBlockData();
            if (data instanceof PointedDripstone pd) {
                pd.setVerticalDirection(dir);
                if (i == actualLen - 1) {
                    pd.setThickness(PointedDripstone.Thickness.TIP);
                } else if (i == actualLen - 2) {
                    pd.setThickness(PointedDripstone.Thickness.FRUSTUM);
                } else if (i == 0) {
                    pd.setThickness(PointedDripstone.Thickness.BASE);
                } else {
                    pd.setThickness(PointedDripstone.Thickness.MIDDLE);
                }
            }
            region.setBlockData(x, cy, z, data);
        }
    }

    private void placeChristmasLampPost(LimitedRegion region, int x, int y, int z) {
        if (!region.isInRegion(x, y + 4, z) || !region.isInRegion(x + 1, y + 3, z)) return;
        for (int dy = 0; dy <= 3; dy++) {
            region.setType(x, y + dy, z, dy == 0 ? Material.SPRUCE_LOG : Material.SPRUCE_FENCE);
        }
        region.setType(x, y + 4, z, Material.SPRUCE_SLAB);
        region.setType(x + 1, y + 3, z, Material.SPRUCE_FENCE);
        if (region.getType(x + 1, y + 2, z).isAir() || region.getType(x + 1, y + 2, z) == Material.SNOW) {
            region.setType(x + 1, y + 2, z, Material.LANTERN);
        }
    }

    private void placeSnowyBerryPatch(LimitedRegion region, int x, int surfY, int z, Random random) {
        for (int i = 0; i < 4; i++) {
            int bx = x + random.nextInt(5) - 2;
            int bz = z + random.nextInt(5) - 2;
            if (!region.isInRegion(bx, surfY, bz) || !region.isInRegion(bx, surfY + 1, bz)) continue;
            Material ground = region.getType(bx, surfY, bz);
            Material above = region.getType(bx, surfY + 1, bz);
            if ((ground == Material.GRASS_BLOCK || ground == Material.SNOW_BLOCK || ground == Material.DIRT)
                    && (above.isAir() || above == Material.SNOW)) {
                if (ground == Material.SNOW_BLOCK) {
                    region.setType(bx, surfY, bz, Material.GRASS_BLOCK);
                }
                BlockData bush = Material.SWEET_BERRY_BUSH.createBlockData();
                if (bush instanceof Ageable age) {
                    age.setAge(3);
                }
                region.setBlockData(bx, surfY + 1, bz, bush);
            }
        }
    }


    /**
     * Spawns dramatic high-altitude mountain waterfalls pouring out of steep cliff faces.
     */
    private void tryPlaceMountainWaterfall(WorldInfo info, LimitedRegion region, int baseX, int baseZ, Random random) {
        if (random.nextInt(5) != 0) return;
        int wx = baseX + 4 + random.nextInt(8);
        int wz = baseZ + 4 + random.nextInt(8);
        int maxScan = Math.min(info.getMaxHeight() - 16, 175);

        for (int y = maxScan; y >= 104; y--) {
            if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y - 6, wz)) continue;
            Material cur = region.getType(wx, y, wz);
            if (!isNaturalRock(cur) && cur != Material.ANDESITE && cur != Material.CALCITE) continue;

            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int ax = wx + d[0];
                int az = wz + d[1];
                if (!region.isInRegion(ax, y, az) || !region.isInRegion(ax, y - 6, az)) continue;
                if (region.getType(ax, y, az).isAir()
                        && region.getType(ax, y - 2, az).isAir()
                        && region.getType(ax, y - 5, az).isAir()) {
                    // Solid back and bottom niche so water cascades cleanly over the cliff
                    if (region.isInRegion(wx, y - 1, wz) && region.getType(wx, y - 1, wz).isSolid()) {
                        region.setType(wx, y, wz, Material.WATER);
                        return;
                    }
                }
            }
        }
    }


    private void populateExoticBiomeFeatures(WorldInfo info, LimitedRegion region, int seaLevel, int baseX, int baseZ, Random random) {
        int cx = baseX + 8;
        int cz = baseZ + 8;
        CustomBiome cb = BiomeSampler.sampleOverworldSafe(
                info.getSeed(), cx, cz,
                seaLevel,
                plugin.getPluginConfig().getBaseHeight(),
                plugin.getPluginConfig().getMountainBoost(),
                plugin.getPluginConfig().getDeepOceanDepth(),
                plugin.getPluginConfig().isRiversEnabled(),
                plugin.getPluginConfig().isClassicBiomesMerged(),
                plugin.getPluginConfig().isExoticBiomesEnabled(),
                plugin.getPluginConfig().getExoticBiomeRarity()
        );
        if (cb == null) {
            return;
        }

        for (int i = 0; i < 3; i++) {
            int wx = baseX + 3 + random.nextInt(10);
            int wz = baseZ + 3 + random.nextInt(10);
            int surfY = findSurfaceY(region, info.getMaxHeight(), seaLevel, wx, wz);
            if (surfY <= seaLevel + 1 || surfY > 175) continue;

            switch (cb) {
                case FROSTSPIRE_GLACIER -> {
                    if (random.nextInt(2) == 0) {
                        int h = 6 + random.nextInt(11);
                        for (int dy = 1; dy <= h; dy++) {
                            if (!region.isInRegion(wx, surfY + dy, wz)) break;
                            Material ice = (dy > h - 3) ? Material.BLUE_ICE : Material.PACKED_ICE;
                            region.setType(wx, surfY + dy, wz, ice);
                            if (dy <= h / 2) {
                                int[][] side = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                                for (int[] s : side) {
                                    if (region.isInRegion(wx + s[0], surfY + dy, wz + s[1]) && random.nextBoolean()) {
                                        region.setType(wx + s[0], surfY + dy, wz + s[1], Material.PACKED_ICE);
                                    }
                                }
                            }
                        }
                    }
                }
                case LUMINOUS_CRYSTALWOOD -> {
                    if (random.nextInt(2) == 0) {
                        int h = 4 + random.nextInt(7);
                        for (int dy = 1; dy <= h; dy++) {
                            if (!region.isInRegion(wx, surfY + dy, wz)) break;
                            region.setType(wx, surfY + dy, wz, dy == h ? Material.AMETHYST_CLUSTER : Material.AMETHYST_BLOCK);
                        }
                    } else if (i == 0) {
                        FractalTreeBuilder.buildCrystalTree(region, wx, surfY + 1, wz, random);
                    }
                }
                case SAKURA_HIGHLANDS -> {
                    if (i == 0 && random.nextInt(2) == 0) {
                        FractalTreeBuilder.buildGiantSakura(region, wx, surfY + 1, wz, random);
                    } else if (region.isInRegion(wx, surfY + 1, wz) && region.getType(wx, surfY + 1, wz).isAir()
                            && region.getType(wx, surfY, wz) == Material.GRASS_BLOCK) {
                        region.setType(wx, surfY + 1, wz, Material.PINK_PETALS);
                    }
                }
                case SALTFLAT_MIRAGE -> {
                    // Ancient bleached bone-block ribs sticking out of the white salt flat
                    if (i == 0 && random.nextInt(4) == 0) {
                        for (int dy = 1; dy <= 5; dy++) {
                            if (region.isInRegion(wx, surfY + dy, wz)) {
                                region.setType(wx, surfY + dy, wz, Material.BONE_BLOCK);
                            }
                        }
                        if (region.isInRegion(wx + 1, surfY + 5, wz)) region.setType(wx + 1, surfY + 5, wz, Material.BONE_BLOCK);
                        if (region.isInRegion(wx + 2, surfY + 4, wz)) region.setType(wx + 2, surfY + 4, wz, Material.BONE_BLOCK);
                    }
                }
                case OBSIDIAN_RIFT -> {
                    if (random.nextInt(2) == 0) {
                        int h = 3 + random.nextInt(6);
                        for (int dy = 1; dy <= h; dy++) {
                            if (region.isInRegion(wx, surfY + dy, wz)) {
                                region.setType(wx, surfY + dy, wz, dy == h ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN);
                            }
                        }
                    } else if (region.isInRegion(wx, surfY + 1, wz) && region.getType(wx, surfY + 1, wz).isAir()) {
                        region.setType(wx, surfY, wz, Material.SOUL_SOIL);
                        region.setType(wx, surfY + 1, wz, Material.SOUL_FIRE);
                    }
                }
                case ASHEN_CALDERA -> {
                    if (i == 0 && random.nextInt(3) == 0) {
                        int h = 3 + random.nextInt(5);
                        for (int dy = 1; dy <= h; dy++) {
                            if (region.isInRegion(wx, surfY + dy, wz)) {
                                region.setType(wx, surfY + dy, wz, Material.POLISHED_BASALT);
                            }
                        }
                        if (region.isInRegion(wx, surfY + h + 1, wz)) {
                            region.setType(wx, surfY + h + 1, wz, Material.MAGMA_BLOCK);
                        }
                    }
                }
                case EMERALD_KARST, AETHER_SPIRES -> {
                    if (region.isInRegion(wx, surfY + 1, wz) && region.getType(wx, surfY + 1, wz).isAir()) {
                        region.setType(wx, surfY + 1, wz, random.nextBoolean() ? Material.FLOWERING_AZALEA : Material.AZALEA);
                    }
                }
                case WHISPERING_MIRE -> {
                    if (i == 0 && random.nextInt(2) == 0) {
                        FractalTreeBuilder.buildSwampWillow(region, wx, surfY + 1, wz, random);
                    }
                }
                default -> {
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
        for (int y = Math.min(maxH - 14, 225); y > seaLevel; y--) {
            if (!region.isInRegion(x, y, z) || !region.isInRegion(x, y + 1, z)) continue;
            Material m = region.getType(x, y, z);
            Material above = region.getType(x, y + 1, z);
            if ((m == Material.GRASS_BLOCK || m == Material.PODZOL || m == Material.MUD || m == Material.SNOW_BLOCK || m == Material.SAND || m == Material.MOSS_BLOCK || m == Material.CALCITE || m == Material.BASALT || m == Material.DEEPSLATE)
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
