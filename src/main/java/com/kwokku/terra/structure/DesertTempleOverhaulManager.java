package com.kwokku.terra.structure;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.EntityType;

import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Grand Egyptian Temple & Pyramid Complex (41x41 footprint, 27 blocks tall + 14-block deep secret tomb):
 * - Automatically detects & replaces small vanilla Desert Pyramids AND supports standalone rare Desert spawning.
 * - Rule 1: 41x41 scale, 27 blocks tall, deep sandstone foundation (14-20 blocks) preventing dune floating.
 * - Rule 2: Twin 19-block trapezoidal battered Pylon gate towers with recessed CHISELED_SANDSTONE / terracotta
 *           hieroglyph reliefs & GOLD_BLOCK crown + 2 soaring 18-block Obelisks flanking the entrance avenue.
 * - Rule 3: Hypostyle pillared hall (CUT_SANDSTONE + SANDSTONE_WALL + inverted stairs capitals) leading into
 *           a smooth central pyramid (SANDSTONE_STAIRS & SMOOTH_SANDSTONE_STAIRS) capped in GOLD_BLOCK & GILDED_BLACKSTONE.
 * - Rule 4: Weathered ancient texturing (SANDSTONE, SMOOTH_SANDSTONE, CUT_SANDSTONE, END_STONE_BRICKS, STRIPPED_BIRCH_LOG)
 *           with recessed relief niches and inverted SANDSTONE_STAIRS[half=top] cornices.
 * - Rule 5: Flaming braziers (CAMPFIRE / SOUL_CAMPFIRE on NETHERRACK rimmed with stairs) + expanded underground
 *           burial chamber with buried TNT trap, Pharaoh sarcophagus & 6 LootHelper (v5.7.1 100-item) treasure chests.
 */
public class DesertTempleOverhaulManager {

    private static final int REGION_CELL_BLOCKS = 256;

    private final KwokkuTerraPlugin plugin;
    private final LootHelper lootHelper;
    private final MobAndBossManager bossManager;
    private final Set<Long> builtRegions = ConcurrentHashMap.newKeySet();

    public DesertTempleOverhaulManager(KwokkuTerraPlugin plugin, LootHelper lootHelper, MobAndBossManager bossManager) {
        this.plugin = plugin;
        this.lootHelper = lootHelper;
        this.bossManager = bossManager;
    }

    /**
     * Scans newly populated Desert chunks for vanilla Desert Pyramid signatures and upgrades them
     * into the Grand Egyptian Temple complex.
     */
    public boolean tryOverhaulVanillaPyramidInChunk(Chunk chunk, Random random) {
        if (!plugin.getPluginConfig().isOverhaulDesertTemplesEnabled()) return false;
        World world = chunk.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return false;

        int baseX = chunk.getX() << 4;
        int baseZ = chunk.getZ() << 4;
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        int minY = Math.max(world.getMinHeight() + 18, seaLevel - 4);
        int maxY = Math.min(world.getMaxHeight() - 32, 130);

        int orangeCount = 0;
        int blueCount = 0;
        int chiseledCount = 0;
        int sumX = 0, sumZ = 0, minFoundY = maxY;
        int markers = 0;

        for (int lx = 0; lx < 16; lx += 2) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz += 2) {
                int wz = baseZ + lz;
                for (int y = minY; y <= maxY; y++) {
                    Material m = world.getBlockAt(wx, y, wz).getType();
                    if (m == Material.ORANGE_TERRACOTTA) {
                        orangeCount++;
                        sumX += wx;
                        sumZ += wz;
                        if (y < minFoundY) minFoundY = y;
                        markers++;
                    } else if (m == Material.BLUE_TERRACOTTA) {
                        blueCount++;
                        sumX += wx;
                        sumZ += wz;
                        if (y < minFoundY) minFoundY = y;
                        markers++;
                    } else if (m == Material.CHISELED_SANDSTONE) {
                        chiseledCount++;
                    }
                }
            }
        }

        // Authentic vanilla Desert Pyramid signature: orange terracotta + chiseled sandstone + blue terracotta / terracotta pattern
        if (orangeCount < 4 || (chiseledCount < 2 && blueCount < 1)) {
            return false;
        }

        int cx = sumX / Math.max(1, markers);
        int cz = sumZ / Math.max(1, markers);

        if (!claimRegion(world.getSeed(), cx, cz)) {
            return false;
        }

        int groundY = findDesertGroundY(world, cx, minFoundY, cz);
        if (groundY < seaLevel + 1 || groundY > world.getMaxHeight() - 34) {
            return false;
        }

        buildGrandEgyptianTemple(world, cx, groundY, cz, random);
        return true;
    }

    /**
     * Spawns a standalone Grand Egyptian Temple in wide desert expanses with strict spacing.
     */
    public boolean trySpawnStandaloneInDesert(World world, int cx, int groundY, int cz, Random random) {
        if (!plugin.getPluginConfig().isOverhaulDesertTemplesEnabled()) return false;
        if (groundY < plugin.getPluginConfig().getSeaLevel() + 2 || groundY > world.getMaxHeight() - 34) return false;
        if (!claimRegion(world.getSeed(), cx, cz)) return false;

        buildGrandEgyptianTemple(world, cx, groundY, cz, random);
        return true;
    }

    /**
     * Direct build entry point (also used by /kt spawntemple admin test command).
     */
    public void buildGrandEgyptianTemple(World world, int cx, int baseY, int cz, Random random) {
        int rot = random.nextInt(4);
        int minY = world.getMinHeight() + 6;
        int maxY = world.getMaxHeight() - 2;

        // 1. CLEAR PREVIOUS VANILLA PYRAMID & AIR ENVELOPE ABOVE TERRACE
        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                if (!isInsideComplexEnvelope(dx, dz)) continue;
                for (int dy = 1; dy <= 28; dy++) {
                    if (baseY + dy >= maxY) break;
                    setRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.AIR);
                }
            }
        }

        // 2. DEEP AUTOMATIC SANDSTONE FOUNDATION (14-20 blocks deep into dunes - zero floating!)
        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                if (!isFoundationFootprint(dx, dz)) continue;

                // Floor surface at dy = 0
                setRel(world, cx, baseY, cz, dx, 0, dz, rot, pickFloorBlock(dx, dz, random));

                int[] off = rotOff(dx, dz, rot);
                int wx = cx + off[0];
                int wz = cz + off[1];
                int solidStreak = 0;
                for (int depth = 1; depth <= 20; depth++) {
                    int fy = baseY - depth;
                    if (fy <= minY) break;
                    Block b = world.getBlockAt(wx, fy, wz);
                    Material cur = b.getType();
                    // Always plug at least 14 blocks under air/sand slopes or until deep bedrock/stone
                    if (depth >= 14 && (cur == Material.STONE || cur == Material.SANDSTONE || cur == Material.DEEPSLATE)) {
                        solidStreak++;
                        if (solidStreak >= 2) break;
                        continue;
                    }
                    if (!cur.isSolid() || cur == Material.SAND || cur == Material.WATER || cur == Material.CACTUS || cur == Material.DEAD_BUSH) {
                        solidStreak = 0;
                        Material fMat = (depth <= 3)
                                ? (random.nextInt(3) == 0 ? Material.CUT_SANDSTONE : Material.SANDSTONE)
                                : (random.nextInt(5) == 0 ? Material.SMOOTH_SANDSTONE : Material.SANDSTONE);
                        b.setType(fMat, false);
                    } else if (depth < 14 && cur == Material.AIR) {
                        b.setType(Material.SANDSTONE, false);
                    }
                }
            }
        }

        // 3. GRAND ENTRANCE AVENUE, CEREMONIAL STAIRS & TWIN OBELISKS (dz = +15 .. +20)
        buildEntranceAvenueAndObelisks(world, cx, baseY, cz, rot, random);

        // 4. MONUMENTAL TWIN TRAPEZOIDAL PYLONS & GATEWAY (dz = +9 .. +14, height 19)
        buildPylonGatehouse(world, cx, baseY, cz, rot, random);

        // 5. HYPOSTYLE PILLARED COURTYARD HALL (dz = +3 .. +8, dx = -15 .. +15)
        buildHypostyleHall(world, cx, baseY, cz, rot, random);

        // 6. CENTRAL GRAND SANCTUARY & SMOOTH/STEPPED PYRAMID (dx = -15..+15, dz = -19..+3, height 27)
        buildCentralPyramidAndSanctum(world, cx, baseY, cz, rot, random);

        // 7. EXPANDED SECRET UNDERGROUND BURIAL CHAMBER, TNT TRAP, SARCOPHAGUS & 6 LOOTHELPER CHESTS
        buildSecretUndergroundTomb(world, cx, baseY, cz, rot, random);

        // 8. TEMPLE GUARDIANS
        for (int i = 0; i < 2; i++) {
            int[] gOff = rotOff(i == 0 ? -4 : 4, -8, rot);
            world.spawnEntity(new Location(world, cx + gOff[0] + 0.5, baseY + 1.2, cz + gOff[1] + 0.5), EntityType.HUSK);
        }
        if (plugin.getPluginConfig().isBossesEnabled() && plugin.getPluginConfig().isBossNaturalSpawn() && random.nextInt(3) == 0) {
            int[] bOff = rotOff(0, -8, rot);
            bossManager.spawnBoss(new Location(world, cx + bOff[0] + 0.5, baseY + 1.2, cz + bOff[1] + 0.5), MobAndBossManager.BossType.WEAK_OVERWORLD);
        }
    }

    private void buildEntranceAvenueAndObelisks(World world, int cx, int baseY, int cz, int rot, Random random) {
        // Ceremonial approach steps at dz = +20
        for (int dx = -4; dx <= 4; dx++) {
            setStairsRel(world, cx, baseY, cz, dx, 0, 20, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.BOTTOM);
        }

        // Approach colonnade pillars + flaming braziers flanking the road
        int[] zPillars = {16, 19};
        for (int pz : zPillars) {
            for (int side : new int[]{-5, 5}) {
                buildFlutedColumn(world, cx, baseY, cz, side, 1, pz, 6, rot, random);
                // Brazier beside inner avenue
                int bx = side == -5 ? -3 : 3;
                if (pz == 16) {
                    buildBrazier(world, cx, baseY, cz, bx, 1, 17, rot, false);
                }
            }
        }

        // Low carved sandstone balustrade linking avenue columns
        for (int dz = 15; dz <= 19; dz++) {
            for (int side : new int[]{-5, 5}) {
                if (dz == 16 || dz == 19) continue;
                setRel(world, cx, baseY, cz, side, 1, dz, rot, Material.CUT_SANDSTONE);
                setRel(world, cx, baseY, cz, side, 2, dz, rot, Material.SANDSTONE_WALL);
            }
        }

        // TWIN SOARING OBELISKS (centered at dx = -11 and +11, dz = +18, height 18 blocks!)
        for (int ox : new int[]{-11, 11}) {
            int oz = 18;
            // 3x3 Pedestal (dy = 0..2)
            for (int px = -1; px <= 1; px++) {
                for (int pz = -1; pz <= 1; pz++) {
                    setRel(world, cx, baseY, cz, ox + px, 0, oz + pz, rot, Material.CUT_SANDSTONE);
                    setRel(world, cx, baseY, cz, ox + px, 1, oz + pz, rot, (Math.abs(px) == 1 && Math.abs(pz) == 1) ? Material.CHISELED_SANDSTONE : Material.SMOOTH_SANDSTONE);
                }
            }
            // Sloped pedestal trim at dy = 2
            setStairsRel(world, cx, baseY, cz, ox, 2, oz + 1, rot, Material.SMOOTH_SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.BOTTOM);
            setStairsRel(world, cx, baseY, cz, ox, 2, oz - 1, rot, Material.SMOOTH_SANDSTONE_STAIRS, BlockFace.SOUTH, Stairs.Half.BOTTOM);
            setStairsRel(world, cx, baseY, cz, ox + 1, 2, oz, rot, Material.SMOOTH_SANDSTONE_STAIRS, BlockFace.WEST, Stairs.Half.BOTTOM);
            setStairsRel(world, cx, baseY, cz, ox - 1, 2, oz, rot, Material.SMOOTH_SANDSTONE_STAIRS, BlockFace.EAST, Stairs.Half.BOTTOM);
            setRel(world, cx, baseY, cz, ox, 2, oz, rot, Material.GOLD_BLOCK);

            // Lower fluted obelisk shaft (dy = 3..9: core + 4 wall/chiseled sides)
            for (int dy = 3; dy <= 9; dy++) {
                setRel(world, cx, baseY, cz, ox, dy, oz, rot, pickWeatheredSandstone(random));
                Material sideMat = (dy == 5 || dy == 8) ? Material.CHISELED_SANDSTONE
                        : (dy == 6 ? Material.ORANGE_TERRACOTTA : Material.SMOOTH_SANDSTONE);
                setRel(world, cx, baseY, cz, ox + 1, dy, oz, rot, sideMat);
                setRel(world, cx, baseY, cz, ox - 1, dy, oz, rot, sideMat);
                setRel(world, cx, baseY, cz, ox, dy, oz + 1, rot, sideMat);
                setRel(world, cx, baseY, cz, ox, dy, oz - 1, rot, sideMat);
            }
            // Taper step at dy = 10
            setStairsRel(world, cx, baseY, cz, ox, 10, oz + 1, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.BOTTOM);
            setStairsRel(world, cx, baseY, cz, ox, 10, oz - 1, rot, Material.SANDSTONE_STAIRS, BlockFace.SOUTH, Stairs.Half.BOTTOM);
            setStairsRel(world, cx, baseY, cz, ox + 1, 10, oz, rot, Material.SANDSTONE_STAIRS, BlockFace.WEST, Stairs.Half.BOTTOM);
            setStairsRel(world, cx, baseY, cz, ox - 1, 10, oz, rot, Material.SANDSTONE_STAIRS, BlockFace.EAST, Stairs.Half.BOTTOM);
            setRel(world, cx, baseY, cz, ox, 10, oz, rot, Material.CUT_SANDSTONE);

            // Upper slender spire (dy = 11..18)
            for (int dy = 11; dy <= 15; dy++) {
                setRel(world, cx, baseY, cz, ox, dy, oz, rot, (dy % 2 == 0) ? Material.CHISELED_SANDSTONE : Material.SMOOTH_SANDSTONE);
            }
            setRel(world, cx, baseY, cz, ox, 16, oz, rot, Material.GOLD_BLOCK);
            setRel(world, cx, baseY, cz, ox, 17, oz, rot, Material.SANDSTONE_WALL);
            setRel(world, cx, baseY, cz, ox, 18, oz, rot, Material.GOLD_BLOCK);
        }
    }

    private void buildPylonGatehouse(World world, int cx, int baseY, int cz, int rot, Random random) {
        // TWO MASSIVE TRAPEZOIDAL PYLON TOWERS (Left: dx=-17..-4, Right: dx=+4..+17; dz=+9..+14; height dy=1..19)
        for (int sign : new int[]{-1, 1}) {
            int innerX = sign * 4;
            int outerBaseX = sign * 17;

            for (int dy = 1; dy <= 18; dy++) {
                // Trapezoidal batter: tapers smoothly inward every 4 vertical blocks
                int inset = dy / 5; // 0 (1..4), 1 (5..9), 2 (10..14), 3 (15..18)
                int xMin = (sign < 0) ? (outerBaseX + inset) : (innerX + (inset > 2 ? 1 : 0));
                int xMax = (sign < 0) ? (innerX - (inset > 2 ? 1 : 0)) : (outerBaseX - inset);
                int zMin = 9 + (inset >= 2 ? 1 : 0);
                int zMax = 14 - (inset >= 1 ? 1 : 0);

                for (int dx = xMin; dx <= xMax; dx++) {
                    for (int dz = zMin; dz <= zMax; dz++) {
                        boolean onFront = (dz == zMax);
                        boolean onBack = (dz == zMin);
                        boolean onOuterSide = (sign < 0) ? (dx == xMin) : (dx == xMax);
                        boolean onInnerSide = (sign < 0) ? (dx == xMax) : (dx == xMin);
                        boolean onShell = onFront || onBack || onOuterSide || onInnerSide;

                        if (!onShell) {
                            // Hollow interior staircase/chamber saves block ops & keeps FPS fast
                            if (dy == 1 || dy == 18) {
                                setRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.SANDSTONE);
                            }
                            continue;
                        }

                        // Front facade recessed hieroglyph relief panel (1-block inset niche with Ankh/Terracotta mosaic!)
                        int midX = (xMin + xMax) / 2;
                        int relX = dx - midX;
                        if (onFront && dy >= 3 && dy <= 14 && Math.abs(relX) <= 3 && !onOuterSide && !onInnerSide) {
                            // Carve 1-block recessed niche in front face & place ornate relief behind it!
                            if (dy == 14) {
                                // Inverted stair cornice at top of relief niche
                                setStairsRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.TOP);
                            } else if (dy == 3) {
                                setStairsRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.BOTTOM);
                            } else {
                                setRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.AIR);
                            }
                            // Recessed decorative backing wall at dz - 1
                            Material relief = pickPylonReliefBlock(relX, dy, random);
                            setRel(world, cx, baseY, cz, dx, dy, dz - 1, rot, relief);
                            continue;
                        }

                        // Decorative horizontal gilded & terracotta cornice bands
                        Material mat;
                        if (dy == 17) {
                            mat = ((dx + dz) % 2 == 0) ? Material.GOLD_BLOCK : Material.BLUE_TERRACOTTA;
                        } else if (dy == 16 || dy == 10 || dy == 5) {
                            mat = Material.CHISELED_SANDSTONE;
                        } else if ((onOuterSide || onInnerSide) && (onFront || onBack)) {
                            mat = Material.CUT_SANDSTONE;
                        } else {
                            mat = pickWeatheredSandstone(random);
                        }
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, mat);
                    }
                }
            }

            // Overhanging Egyptian Cavetto Cornice (inverted stairs at dy = 18/19) + Gold Trim + Rooftop Braziers!
            int topXMin = (sign < 0) ? -14 : 5;
            int topXMax = (sign < 0) ? -5 : 14;
            for (int dx = topXMin - 1; dx <= topXMax + 1; dx++) {
                setStairsRel(world, cx, baseY, cz, dx, 18, 14, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.TOP);
                setStairsRel(world, cx, baseY, cz, dx, 18, 9, rot, Material.SANDSTONE_STAIRS, BlockFace.SOUTH, Stairs.Half.TOP);
                // Gold-trimmed parapet at dy = 19
                if (dx >= topXMin && dx <= topXMax) {
                    setRel(world, cx, baseY, cz, dx, 19, 13, rot, (dx % 2 == 0) ? Material.GOLD_BLOCK : Material.CUT_SANDSTONE_SLAB);
                    setRel(world, cx, baseY, cz, dx, 19, 10, rot, (dx % 2 == 0) ? Material.GOLD_BLOCK : Material.CUT_SANDSTONE_SLAB);
                }
            }
            // Twin Rooftop Signal Braziers on each Pylon!
            int bX1 = (sign < 0) ? -12 : 7;
            int bX2 = (sign < 0) ? -7 : 12;
            buildBrazier(world, cx, baseY, cz, bX1, 19, 12, rot, false);
            buildBrazier(world, cx, baseY, cz, bX2, 19, 12, rot, true);
        }

        // CENTRAL MONUMENTAL GATEWAY BRIDGE (dx = -3..+3, dz = +9..+14, archway dy = 1..9, lintel dy = 10..13)
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = 9; dz <= 14; dz++) {
                // Archway jambs at dx = ±3
                if (Math.abs(dx) == 3) {
                    for (int dy = 1; dy <= 10; dy++) {
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, (dy % 3 == 0) ? Material.CHISELED_SANDSTONE : Material.CUT_SANDSTONE);
                    }
                }
                // Carve open portal interior
                if (Math.abs(dx) <= 2) {
                    for (int dy = 1; dy <= 9; dy++) {
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.AIR);
                    }
                }
                // Sculpted arch shoulders at dy = 9
                if (Math.abs(dx) == 2 && (dz == 14 || dz == 9)) {
                    setStairsRel(world, cx, baseY, cz, dx, 9, dz, rot, Material.SANDSTONE_STAIRS,
                            dx < 0 ? BlockFace.WEST : BlockFace.EAST, Stairs.Half.TOP);
                }
                // Grand Winged-Sun Lintel (dy = 10..12)
                setRel(world, cx, baseY, cz, dx, 10, dz, rot, Material.CUT_SANDSTONE);
                Material frieze = (dx == 0 && dz == 14) ? Material.GOLD_BLOCK
                        : ((Math.abs(dx) == 1 && dz == 14) ? Material.ORANGE_TERRACOTTA
                        : ((Math.abs(dx) == 2 && dz == 14) ? Material.BLUE_TERRACOTTA : Material.CHISELED_SANDSTONE));
                setRel(world, cx, baseY, cz, dx, 11, dz, rot, frieze);
                setRel(world, cx, baseY, cz, dx, 12, dz, rot, (dz == 14 || dz == 9) ? Material.SMOOTH_SANDSTONE : Material.SANDSTONE);
            }
            // Overhanging gateway cornice & crest
            setStairsRel(world, cx, baseY, cz, dx, 12, 15, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.TOP);
            setRel(world, cx, baseY, cz, dx, 13, 14, rot, (dx == 0) ? Material.GOLD_BLOCK : Material.CUT_SANDSTONE_SLAB);
        }
    }

    private void buildHypostyleHall(World world, int cx, int baseY, int cz, int rot, Random random) {
        // Side perimeter walls (dx = ±15, dz = +3..+9, height dy = 1..9) with recessed carved niches
        for (int side : new int[]{-15, 15}) {
            for (int dz = 3; dz <= 9; dz++) {
                for (int dy = 1; dy <= 8; dy++) {
                    boolean isPillar = (dz == 3 || dz == 6 || dz == 9);
                    if (isPillar) {
                        setRel(world, cx, baseY, cz, side, dy, dz, rot, (dy % 3 == 0) ? Material.CHISELED_SANDSTONE : Material.CUT_SANDSTONE);
                    } else if (dy >= 3 && dy <= 6) {
                        // Recessed relief window/niche
                        setRel(world, cx, baseY, cz, side, dy, dz, rot, (dy == 4 || dy == 5) ? Material.SANDSTONE_WALL : Material.CHISELED_SANDSTONE);
                    } else {
                        setRel(world, cx, baseY, cz, side, dy, dz, rot, pickWeatheredSandstone(random));
                    }
                }
                setStairsRel(world, cx, baseY, cz, side + (side < 0 ? -1 : 1), 8, dz, rot, Material.SANDSTONE_STAIRS,
                        side < 0 ? BlockFace.EAST : BlockFace.WEST, Stairs.Half.TOP);
                setRel(world, cx, baseY, cz, side, 9, dz, rot, (dz % 2 == 0) ? Material.CUT_SANDSTONE_SLAB : Material.CHISELED_SANDSTONE);
            }
        }

        // 8 Towering Hypostyle Columns (2 majestic rows at dz = +5 and dz = +7; dx = ±4, ±10)
        int[] colX = {-10, -4, 4, 10};
        int[] colZ = {5, 7};
        for (int x : colX) {
            for (int z : colZ) {
                buildFlutedColumn(world, cx, baseY, cz, x, 1, z, 7, rot, random);
            }
            // Longitudinal stone architrave beam connecting front & back columns
            for (int dz = 4; dz <= 8; dz++) {
                setRel(world, cx, baseY, cz, x, 8, dz, rot, Material.CUT_SANDSTONE);
            }
        }

        // Flaming soul & normal braziers illuminating the Hypostyle Courtyard
        buildBrazier(world, cx, baseY, cz, -7, 1, 6, rot, false);
        buildBrazier(world, cx, baseY, cz, 7, 1, 6, rot, false);
    }

    private void buildCentralPyramidAndSanctum(World world, int cx, int baseY, int cz, int rot, Random random) {
        // Sanctuary center at (0, -8); outer sanctuary walls dx = -15..+15, dz = -19..+3 (31 x 23 monumental base)
        int pyCx = 0;
        int pyCz = -8;

        // 1. Monumental Sanctuary Base Walls (dy = 1..8) with recessed relief niches & inverted stair cornices
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -19; dz <= 3; dz++) {
                boolean onEdgeX = (Math.abs(dx) == 15);
                boolean onEdgeZ = (dz == -19 || dz == 3);
                if (!onEdgeX && !onEdgeZ) continue;

                // Wide portal opening on the south face (dz == 3) leading from Hypostyle Hall into the Sanctum
                if (dz == 3 && Math.abs(dx) <= 2) {
                    for (int dy = 1; dy <= 6; dy++) {
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.AIR);
                    }
                    setRel(world, cx, baseY, cz, dx, 7, dz, rot, (dx == 0) ? Material.GOLD_BLOCK : Material.CHISELED_SANDSTONE);
                    setRel(world, cx, baseY, cz, dx, 8, dz, rot, Material.CUT_SANDSTONE);
                    continue;
                }

                for (int dy = 1; dy <= 8; dy++) {
                    boolean corner = onEdgeX && onEdgeZ;
                    boolean buttress = (onEdgeX && ((dz + 19) % 4 == 0)) || (onEdgeZ && ((dx + 15) % 4 == 0));
                    if (corner) {
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, (dy == 7) ? Material.GOLD_BLOCK : Material.CUT_SANDSTONE);
                    } else if (buttress) {
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, (dy % 3 == 0) ? Material.CHISELED_SANDSTONE : Material.SMOOTH_SANDSTONE);
                    } else if (dy == 7) {
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, ((dx + dz) % 2 == 0) ? Material.ORANGE_TERRACOTTA : Material.BLUE_TERRACOTTA);
                    } else if (dy == 4 || dy == 5) {
                        // Recessed relief indentation (1 block inward)
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.AIR);
                        int ix = dx + (dx == -15 ? 1 : (dx == 15 ? -1 : 0));
                        int iz = dz + (dz == -19 ? 1 : (dz == 3 ? -1 : 0));
                        setRel(world, cx, baseY, cz, ix, dy, iz, rot, (dy == 5) ? Material.CHISELED_SANDSTONE : Material.ORANGE_TERRACOTTA);
                    } else if (dy == 6) {
                        // Inverted stair ledge overhanging each recessed relief!
                        BlockFace inward = onEdgeX ? (dx < 0 ? BlockFace.EAST : BlockFace.WEST) : (dz == -19 ? BlockFace.SOUTH : BlockFace.NORTH);
                        setStairsRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.SANDSTONE_STAIRS, inward, Stairs.Half.TOP);
                    } else {
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, pickWeatheredSandstone(random));
                    }
                }
            }
        }

        // Sanctuary outer roof terrace (dy = 8) & 4 Corner Flame Braziers at dy = 9
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -18; dz <= 2; dz++) {
                setRel(world, cx, baseY, cz, dx, 8, dz, rot, Material.SANDSTONE);
            }
        }
        buildBrazier(world, cx, baseY, cz, -14, 9, 2, rot, false);
        buildBrazier(world, cx, baseY, cz, 14, 9, 2, rot, false);
        buildBrazier(world, cx, baseY, cz, -14, 9, -18, rot, false);
        buildBrazier(world, cx, baseY, cz, 14, 9, -18, rot, false);

        // 2. INNER SANCTUM COLUMNS, ALTAR BRAZIERS & SEALED TOMB MOSAIC
        int[][] innerCols = {{-6, -13}, {6, -13}, {-6, -3}, {6, -3}};
        for (int[] c : innerCols) {
            buildFlutedColumn(world, cx, baseY, cz, c[0], 1, c[1], 7, rot, random);
        }
        buildBrazier(world, cx, baseY, cz, -4, 1, -8, rot, true);
        buildBrazier(world, cx, baseY, cz, 4, 1, -8, rot, true);

        // Ornate Sealed Mosaic directly over the Secret Underground Tomb Shaft at (0, 0, -8)
        for (int mx = -2; mx <= 2; mx++) {
            for (int mz = -2; mz <= 2; mz++) {
                Material tile;
                if (mx == 0 && mz == 0) {
                    tile = Material.BLUE_TERRACOTTA;
                } else if (Math.abs(mx) == Math.abs(mz)) {
                    tile = Material.ORANGE_TERRACOTTA;
                } else if (Math.abs(mx) <= 1 && Math.abs(mz) <= 1) {
                    tile = Material.CHISELED_SANDSTONE;
                } else {
                    tile = Material.CUT_SANDSTONE;
                }
                setRel(world, cx, baseY, cz, pyCx + mx, 0, pyCz + mz, rot, tile);
            }
        }

        // 3. CENTRAL SMOOTH GRAND PYRAMID (rises from dy = 9 to dy = 26 -> 27 blocks total!)
        // Base half-size = 11 (23x23), smoothly sloped with SANDSTONE_STAIRS & SMOOTH_SANDSTONE_STAIRS on all 4 sides!
        int startY = 9;
        int maxRadius = 11;
        for (int step = 0; step <= maxRadius - 2; step++) {
            int dy = startY + step;
            int r = maxRadius - step;

            for (int ox = -r; ox <= r; ox++) {
                for (int oz = -r; oz <= r; oz++) {
                    boolean onBorder = (Math.abs(ox) == r || Math.abs(oz) == r);
                    boolean onBacking = (Math.abs(ox) == r - 1 || Math.abs(oz) == r - 1);
                    if (!onBorder && !onBacking) continue;

                    int dx = pyCx + ox;
                    int dz = pyCz + oz;

                    if (onBacking && !onBorder) {
                        // Solid backing shell so pyramid has zero light leaks
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, pickWeatheredSandstone(random));
                        continue;
                    }

                    // Smooth stairs slope on all 4 faces; corners get smooth solid sandstone/gold ribs
                    if (Math.abs(ox) == r && Math.abs(oz) == r) {
                        Material cornerMat = (step % 3 == 0) ? Material.CUT_SANDSTONE : Material.SMOOTH_SANDSTONE;
                        setRel(world, cx, baseY, cz, dx, dy, dz, rot, cornerMat);
                    } else {
                        BlockFace facing;
                        if (oz == r) facing = BlockFace.NORTH;
                        else if (oz == -r) facing = BlockFace.SOUTH;
                        else if (ox == r) facing = BlockFace.WEST;
                        else facing = BlockFace.EAST;

                        Material stairMat = (step % 2 == 0 || random.nextInt(3) == 0)
                                ? Material.SMOOTH_SANDSTONE_STAIRS
                                : Material.SANDSTONE_STAIRS;
                        setStairsRel(world, cx, baseY, cz, dx, dy, dz, rot, stairMat, facing, Stairs.Half.BOTTOM);
                    }
                }
            }
        }

        // 4. GLEAMING GOLDEN PYRAMIDION CAPSTONE (dy = 19..26)
        int capBaseY = startY + (maxRadius - 1); // dy = 19
        // Layer dy = 19 (5x5 gilded collar)
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -2; oz <= 2; oz++) {
                if (Math.abs(ox) == 2 && Math.abs(oz) == 2) {
                    setRel(world, cx, baseY, cz, pyCx + ox, capBaseY, pyCz + oz, rot, Material.GILDED_BLACKSTONE);
                } else if (Math.abs(ox) == 2 || Math.abs(oz) == 2) {
                    setRel(world, cx, baseY, cz, pyCx + ox, capBaseY, pyCz + oz, rot, Material.GOLD_BLOCK);
                } else {
                    setRel(world, cx, baseY, cz, pyCx + ox, capBaseY, pyCz + oz, rot, Material.SANDSTONE);
                }
            }
        }
        // Layer dy = 20..21 (3x3 gilded pyramidion)
        for (int dy = capBaseY + 1; dy <= capBaseY + 2; dy++) {
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    Material m = (Math.abs(ox) == 1 && Math.abs(oz) == 1)
                            ? Material.GILDED_BLACKSTONE
                            : Material.GOLD_BLOCK;
                    setRel(world, cx, baseY, cz, pyCx + ox, dy, pyCz + oz, rot, m);
                }
            }
        }
        // Layer dy = 22..26 (Soaring golden finial peak at dy = 26 -> 27 blocks high!)
        setRel(world, cx, baseY, cz, pyCx, capBaseY + 3, pyCz, rot, Material.GOLD_BLOCK);
        setRel(world, cx, baseY, cz, pyCx, capBaseY + 4, pyCz, rot, Material.GILDED_BLACKSTONE);
        setRel(world, cx, baseY, cz, pyCx, capBaseY + 5, pyCz, rot, Material.GOLD_BLOCK);
        setRel(world, cx, baseY, cz, pyCx, capBaseY + 6, pyCz, rot, Material.GOLD_BLOCK);
        setRel(world, cx, baseY, cz, pyCx, capBaseY + 7, pyCz, rot, Material.SANDSTONE_WALL);
    }

    /**
     * Rule 5: Expanded Underground Secret Burial Tomb beneath the Pyramid Sanctum:
     * - Deep stone-lined descent shaft with stepped ledges under the mosaic seal
     * - 13x13 vaulted burial hall with carved Pharaoh Sarcophagus (CHISELED_SANDSTONE + GOLD_BLOCK)
     * - Classic buried 3x3 TNT trap beneath central pressure plate
     * - 6 Treasure Chests populated directly via LootHelper (v5.7.1 100-item 5-tier weighted engine)
     */
    private void buildSecretUndergroundTomb(World world, int cx, int baseY, int cz, int rot, Random random) {
        int tCx = 0;
        int tCz = -8;
        int floorY = baseY - 12;
        if (floorY <= world.getMinHeight() + 6) return;

        // 1. Vertical 3x3 descent shaft (dy = -1 .. -6) with stepped corner ledges
        for (int dy = -1; dy >= -6; dy--) {
            for (int ox = -2; ox <= 2; ox++) {
                for (int oz = -2; oz <= 2; oz++) {
                    boolean wall = (Math.abs(ox) == 2 || Math.abs(oz) == 2);
                    if (wall) {
                        Material m = (dy % 2 == 0) ? Material.CHISELED_SANDSTONE : Material.CUT_SANDSTONE;
                        setRel(world, cx, baseY, cz, tCx + ox, dy, tCz + oz, rot, m);
                    } else {
                        setRel(world, cx, baseY, cz, tCx + ox, dy, tCz + oz, rot, Material.AIR);
                    }
                }
            }
            // Spiraling sandstone stepping slabs so careful explorers can climb down safely
            int stepIdx = Math.floorMod(-dy, 4);
            int sx = (stepIdx == 0) ? -1 : (stepIdx == 1 ? 1 : (stepIdx == 2 ? 1 : -1));
            int sz = (stepIdx == 0) ? -1 : (stepIdx == 1 ? -1 : (stepIdx == 2 ? 1 : 1));
            setRel(world, cx, baseY, cz, tCx + sx, dy, tCz + sz, rot, Material.CUT_SANDSTONE_SLAB);
        }

        // 2. Spacious 13x13 Vaulted Burial Chamber (ox = -6..+6, oz = -6..+6, dy = -13 .. -6)
        for (int ox = -6; ox <= 6; ox++) {
            for (int oz = -6; oz <= 6; oz++) {
                boolean outerWall = (Math.abs(ox) == 6 || Math.abs(oz) == 6);
                for (int dy = -13; dy <= -6; dy++) {
                    // Keep center shaft opening at dy = -6
                    if (dy == -6 && Math.abs(ox) <= 1 && Math.abs(oz) <= 1) continue;

                    if (dy == -13) {
                        // Tomb floor
                        Material fMat = (Math.abs(ox) <= 1 && Math.abs(oz) <= 1)
                                ? Material.CUT_SANDSTONE
                                : (((ox + oz) & 1) == 0 ? Material.SMOOTH_SANDSTONE : Material.SANDSTONE);
                        setRel(world, cx, baseY, cz, tCx + ox, dy, tCz + oz, rot, fMat);
                    } else if (dy == -6 || outerWall) {
                        Material wMat = (dy == -9)
                                ? (((ox + oz) % 2 == 0) ? Material.ORANGE_TERRACOTTA : Material.BLUE_TERRACOTTA)
                                : (dy == -10 ? Material.CHISELED_SANDSTONE : pickWeatheredSandstone(random));
                        setRel(world, cx, baseY, cz, tCx + ox, dy, tCz + oz, rot, wMat);
                    } else {
                        setRel(world, cx, baseY, cz, tCx + ox, dy, tCz + oz, rot, Material.AIR);
                    }
                }
            }
        }

        // 3. Classic Hidden 3x3 TNT Trap buried directly under the tomb center (dy = -14)
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                setRel(world, cx, baseY, cz, tCx + ox, -14, tCz + oz, rot, Material.TNT);
            }
        }
        setRel(world, cx, baseY, cz, tCx, -12, tCz, rot, Material.STONE_PRESSURE_PLATE);

        // 4. Inner Tomb Pillars & Soul-Fire Braziers
        int[][] tombCols = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] c : tombCols) {
            for (int dy = -12; dy <= -7; dy++) {
                setRel(world, cx, baseY, cz, tCx + c[0], dy, tCz + c[1], rot, (dy == -9) ? Material.GOLD_BLOCK : Material.CUT_SANDSTONE);
            }
        }
        setRel(world, cx, baseY, cz, tCx - 4, -12, tCz - 4, rot, Material.SOUL_SOIL);
        setRel(world, cx, baseY, cz, tCx - 4, -11, tCz - 4, rot, Material.SOUL_CAMPFIRE);
        setRel(world, cx, baseY, cz, tCx + 4, -12, tCz - 4, rot, Material.SOUL_SOIL);
        setRel(world, cx, baseY, cz, tCx + 4, -11, tCz - 4, rot, Material.SOUL_CAMPFIRE);

        // 5. Royal Pharaoh Sarcophagus (North end of tomb: ox = -1..+1, oz = -5..-3)
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -5; oz <= -3; oz++) {
                setRel(world, cx, baseY, cz, tCx + ox, -12, tCz + oz, rot, (ox == 0) ? Material.GILDED_BLACKSTONE : Material.CHISELED_SANDSTONE);
            }
        }
        setRel(world, cx, baseY, cz, tCx, -11, tCz - 5, rot, Material.GOLD_BLOCK);
        setRel(world, cx, baseY, cz, tCx, -11, tCz - 4, rot, Material.CHISELED_SANDSTONE);
        setRel(world, cx, baseY, cz, tCx, -11, tCz - 3, rot, Material.GOLD_BLOCK);
        setRel(world, cx, baseY, cz, tCx, -10, tCz - 4, rot, Material.SMOOTH_SANDSTONE_SLAB);

        // 6. SIX TREASURE CHESTS powered directly by LootHelper (v5.7.1 100-item 5-tier weighted engine!)
        int[][] chestSpots = {
                {-5, -2}, {-5, 0}, {-5, 2},
                {5, -2}, {5, 0}, {5, 2}
        };
        for (int[] spot : chestSpots) {
            int[] off = rotOff(tCx + spot[0], tCz + spot[1], rot);
            Block chestBlock = world.getBlockAt(cx + off[0], baseY - 12, cz + off[1]);
            chestBlock.setType(Material.CHEST, false);
            lootHelper.populateContainerBlock(chestBlock, random, LootHelper.LootTier.OVERWORLD_RUIN, false);
        }
    }

    private void buildFlutedColumn(World world, int cx, int baseY, int cz,
                                   int dx, int startDy, int dz, int height, int rot, Random random) {
        // Pedestal base
        setRel(world, cx, baseY, cz, dx, startDy, dz, rot, Material.CUT_SANDSTONE);
        // Fluted middle shaft (alternating CUT_SANDSTONE / SANDSTONE_WALL / CHISELED_SANDSTONE)
        for (int i = 1; i < height - 1; i++) {
            Material m = (i == height / 2) ? Material.CHISELED_SANDSTONE
                    : (i % 2 == 1 ? Material.SANDSTONE_WALL : pickWeatheredSandstone(random));
            setRel(world, cx, baseY, cz, dx, startDy + i, dz, rot, m);
        }
        // Top capital block + 4 inverted stairs
        int topDy = startDy + height - 1;
        setRel(world, cx, baseY, cz, dx, topDy, dz, rot, Material.CHISELED_SANDSTONE);
        setStairsRel(world, cx, baseY, cz, dx + 1, topDy, dz, rot, Material.SANDSTONE_STAIRS, BlockFace.WEST, Stairs.Half.TOP);
        setStairsRel(world, cx, baseY, cz, dx - 1, topDy, dz, rot, Material.SANDSTONE_STAIRS, BlockFace.EAST, Stairs.Half.TOP);
        setStairsRel(world, cx, baseY, cz, dx, topDy, dz + 1, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.TOP);
        setStairsRel(world, cx, baseY, cz, dx, topDy, dz - 1, rot, Material.SANDSTONE_STAIRS, BlockFace.SOUTH, Stairs.Half.TOP);
    }

    private void buildBrazier(World world, int cx, int baseY, int cz, int dx, int dy, int dz, int rot, boolean soulFire) {
        setRel(world, cx, baseY, cz, dx, dy, dz, rot, Material.NETHERRACK);
        setRel(world, cx, baseY, cz, dx, dy + 1, dz, rot, soulFire ? Material.SOUL_CAMPFIRE : Material.CAMPFIRE);
        // Rimmed with sandstone stairs around the netherrack base
        setStairsRel(world, cx, baseY, cz, dx + 1, dy, dz, rot, Material.SANDSTONE_STAIRS, BlockFace.WEST, Stairs.Half.BOTTOM);
        setStairsRel(world, cx, baseY, cz, dx - 1, dy, dz, rot, Material.SANDSTONE_STAIRS, BlockFace.EAST, Stairs.Half.BOTTOM);
        setStairsRel(world, cx, baseY, cz, dx, dy, dz + 1, rot, Material.SANDSTONE_STAIRS, BlockFace.NORTH, Stairs.Half.BOTTOM);
        setStairsRel(world, cx, baseY, cz, dx, dy, dz - 1, rot, Material.SANDSTONE_STAIRS, BlockFace.SOUTH, Stairs.Half.BOTTOM);
    }

    private Material pickPylonReliefBlock(int relX, int dy, Random random) {
        // Classic Egyptian Ankh & Royal Stripe motif inside recessed Pylon facade
        if (dy == 12 && Math.abs(relX) <= 1) return Material.ORANGE_TERRACOTTA;
        if (dy == 11 && Math.abs(relX) == 1) return Material.ORANGE_TERRACOTTA;
        if (dy == 11 && relX == 0) return Material.BLUE_TERRACOTTA;
        if (dy == 10 && Math.abs(relX) <= 1) return Material.ORANGE_TERRACOTTA;
        if (dy == 9 && Math.abs(relX) <= 2) return Material.ORANGE_TERRACOTTA;
        if (dy >= 5 && dy <= 8 && relX == 0) return Material.ORANGE_TERRACOTTA;
        if (dy == 4 && Math.abs(relX) <= 2) return Material.BLUE_TERRACOTTA;
        if (Math.abs(relX) == 3) return Material.CHISELED_SANDSTONE;
        return pickWeatheredSandstone(random);
    }

    /**
     * Rule 4: Ancient weathered sandstone texturing mixing SANDSTONE, SMOOTH_SANDSTONE,
     * CUT_SANDSTONE, END_STONE_BRICKS & occasional STRIPPED_BIRCH_LOG.
     */
    private Material pickWeatheredSandstone(Random random) {
        int r = random.nextInt(100);
        if (r < 42) return Material.SANDSTONE;
        if (r < 68) return Material.SMOOTH_SANDSTONE;
        if (r < 86) return Material.CUT_SANDSTONE;
        if (r < 95) return Material.END_STONE_BRICKS;
        return Material.STRIPPED_BIRCH_LOG;
    }

    private Material pickFloorBlock(int dx, int dz, Random random) {
        if (Math.abs(dx) <= 2 && dz >= 3 && dz <= 19) {
            // Royal carpeted entrance path
            if (dx == 0) return (dz % 2 == 0) ? Material.ORANGE_TERRACOTTA : Material.BLUE_TERRACOTTA;
            return Material.SMOOTH_SANDSTONE;
        }
        if ((dx + dz) % 4 == 0) return Material.CUT_SANDSTONE;
        return random.nextInt(3) == 0 ? Material.SMOOTH_SANDSTONE : Material.SANDSTONE;
    }

    private boolean isInsideComplexEnvelope(int dx, int dz) {
        if (dz >= -19 && dz <= 3 && Math.abs(dx) <= 16) return true; // Sanctuary & Pyramid
        if (dz >= 4 && dz <= 14 && Math.abs(dx) <= 17) return true;  // Hypostyle + Pylons
        if (dz >= 15 && dz <= 20 && Math.abs(dx) <= 13) return true; // Avenue + Obelisks
        return false;
    }

    private boolean isFoundationFootprint(int dx, int dz) {
        if (dz >= -19 && dz <= 3 && Math.abs(dx) <= 15) return true;  // Sanctuary & Pyramid plinth
        if (dz >= 4 && dz <= 8 && Math.abs(dx) <= 15) return true;    // Hypostyle hall
        if (dz >= 9 && dz <= 14 && Math.abs(dx) <= 17) return true;   // Pylon gatehouse
        if (dz >= 15 && dz <= 19 && Math.abs(dx) <= 5) return true;   // Entrance avenue
        if (dz >= 17 && dz <= 19 && Math.abs(Math.abs(dx) - 11) <= 1) return true; // Obelisk bases
        return false;
    }

    private boolean claimRegion(long seed, int x, int z) {
        int rx = Math.floorDiv(x, REGION_CELL_BLOCKS);
        int rz = Math.floorDiv(z, REGION_CELL_BLOCKS);
        long key = (seed * 31L) ^ (((long) rx & 0xFFFFFFFFL) << 32) ^ ((long) rz & 0xFFFFFFFFL);
        if (builtRegions.contains(key)) return false;
        // Also avoid adjacent region overlap if near border
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long neighbor = (seed * 31L) ^ (((long) (rx + dx) & 0xFFFFFFFFL) << 32) ^ ((long) (rz + dz) & 0xFFFFFFFFL);
                if (dx == 0 && dz == 0) continue;
                // Only block immediate neighbor if very close to border
                int localX = Math.floorMod(x, REGION_CELL_BLOCKS);
                int localZ = Math.floorMod(z, REGION_CELL_BLOCKS);
                boolean nearX = (dx == -1 && localX < 48) || (dx == 1 && localX > REGION_CELL_BLOCKS - 48);
                boolean nearZ = (dz == -1 && localZ < 48) || (dz == 1 && localZ > REGION_CELL_BLOCKS - 48);
                if ((nearX || nearZ) && builtRegions.contains(neighbor)) return false;
            }
        }
        if (builtRegions.size() > 1500) builtRegions.clear();
        builtRegions.add(key);
        return true;
    }

    private int findDesertGroundY(World world, int x, int hintY, int z) {
        int best = -1;
        for (int y = Math.min(world.getMaxHeight() - 34, hintY + 14); y >= plugin.getPluginConfig().getSeaLevel() + 1; y--) {
            Material m = world.getBlockAt(x, y, z).getType();
            Material up = world.getBlockAt(x, y + 1, z).getType();
            if ((m == Material.SAND || m == Material.SANDSTONE || m == Material.CUT_SANDSTONE) && up.isAir()) {
                best = y;
                break;
            }
        }
        if (best < 0) {
            best = Math.max(plugin.getPluginConfig().getSeaLevel() + 2, hintY);
        }
        return best;
    }

    private void setRel(World world, int cx, int baseY, int cz, int dx, int dy, int dz, int rot, Material mat) {
        int y = baseY + dy;
        if (y <= world.getMinHeight() + 2 || y >= world.getMaxHeight() - 1) return;
        int[] off = rotOff(dx, dz, rot);
        world.getBlockAt(cx + off[0], y, cz + off[1]).setType(mat, false);
    }

    private void setStairsRel(World world, int cx, int baseY, int cz, int dx, int dy, int dz, int rot,
                              Material stairMat, BlockFace localFacing, Stairs.Half half) {
        int y = baseY + dy;
        if (y <= world.getMinHeight() + 2 || y >= world.getMaxHeight() - 1) return;
        int[] off = rotOff(dx, dz, rot);
        Block block = world.getBlockAt(cx + off[0], y, cz + off[1]);
        BlockData bd = Bukkit.createBlockData(stairMat);
        if (bd instanceof Stairs stairs) {
            stairs.setFacing(rotateFace(localFacing, rot));
            stairs.setHalf(half);
            block.setBlockData(stairs, false);
        } else {
            block.setType(stairMat, false);
        }
    }

    private static int[] rotOff(int dx, int dz, int rot) {
        return switch (rot & 3) {
            case 1 -> new int[]{-dz, dx};
            case 2 -> new int[]{-dx, -dz};
            case 3 -> new int[]{dz, -dx};
            default -> new int[]{dx, dz};
        };
    }

    private static BlockFace rotateFace(BlockFace face, int steps) {
        BlockFace cur = face;
        for (int i = 0; i < (steps & 3); i++) {
            cur = switch (cur) {
                case NORTH -> BlockFace.EAST;
                case EAST -> BlockFace.SOUTH;
                case SOUTH -> BlockFace.WEST;
                case WEST -> BlockFace.NORTH;
                default -> cur;
            };
        }
        return cur;
    }
}
