package com.kwokku.terra.structure;

import com.kwokku.terra.KwokkuTerraPlugin;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/**
 * kwokkuTerra v5.7.1 Balanced Loot Table Engine:
 * 1. Independent Rolls (4-9 rolls per container) scattered across random inventory slots.
 * 2. Complete 100-Item Weighted Pool strictly organized into 5 Rarity Tiers:
 *    - Tier 1 (35 items, Weight 50-100): Basic supplies & useful junk (qty 2-8)
 *    - Tier 2 (30 items, Weight 20-40): Resources & raw materials (qty 1-5)
 *    - Tier 3 (20 items, Weight 8-15): Mid-tier gear, tools & utility (qty 1)
 *    - Tier 4 (10 items, Weight 2-5): Rare finds & mid-tier enchanted books
 *    - Tier 5 (5 items,  Weight 0.2-1.0): Ultra-rare Jackpot treasures
 * 3. Anti-Overpowered Guardrail: Max 1 item from Tier 4 or Tier 5 per container.
 * 4. Context-aware weight tuning per LootTier while preserving all vanilla LootTables.
 */
public final class LootHelper {

    public enum LootTier {
        OVERWORLD_RUIN,
        VILLAGE_HOUSE,
        OUTPOST_LOOT,
        FESTIVE_CABIN,
        MINESHAFT_STEALTH,
        VANILLA_CHEST,
        NETHER_RUIN,
        DRAGON_SUPPLY,
        END_RUIN
    }

    private enum RarityTier {
        TIER_1_BASIC,
        TIER_2_RESOURCE,
        TIER_3_MID_GEAR,
        TIER_4_RARE,
        TIER_5_JACKPOT;

        boolean isHighTier() {
            return this == TIER_4_RARE || this == TIER_5_JACKPOT;
        }
    }

    private enum LootCategory {
        FARM_FOOD,
        JUNK_SCRAP,
        MINERAL_ORE,
        NETHER_END_MAT,
        TOOL_GEAR,
        COMBAT,
        TREASURE
    }

    private record LootEntry(
            String id,
            RarityTier rarity,
            LootCategory category,
            double baseWeight,
            Function<Random, ItemStack> factory
    ) {
    }

    private static final int MIN_ROLLS = 4;
    private static final int MAX_ROLLS = 9;

    private final NamespacedKey filledKey;
    private final NamespacedKey preservedVanillaKey;
    private final List<LootEntry> pool100;

    public LootHelper(KwokkuTerraPlugin plugin) {
        this.filledKey = new NamespacedKey(plugin, "loot_filled_v571");
        this.preservedVanillaKey = new NamespacedKey(plugin, "preserve_vanilla_loot");
        this.pool100 = build100ItemWeightedPool();
    }

    public void markVanillaPreserved(Block block) {
        if (block == null) return;
        BlockState state = block.getState();
        if (state instanceof Chest chest) {
            chest.getPersistentDataContainer().set(preservedVanillaKey, PersistentDataType.BYTE, (byte) 1);
            chest.update(true, false);
        }
    }

    public boolean populateContainerBlock(Block block, Random random, LootTier tier, boolean keepExisting) {
        if (block == null) return false;
        if (block.getType() != Material.CHEST && block.getType() != Material.TRAPPED_CHEST && block.getType() != Material.BARREL) {
            block.setType(Material.CHEST, false);
        }

        BlockState state = block.getState();
        if (state instanceof Chest chest) {
            // Strictly protect Ruined Nether Portals & other vanilla LootTable chests
            if (chest.getPersistentDataContainer().has(preservedVanillaKey, PersistentDataType.BYTE)) return true;
            if (chest.getLootTable() != null && keepExisting) return true;

            Inventory snap = chest.getSnapshotInventory();
            if (keepExisting && countItems(snap) > 0) {
                return true;
            }

            snap.clear();
            rollAndScatterLoot(snap, random, tier);
            chest.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
            chest.update(true, false);
            return true;
        } else if (state instanceof Barrel barrel) {
            Inventory snap = barrel.getSnapshotInventory();
            if (!keepExisting || countItems(snap) == 0) {
                if (!keepExisting) snap.clear();
                rollAndScatterLoot(snap, random, tier);
                barrel.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
                barrel.update(true, false);
            }
            return true;
        }
        return false;
    }

    public void fillOpenInventoryIfEmpty(Inventory inv, Random random, LootTier tier) {
        if (inv == null || countItems(inv) > 0) return;
        if (inv.getHolder() instanceof Chest chest) {
            if (chest.getLootTable() != null) return;
            if (chest.getPersistentDataContainer().has(preservedVanillaKey, PersistentDataType.BYTE)) return;
            if (chest.getPersistentDataContainer().has(filledKey, PersistentDataType.BYTE)) return;
            chest.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
            chest.update(true, false);
        } else if (inv.getHolder() instanceof Barrel barrel) {
            if (barrel.getPersistentDataContainer().has(filledKey, PersistentDataType.BYTE)) return;
            barrel.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
            barrel.update(true, false);
        }
        rollAndScatterLoot(inv, random, tier);
    }

    public int countItems(Inventory inv) {
        int c = 0;
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() != Material.AIR && item.getAmount() > 0) c++;
        }
        return c;
    }

    /**
     * Core v5.7.1 Roll Engine:
     * - Picks 4 to 9 independent rolls.
     * - Scatters items across randomly shuffled empty slots across the whole chest.
     * - Enforces the Anti-Overpowered Guardrail: at most 1 item from Tier 4 or Tier 5 per container.
     */
    private void rollAndScatterLoot(Inventory inv, Random random, LootTier tier) {
        List<Integer> emptySlots = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack cur = inv.getItem(i);
            if (cur == null || cur.getType() == Material.AIR) {
                emptySlots.add(i);
            }
        }
        if (emptySlots.isEmpty()) return;
        Collections.shuffle(emptySlots, random);

        int rolls = Math.min(emptySlots.size(), MIN_ROLLS + random.nextInt(MAX_ROLLS - MIN_ROLLS + 1));
        boolean hasHighTier = false;
        Set<String> rolledEquipmentIds = new HashSet<>();

        for (int r = 0; r < rolls; r++) {
            LootEntry chosen = pickOneWeightedEntry(random, tier, hasHighTier, rolledEquipmentIds);
            if (chosen == null) continue;

            if (chosen.rarity().isHighTier()) {
                // Anti-OP Guardrail: lock all remaining rolls in this container to Tiers 1-3
                hasHighTier = true;
            }
            if (chosen.rarity() == RarityTier.TIER_3_MID_GEAR || chosen.rarity().isHighTier()) {
                rolledEquipmentIds.add(chosen.id());
            }

            ItemStack stack = chosen.factory().apply(random);
            if (stack != null && stack.getType() != Material.AIR && stack.getAmount() > 0) {
                inv.setItem(emptySlots.get(r), stack);
            }
        }
    }

    private LootEntry pickOneWeightedEntry(Random random, LootTier tier, boolean blockHighTier, Set<String> blockedIds) {
        double totalWeight = 0.0;
        for (LootEntry entry : pool100) {
            if (blockHighTier && entry.rarity().isHighTier()) continue;
            if (blockedIds.contains(entry.id())) continue;
            totalWeight += effectiveWeight(entry, tier);
        }
        if (totalWeight <= 0.0) return null;

        double target = random.nextDouble() * totalWeight;
        double cumulative = 0.0;
        LootEntry lastValid = null;

        for (LootEntry entry : pool100) {
            if (blockHighTier && entry.rarity().isHighTier()) continue;
            if (blockedIds.contains(entry.id())) continue;
            lastValid = entry;
            cumulative += effectiveWeight(entry, tier);
            if (target <= cumulative) {
                return entry;
            }
        }
        return lastValid;
    }

    /**
     * Context-aware weight multiplier per LootTier so village, mineshaft, outpost,
     * ruin, Nether, and End chests feel thematically authentic while staying balanced.
     */
    private double effectiveWeight(LootEntry entry, LootTier tier) {
        double mult = 1.0;
        LootCategory cat = entry.category();
        RarityTier rarity = entry.rarity();

        switch (tier) {
            case VILLAGE_HOUSE -> {
                if (cat == LootCategory.FARM_FOOD) mult *= 1.85;
                else if (cat == LootCategory.TOOL_GEAR) mult *= 1.35;
                else if (cat == LootCategory.NETHER_END_MAT) mult *= 0.25;
                else if (cat == LootCategory.MINERAL_ORE && rarity.isHighTier()) mult *= 0.60;
                if (rarity == RarityTier.TIER_5_JACKPOT) mult *= 0.45;
            }
            case FESTIVE_CABIN -> {
                if (cat == LootCategory.FARM_FOOD) mult *= 1.95;
                else if (entry.id().equals("t1_31_cookie") || entry.id().equals("t1_32_sweet_berries") || entry.id().equals("t2_30_lantern")) {
                    mult *= 2.40;
                } else if (cat == LootCategory.NETHER_END_MAT) mult *= 0.30;
                if (rarity == RarityTier.TIER_5_JACKPOT) mult *= 0.55;
            }
            case OUTPOST_LOOT -> {
                if (cat == LootCategory.COMBAT) mult *= 1.90;
                else if (cat == LootCategory.FARM_FOOD) mult *= 1.20;
                else if (cat == LootCategory.NETHER_END_MAT) mult *= 0.35;
                if (entry.id().equals("t1_09_arrow") || entry.id().equals("t3_10_crossbow")) mult *= 1.60;
            }
            case MINESHAFT_STEALTH -> {
                if (cat == LootCategory.MINERAL_ORE) mult *= 1.75;
                else if (cat == LootCategory.JUNK_SCRAP) mult *= 1.25;
                else if (cat == LootCategory.TREASURE) mult *= 1.20;
                else if (cat == LootCategory.FARM_FOOD) mult *= 0.55;
                if (entry.id().equals("t1_27_rail") || entry.id().equals("t1_17_torch") || entry.id().equals("t1_28_cobweb")) {
                    mult *= 1.60;
                }
            }
            case OVERWORLD_RUIN -> {
                if (cat == LootCategory.TREASURE) mult *= 1.30;
                else if (cat == LootCategory.TOOL_GEAR || cat == LootCategory.COMBAT) mult *= 1.20;
                else if (cat == LootCategory.NETHER_END_MAT) mult *= 0.55;
            }
            case NETHER_RUIN -> {
                if (cat == LootCategory.NETHER_END_MAT) mult *= 2.10;
                else if (cat == LootCategory.MINERAL_ORE || cat == LootCategory.COMBAT) mult *= 1.25;
                else if (cat == LootCategory.FARM_FOOD) mult *= 0.45;
                if (rarity == RarityTier.TIER_4_RARE || rarity == RarityTier.TIER_5_JACKPOT) mult *= 1.25;
            }
            case DRAGON_SUPPLY -> {
                if (cat == LootCategory.COMBAT || cat == LootCategory.NETHER_END_MAT) mult *= 1.85;
                else if (cat == LootCategory.JUNK_SCRAP) mult *= 0.50;
                if (rarity == RarityTier.TIER_3_MID_GEAR) mult *= 1.45;
                if (rarity == RarityTier.TIER_4_RARE || rarity == RarityTier.TIER_5_JACKPOT) mult *= 1.35;
            }
            case END_RUIN -> {
                if (cat == LootCategory.NETHER_END_MAT || cat == LootCategory.TREASURE) mult *= 1.85;
                else if (cat == LootCategory.JUNK_SCRAP) mult *= 0.65;
                if (rarity == RarityTier.TIER_4_RARE || rarity == RarityTier.TIER_5_JACKPOT) mult *= 1.35;
            }
            case VANILLA_CHEST -> {
                if (rarity == RarityTier.TIER_5_JACKPOT) mult *= 0.70;
            }
        }
        return Math.max(0.05, entry.baseWeight() * mult);
    }

    /**
     * Builds the exact 100-item weighted pool across 5 Rarity Tiers:
     * - Tier 1: 35 items (Weight 50-100, qty 2-8)
     * - Tier 2: 30 items (Weight 20-40, qty 1-5)
     * - Tier 3: 20 items (Weight 8-15,  qty 1)
     * - Tier 4: 10 items (Weight 2-5,   qty 1-2 / max 1 for Ancient Debris)
     * - Tier 5: 5 items  (Weight 0.2-1, qty 1)
     */
    private List<LootEntry> build100ItemWeightedPool() {
        List<LootEntry> list = new ArrayList<>(100);

        // ======================================================================
        // TIER 1 - BASIC & USEFUL JUNK (35 items | Weight: 50 - 100 | Qty: 2 - 8)
        // ======================================================================
        list.add(new LootEntry("t1_01_bread", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 94.0, r -> stack(Material.BREAD, 2, 6, r)));
        list.add(new LootEntry("t1_02_apple", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 90.0, r -> stack(Material.APPLE, 2, 6, r)));
        list.add(new LootEntry("t1_03_bone", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 92.0, r -> stack(Material.BONE, 2, 7, r)));
        list.add(new LootEntry("t1_04_string", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 94.0, r -> stack(Material.STRING, 2, 8, r)));
        list.add(new LootEntry("t1_05_stick", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 100.0, r -> stack(Material.STICK, 3, 8, r)));
        list.add(new LootEntry("t1_06_coal", RarityTier.TIER_1_BASIC, LootCategory.MINERAL_ORE, 86.0, r -> stack(Material.COAL, 2, 7, r)));
        list.add(new LootEntry("t1_07_cobblestone", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 96.0, r -> stack(Material.COBBLESTONE, 3, 8, r)));
        list.add(new LootEntry("t1_08_wheat_seeds", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 88.0, r -> stack(Material.WHEAT_SEEDS, 2, 8, r)));
        list.add(new LootEntry("t1_09_arrow", RarityTier.TIER_1_BASIC, LootCategory.COMBAT, 84.0, r -> stack(Material.ARROW, 3, 8, r)));
        list.add(new LootEntry("t1_10_paper", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 88.0, r -> stack(Material.PAPER, 2, 7, r)));
        list.add(new LootEntry("t1_11_leather", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 72.0, r -> stack(Material.LEATHER, 2, 5, r)));
        list.add(new LootEntry("t1_12_rotten_flesh", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 98.0, r -> stack(Material.ROTTEN_FLESH, 2, 8, r)));
        list.add(new LootEntry("t1_13_glass_bottle", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 78.0, r -> stack(Material.GLASS_BOTTLE, 2, 5, r)));
        list.add(new LootEntry("t1_14_feather", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 85.0, r -> stack(Material.FEATHER, 2, 7, r)));
        list.add(new LootEntry("t1_15_gravel", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 82.0, r -> stack(Material.GRAVEL, 3, 8, r)));
        list.add(new LootEntry("t1_16_clay_ball", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 76.0, r -> stack(Material.CLAY_BALL, 2, 7, r)));
        list.add(new LootEntry("t1_17_torch", RarityTier.TIER_1_BASIC, LootCategory.MINERAL_ORE, 90.0, r -> stack(Material.TORCH, 3, 8, r)));
        list.add(new LootEntry("t1_18_flint", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 80.0, r -> stack(Material.FLINT, 2, 6, r)));
        list.add(new LootEntry("t1_19_wheat", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 86.0, r -> stack(Material.WHEAT, 2, 7, r)));
        list.add(new LootEntry("t1_20_potato", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 82.0, r -> stack(Material.POTATO, 2, 6, r)));
        list.add(new LootEntry("t1_21_carrot", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 82.0, r -> stack(Material.CARROT, 2, 6, r)));
        list.add(new LootEntry("t1_22_beetroot_seeds", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 74.0, r -> stack(Material.BEETROOT_SEEDS, 2, 6, r)));
        list.add(new LootEntry("t1_23_pumpkin_seeds", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 70.0, r -> stack(Material.PUMPKIN_SEEDS, 2, 6, r)));
        list.add(new LootEntry("t1_24_melon_seeds", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 68.0, r -> stack(Material.MELON_SEEDS, 2, 6, r)));
        list.add(new LootEntry("t1_25_oak_planks", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 84.0, r -> stack(Material.OAK_PLANKS, 3, 8, r)));
        list.add(new LootEntry("t1_26_oak_log", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 70.0, r -> stack(Material.OAK_LOG, 2, 5, r)));
        list.add(new LootEntry("t1_27_rail", RarityTier.TIER_1_BASIC, LootCategory.MINERAL_ORE, 64.0, r -> stack(Material.RAIL, 3, 8, r)));
        list.add(new LootEntry("t1_28_cobweb", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 76.0, r -> stack(Material.COBWEB, 2, 5, r)));
        list.add(new LootEntry("t1_29_spider_eye", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 78.0, r -> stack(Material.SPIDER_EYE, 2, 5, r)));
        list.add(new LootEntry("t1_30_bowl", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 74.0, r -> stack(Material.BOWL, 2, 4, r)));
        list.add(new LootEntry("t1_31_cookie", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 62.0, r -> stack(Material.COOKIE, 2, 6, r)));
        list.add(new LootEntry("t1_32_sweet_berries", RarityTier.TIER_1_BASIC, LootCategory.FARM_FOOD, 66.0, r -> stack(Material.SWEET_BERRIES, 2, 7, r)));
        list.add(new LootEntry("t1_33_charcoal", RarityTier.TIER_1_BASIC, LootCategory.MINERAL_ORE, 68.0, r -> stack(Material.CHARCOAL, 2, 6, r)));
        list.add(new LootEntry("t1_34_sand", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 72.0, r -> stack(Material.SAND, 3, 8, r)));
        list.add(new LootEntry("t1_35_ink_sac", RarityTier.TIER_1_BASIC, LootCategory.JUNK_SCRAP, 56.0, r -> stack(Material.INK_SAC, 2, 5, r)));

        // ======================================================================
        // TIER 2 - RESOURCES & RAW MATERIALS (30 items | Weight: 20 - 40 | Qty: 1 - 5)
        // ======================================================================
        list.add(new LootEntry("t2_01_iron_ingot", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 38.0, r -> stack(Material.IRON_INGOT, 1, 4, r)));
        list.add(new LootEntry("t2_02_copper_ingot", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 40.0, r -> stack(Material.COPPER_INGOT, 2, 5, r)));
        list.add(new LootEntry("t2_03_gold_ingot", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 30.0, r -> stack(Material.GOLD_INGOT, 1, 3, r)));
        list.add(new LootEntry("t2_04_lapis_lazuli", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 34.0, r -> stack(Material.LAPIS_LAZULI, 2, 5, r)));
        list.add(new LootEntry("t2_05_redstone", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 36.0, r -> stack(Material.REDSTONE, 2, 5, r)));
        list.add(new LootEntry("t2_06_emerald", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 26.0, r -> stack(Material.EMERALD, 1, 3, r)));
        list.add(new LootEntry("t2_07_quartz", RarityTier.TIER_2_RESOURCE, LootCategory.NETHER_END_MAT, 32.0, r -> stack(Material.QUARTZ, 2, 5, r)));
        list.add(new LootEntry("t2_08_glowstone_dust", RarityTier.TIER_2_RESOURCE, LootCategory.NETHER_END_MAT, 30.0, r -> stack(Material.GLOWSTONE_DUST, 2, 5, r)));
        list.add(new LootEntry("t2_09_ender_pearl", RarityTier.TIER_2_RESOURCE, LootCategory.NETHER_END_MAT, 24.0, r -> stack(Material.ENDER_PEARL, 1, 2, r)));
        list.add(new LootEntry("t2_10_gunpowder", RarityTier.TIER_2_RESOURCE, LootCategory.COMBAT, 36.0, r -> stack(Material.GUNPOWDER, 1, 4, r)));
        list.add(new LootEntry("t2_11_slime_ball", RarityTier.TIER_2_RESOURCE, LootCategory.JUNK_SCRAP, 28.0, r -> stack(Material.SLIME_BALL, 1, 4, r)));
        list.add(new LootEntry("t2_12_honey_bottle", RarityTier.TIER_2_RESOURCE, LootCategory.FARM_FOOD, 28.0, r -> stack(Material.HONEY_BOTTLE, 1, 3, r)));
        list.add(new LootEntry("t2_13_honeycomb", RarityTier.TIER_2_RESOURCE, LootCategory.FARM_FOOD, 30.0, r -> stack(Material.HONEYCOMB, 1, 4, r)));
        list.add(new LootEntry("t2_14_amethyst_shard", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 32.0, r -> stack(Material.AMETHYST_SHARD, 2, 5, r)));
        list.add(new LootEntry("t2_15_raw_iron", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 38.0, r -> stack(Material.RAW_IRON, 2, 5, r)));
        list.add(new LootEntry("t2_16_raw_gold", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 28.0, r -> stack(Material.RAW_GOLD, 1, 4, r)));
        list.add(new LootEntry("t2_17_raw_copper", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 40.0, r -> stack(Material.RAW_COPPER, 2, 5, r)));
        list.add(new LootEntry("t2_18_iron_nugget", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 40.0, r -> stack(Material.IRON_NUGGET, 2, 5, r)));
        list.add(new LootEntry("t2_19_gold_nugget", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 38.0, r -> stack(Material.GOLD_NUGGET, 2, 5, r)));
        list.add(new LootEntry("t2_20_obsidian", RarityTier.TIER_2_RESOURCE, LootCategory.NETHER_END_MAT, 24.0, r -> stack(Material.OBSIDIAN, 1, 3, r)));
        list.add(new LootEntry("t2_21_blaze_powder", RarityTier.TIER_2_RESOURCE, LootCategory.NETHER_END_MAT, 22.0, r -> stack(Material.BLAZE_POWDER, 1, 3, r)));
        list.add(new LootEntry("t2_22_magma_cream", RarityTier.TIER_2_RESOURCE, LootCategory.NETHER_END_MAT, 24.0, r -> stack(Material.MAGMA_CREAM, 1, 3, r)));
        list.add(new LootEntry("t2_23_phantom_membrane", RarityTier.TIER_2_RESOURCE, LootCategory.NETHER_END_MAT, 22.0, r -> stack(Material.PHANTOM_MEMBRANE, 1, 2, r)));
        list.add(new LootEntry("t2_24_prismarine_shard", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 26.0, r -> stack(Material.PRISMARINE_SHARD, 1, 4, r)));
        list.add(new LootEntry("t2_25_prismarine_crystals", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 24.0, r -> stack(Material.PRISMARINE_CRYSTALS, 1, 4, r)));
        list.add(new LootEntry("t2_26_experience_bottle", RarityTier.TIER_2_RESOURCE, LootCategory.TREASURE, 25.0, r -> stack(Material.EXPERIENCE_BOTTLE, 1, 3, r)));
        list.add(new LootEntry("t2_27_glow_ink_sac", RarityTier.TIER_2_RESOURCE, LootCategory.MINERAL_ORE, 28.0, r -> stack(Material.GLOW_INK_SAC, 1, 4, r)));
        list.add(new LootEntry("t2_28_cooked_beef", RarityTier.TIER_2_RESOURCE, LootCategory.FARM_FOOD, 34.0, r -> stack(Material.COOKED_BEEF, 1, 4, r)));
        list.add(new LootEntry("t2_29_golden_carrot", RarityTier.TIER_2_RESOURCE, LootCategory.FARM_FOOD, 22.0, r -> stack(Material.GOLDEN_CARROT, 1, 3, r)));
        list.add(new LootEntry("t2_30_lantern", RarityTier.TIER_2_RESOURCE, LootCategory.TOOL_GEAR, 35.0, r -> stack(Material.LANTERN, 1, 3, r)));

        // ======================================================================
        // TIER 3 - MID-TIER EQUIPMENT & TOOLS (20 items | Weight: 8 - 15 | Qty: 1)
        // ======================================================================
        list.add(new LootEntry("t3_01_iron_helmet", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 14.0, r -> wornItem(Material.IRON_HELMET, 55, r)));
        list.add(new LootEntry("t3_02_iron_chestplate", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 11.0, r -> wornItem(Material.IRON_CHESTPLATE, 75, r)));
        list.add(new LootEntry("t3_03_iron_leggings", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 12.0, r -> wornItem(Material.IRON_LEGGINGS, 70, r)));
        list.add(new LootEntry("t3_04_iron_boots", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 14.0, r -> wornItem(Material.IRON_BOOTS, 60, r)));
        list.add(new LootEntry("t3_05_iron_sword", RarityTier.TIER_3_MID_GEAR, LootCategory.COMBAT, 14.0, r -> wornItem(Material.IRON_SWORD, 85, r)));
        list.add(new LootEntry("t3_06_iron_pickaxe", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 14.0, r -> wornItem(Material.IRON_PICKAXE, 85, r)));
        list.add(new LootEntry("t3_07_iron_axe", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 13.0, r -> wornItem(Material.IRON_AXE, 85, r)));
        list.add(new LootEntry("t3_08_iron_shovel", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 15.0, r -> wornItem(Material.IRON_SHOVEL, 85, r)));
        list.add(new LootEntry("t3_09_bow", RarityTier.TIER_3_MID_GEAR, LootCategory.COMBAT, 13.0, r -> wornItem(Material.BOW, 120, r)));
        list.add(new LootEntry("t3_10_crossbow", RarityTier.TIER_3_MID_GEAR, LootCategory.COMBAT, 12.0, r -> wornItem(Material.CROSSBOW, 110, r)));
        list.add(new LootEntry("t3_11_shield", RarityTier.TIER_3_MID_GEAR, LootCategory.COMBAT, 13.0, r -> wornItem(Material.SHIELD, 90, r)));
        list.add(new LootEntry("t3_12_saddle", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 11.0, r -> new ItemStack(Material.SADDLE, 1)));
        list.add(new LootEntry("t3_13_name_tag", RarityTier.TIER_3_MID_GEAR, LootCategory.TREASURE, 10.0, r -> new ItemStack(Material.NAME_TAG, 1)));
        list.add(new LootEntry("t3_14_golden_apple", RarityTier.TIER_3_MID_GEAR, LootCategory.FARM_FOOD, 9.0, r -> new ItemStack(Material.GOLDEN_APPLE, 1)));
        list.add(new LootEntry("t3_15_potion_healing", RarityTier.TIER_3_MID_GEAR, LootCategory.COMBAT, 11.0, r -> safePotion("HEALING", "INSTANT_HEAL")));
        list.add(new LootEntry("t3_16_potion_swiftness", RarityTier.TIER_3_MID_GEAR, LootCategory.COMBAT, 11.0, r -> safePotion("SWIFTNESS", "SPEED")));
        list.add(new LootEntry("t3_17_music_disc_cat", RarityTier.TIER_3_MID_GEAR, LootCategory.TREASURE, 8.0, r -> new ItemStack(Material.MUSIC_DISC_CAT, 1)));
        list.add(new LootEntry("t3_18_music_disc_blocks", RarityTier.TIER_3_MID_GEAR, LootCategory.TREASURE, 8.0, r -> new ItemStack(Material.MUSIC_DISC_BLOCKS, 1)));
        list.add(new LootEntry("t3_19_compass", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 13.0, r -> new ItemStack(Material.COMPASS, 1)));
        list.add(new LootEntry("t3_20_clock", RarityTier.TIER_3_MID_GEAR, LootCategory.TOOL_GEAR, 13.0, r -> new ItemStack(Material.CLOCK, 1)));

        // ======================================================================
        // TIER 4 - RARE ITEMS & ENCHANTED BOOKS (10 items | Weight: 2 - 5)
        // ======================================================================
        list.add(new LootEntry("t4_01_diamond", RarityTier.TIER_4_RARE, LootCategory.MINERAL_ORE, 5.0, r -> stack(Material.DIAMOND, 1, 2, r)));
        list.add(new LootEntry("t4_02_book_protection2", RarityTier.TIER_4_RARE, LootCategory.TREASURE, 3.6, r -> enchantedBook(Enchantment.PROTECTION, 2)));
        list.add(new LootEntry("t4_03_book_sharpness2", RarityTier.TIER_4_RARE, LootCategory.COMBAT, 3.6, r -> enchantedBook(Enchantment.SHARPNESS, 2)));
        list.add(new LootEntry("t4_04_book_fortune1", RarityTier.TIER_4_RARE, LootCategory.MINERAL_ORE, 3.2, r -> enchantedBook(Enchantment.FORTUNE, 1)));
        list.add(new LootEntry("t4_05_book_mending", RarityTier.TIER_4_RARE, LootCategory.TREASURE, 2.2, r -> enchantedBook(Enchantment.MENDING, 1)));
        list.add(new LootEntry("t4_06_book_unbreaking2", RarityTier.TIER_4_RARE, LootCategory.TOOL_GEAR, 4.0, r -> enchantedBook(Enchantment.UNBREAKING, 2)));
        list.add(new LootEntry("t4_07_diamond_horse_armor", RarityTier.TIER_4_RARE, LootCategory.TREASURE, 3.0, r -> new ItemStack(Material.DIAMOND_HORSE_ARMOR, 1)));
        list.add(new LootEntry("t4_08_ancient_debris", RarityTier.TIER_4_RARE, LootCategory.NETHER_END_MAT, 2.0, r -> new ItemStack(Material.ANCIENT_DEBRIS, 1)));
        list.add(new LootEntry("t4_09_potion_fire_res", RarityTier.TIER_4_RARE, LootCategory.NETHER_END_MAT, 4.2, r -> safePotion("FIRE_RESISTANCE")));
        list.add(new LootEntry("t4_10_potion_invisibility", RarityTier.TIER_4_RARE, LootCategory.COMBAT, 3.8, r -> safePotion("INVISIBILITY")));

        // ======================================================================
        // TIER 5 - ULTRA-RARE JACKPOT TREASURES (5 items | Weight: 0.2 - 1.0 | Qty: 1)
        // ======================================================================
        list.add(new LootEntry("t5_01_enchanted_gapple", RarityTier.TIER_5_JACKPOT, LootCategory.TREASURE, 0.60, r -> new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1)));
        list.add(new LootEntry("t5_02_smithing_template", RarityTier.TIER_5_JACKPOT, LootCategory.TREASURE, 0.85, r -> new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1)));
        list.add(new LootEntry("t5_03_trident", RarityTier.TIER_5_JACKPOT, LootCategory.COMBAT, 0.50, r -> new ItemStack(Material.TRIDENT, 1)));
        list.add(new LootEntry("t5_04_totem_undying", RarityTier.TIER_5_JACKPOT, LootCategory.TREASURE, 0.40, r -> new ItemStack(Material.TOTEM_OF_UNDYING, 1)));
        list.add(new LootEntry("t5_05_heavy_core", RarityTier.TIER_5_JACKPOT, LootCategory.TREASURE, 0.25, r -> {
            Material core = Material.matchMaterial("HEAVY_CORE");
            return core != null ? new ItemStack(core, 1) : enchantedBook(Enchantment.FORTUNE, 3);
        }));

        return Collections.unmodifiableList(list);
    }

    private ItemStack stack(Material mat, int min, int max, Random r) {
        int amount = (max <= min) ? min : (min + r.nextInt(max - min + 1));
        return new ItemStack(mat, amount);
    }

    private ItemStack wornItem(Material mat, int maxWear, Random r) {
        ItemStack stack = new ItemStack(mat, 1);
        if (r.nextInt(3) != 0) {
            ItemMeta meta = stack.getItemMeta();
            if (meta instanceof Damageable dmg) {
                dmg.setDamage(r.nextInt(Math.max(1, maxWear)));
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    private ItemStack enchantedBook(Enchantment ench, int level) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK, 1);
        if (book.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            meta.addStoredEnchant(ench, level, true);
            book.setItemMeta(meta);
        }
        return book;
    }

    private ItemStack safePotion(String... candidateNames) {
        ItemStack stack = new ItemStack(Material.POTION, 1);
        if (stack.getItemMeta() instanceof PotionMeta meta) {
            PotionType resolved = PotionType.HEALING;
            for (String name : candidateNames) {
                try {
                    resolved = PotionType.valueOf(name);
                    break;
                } catch (IllegalArgumentException ignored) {
                }
            }
            meta.setBasePotionType(resolved);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
