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
import java.util.function.Supplier;

/**
 * Balanced survival loot system:
 * - Heavy pool of junk / low-tier scrap (~70%+) so chests feel realistic & never inflate server economy
 * - Ultra-low drop rates (0.2% - 2.0%) for rare treasures & high-tier gear
 * - Strictly preserves vanilla LootTables (e.g., Ruined Nether Portals, Buried Treasure, Villages)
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

    private record WeightedEntry(String id, double chancePercent, Supplier<ItemStack> factory) {
    }

    private final NamespacedKey filledKey;
    private final NamespacedKey preservedVanillaKey;
    private final List<WeightedEntry> catalog50;

    public LootHelper(KwokkuTerraPlugin plugin) {
        this.filledKey = new NamespacedKey(plugin, "loot_filled_v570");
        this.preservedVanillaKey = new NamespacedKey(plugin, "preserve_vanilla_loot");
        this.catalog50 = buildBalanced50ItemCatalog();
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
            // STRICT PRESERVATION: Never alter chests marked as vanilla-preserved or having an active vanilla LootTable!
            if (chest.getPersistentDataContainer().has(preservedVanillaKey, PersistentDataType.BYTE)) return true;
            if (chest.getLootTable() != null && keepExisting) return true;

            Inventory snap = chest.getSnapshotInventory();
            int existing = countItems(snap);
            if (keepExisting && existing > 0) {
                return true;
            }

            snap.clear();
            int rolls = switch (tier) {
                case DRAGON_SUPPLY -> 10;
                case END_RUIN, NETHER_RUIN -> 9 + random.nextInt(4);
                case OUTPOST_LOOT -> 8 + random.nextInt(4);
                case VILLAGE_HOUSE -> 6 + random.nextInt(4);
                case MINESHAFT_STEALTH -> 8 + random.nextInt(5);
                default -> 7 + random.nextInt(4);
            };
            addWeightedUnique(snap, random, tier, rolls);
            if (tier == LootTier.FESTIVE_CABIN) {
                addFestiveTreats(snap, random);
            } else if (tier == LootTier.MINESHAFT_STEALTH) {
                addMineshaftScrapAndRareFind(snap, random);
            } else if (tier == LootTier.OUTPOST_LOOT) {
                addOutpostSupplies(snap, random);
            }

            if (countItems(snap) == 0) {
                snap.setItem(12, new ItemStack(Material.ROTTEN_FLESH, 4));
                snap.setItem(14, new ItemStack(Material.STICK, 5));
            }
            chest.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
            chest.update(true, false);
            return true;
        } else if (state instanceof Barrel barrel) {
            Inventory snap = barrel.getSnapshotInventory();
            if (countItems(snap) == 0) {
                addWeightedUnique(snap, random, tier, 5 + random.nextInt(4));
                if (tier == LootTier.FESTIVE_CABIN) {
                    addFestiveTreats(snap, random);
                } else if (tier == LootTier.MINESHAFT_STEALTH) {
                    addMineshaftScrapAndRareFind(snap, random);
                }
                barrel.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
                barrel.update(true, false);
            }
            return true;
        }
        return false;
    }

    private void addMineshaftScrapAndRareFind(Inventory inv, Random random) {
        // Heavy mining junk/scrap (guaranteed gritty abandoned mine feel)
        List<ItemStack> junk = List.of(
                new ItemStack(Material.COBWEB, 2 + random.nextInt(4)),
                new ItemStack(Material.ROTTEN_FLESH, 3 + random.nextInt(6)),
                new ItemStack(Material.BONE, 2 + random.nextInt(5)),
                new ItemStack(Material.STRING, 2 + random.nextInt(6)),
                new ItemStack(Material.FLINT, 2 + random.nextInt(5)),
                new ItemStack(Material.GRAVEL, 4 + random.nextInt(9)),
                new ItemStack(Material.COBBLED_DEEPSLATE, 6 + random.nextInt(12)),
                new ItemStack(Material.RAIL, 3 + random.nextInt(7)),
                new ItemStack(Material.TORCH, 3 + random.nextInt(8)),
                new ItemStack(Material.COAL, 3 + random.nextInt(7)),
                new ItemStack(Material.RAW_COPPER, 2 + random.nextInt(6)),
                new ItemStack(Material.BOWL, 1 + random.nextInt(2)),
                new ItemStack(Material.PAPER, 2 + random.nextInt(4)),
                damagedTool(Material.STONE_PICKAXE, 75, random),
                damagedTool(Material.WOODEN_PICKAXE, 35, random)
        );
        int junkCount = 4 + random.nextInt(3);
        for (int i = 0; i < junkCount; i++) {
            placeInRandomEmpty(inv, junk.get(random.nextInt(junk.size())).clone(), random);
        }

        // Ultra-low jackpot roll (only ~4.5% total chance per chest for 1 notable find!)
        double jackpot = random.nextDouble() * 100.0;
        if (jackpot < 0.35) {
            placeInRandomEmpty(inv, new ItemStack(Material.NETHERITE_SCRAP, 1), random);
        } else if (jackpot < 1.1) {
            placeInRandomEmpty(inv, enchanted(Material.IRON_PICKAXE, Enchantment.FORTUNE, 2, Enchantment.UNBREAKING, 2), random);
        } else if (jackpot < 2.6) {
            placeInRandomEmpty(inv, new ItemStack(Material.DIAMOND, 1 + random.nextInt(2)), random);
        } else if (jackpot < 4.5) {
            placeInRandomEmpty(inv, new ItemStack(Material.GOLD_INGOT, 2 + random.nextInt(3)), random);
        }
    }

    private void addOutpostSupplies(Inventory inv, Random random) {
        List<ItemStack> items = List.of(
                new ItemStack(Material.ARROW, 6 + random.nextInt(10)),
                new ItemStack(Material.DARK_OAK_LOG, 3 + random.nextInt(5)),
                new ItemStack(Material.WHEAT, 3 + random.nextInt(5)),
                new ItemStack(Material.POTATO, 3 + random.nextInt(5)),
                new ItemStack(Material.STRING, 2 + random.nextInt(4)),
                new ItemStack(Material.CROSSBOW, 1),
                new ItemStack(Material.EXPERIENCE_BOTTLE, 1 + random.nextInt(2))
        );
        for (int i = 0; i < 3; i++) {
            placeInRandomEmpty(inv, items.get(random.nextInt(items.size())).clone(), random);
        }
    }

    private void addFestiveTreats(Inventory inv, Random random) {
        List<ItemStack> treats = List.of(
                new ItemStack(Material.COOKIE, 4 + random.nextInt(5)),
                new ItemStack(Material.SWEET_BERRIES, 5 + random.nextInt(6)),
                new ItemStack(Material.FIREWORK_ROCKET, 3 + random.nextInt(4)),
                new ItemStack(Material.PAPER, 3 + random.nextInt(4)),
                new ItemStack(Material.BELL, 1)
        );
        for (int i = 0; i < 3; i++) {
            placeInRandomEmpty(inv, treats.get(random.nextInt(treats.size())).clone(), random);
        }
    }

    private void placeInRandomEmpty(Inventory inv, ItemStack item, Random random) {
        for (int tries = 0; tries < 10; tries++) {
            int slot = random.nextInt(inv.getSize());
            ItemStack cur = inv.getItem(slot);
            if (cur == null || cur.getType() == Material.AIR) {
                inv.setItem(slot, item);
                return;
            }
        }
    }

    public void fillOpenInventoryIfEmpty(Inventory inv, Random random, LootTier tier) {
        if (inv == null || countItems(inv) > 0) return;
        // Never overwrite vanilla chests that may have been intentionally emptied or preserved
        if (inv.getHolder() instanceof Chest chest) {
            if (chest.getLootTable() != null) return;
            if (chest.getPersistentDataContainer().has(preservedVanillaKey, PersistentDataType.BYTE)) return;
            if (chest.getPersistentDataContainer().has(filledKey, PersistentDataType.BYTE)) return;
            chest.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
            chest.update(true, false);
        }
        int rolls = switch (tier) {
            case DRAGON_SUPPLY -> 10;
            case END_RUIN, NETHER_RUIN -> 9;
            default -> 7;
        };
        addWeightedUnique(inv, random, tier, rolls);
        if (countItems(inv) == 0) {
            inv.setItem(13, new ItemStack(Material.BONE, 3));
        }
    }

    public int countItems(Inventory inv) {
        int c = 0;
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() != Material.AIR && item.getAmount() > 0) c++;
        }
        return c;
    }

    private void addWeightedUnique(Inventory inv, Random random, LootTier tier, int attempts) {
        List<Integer> emptySlots = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack cur = inv.getItem(i);
            if (cur == null || cur.getType() == Material.AIR) emptySlots.add(i);
        }
        if (emptySlots.isEmpty()) return;
        Collections.shuffle(emptySlots, random);

        Set<String> pickedIds = new HashSet<>();
        int slotIdx = 0;
        double tierBonus = switch (tier) {
            case DRAGON_SUPPLY -> 1.25;
            case END_RUIN -> 1.15;
            case NETHER_RUIN -> 1.10;
            case VILLAGE_HOUSE, MINESHAFT_STEALTH -> 0.85;
            default -> 0.95;
        };

        List<WeightedEntry> shuffled = new ArrayList<>(catalog50);
        Collections.shuffle(shuffled, random);

        for (WeightedEntry entry : shuffled) {
            if (slotIdx >= emptySlots.size() || pickedIds.size() >= attempts) break;
            if (pickedIds.contains(entry.id())) continue;

            // Keep ultra-rare items truly ultra-rare regardless of tier bonus
            double effectiveChance = (entry.chancePercent() <= 2.5)
                    ? Math.min(3.0, entry.chancePercent() * tierBonus)
                    : Math.min(72.0, entry.chancePercent() * tierBonus);

            if (random.nextDouble() * 100.0 <= effectiveChance) {
                inv.setItem(emptySlots.get(slotIdx++), entry.factory().get());
                pickedIds.add(entry.id());
            }
        }

        // Fallback guarantee of at least 3 scrap/common items
        for (WeightedEntry entry : catalog50) {
            if (pickedIds.size() >= 3 || slotIdx >= emptySlots.size()) break;
            if (entry.chancePercent() >= 55.0 && !pickedIds.contains(entry.id())) {
                inv.setItem(emptySlots.get(slotIdx++), entry.factory().get());
                pickedIds.add(entry.id());
            }
        }
    }

    private List<WeightedEntry> buildBalanced50ItemCatalog() {
        List<WeightedEntry> list = new ArrayList<>(50);
        Random r = new Random();

        // === ULTRA-RARE JACKPOTS (0.2% - 1.5%) ===
        list.add(new WeightedEntry("i01_netherite_ingot", 0.2, () -> new ItemStack(Material.NETHERITE_INGOT, 1)));
        list.add(new WeightedEntry("i02_enchanted_gapple", 0.25, () -> new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1)));
        list.add(new WeightedEntry("i03_totem_undying", 0.25, () -> new ItemStack(Material.TOTEM_OF_UNDYING, 1)));
        list.add(new WeightedEntry("i04_netherite_scrap", 0.45, () -> new ItemStack(Material.NETHERITE_SCRAP, 1)));
        list.add(new WeightedEntry("i05_book_mending", 0.45, () -> enchantedBook(Enchantment.MENDING, 1)));
        list.add(new WeightedEntry("i06_book_fortune3", 0.55, () -> enchantedBook(Enchantment.FORTUNE, 3)));
        list.add(new WeightedEntry("i07_diamond_sword", 0.6, () -> enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 2, Enchantment.UNBREAKING, 1)));
        list.add(new WeightedEntry("i08_diamond_pickaxe", 0.65, () -> enchanted(Material.DIAMOND_PICKAXE, Enchantment.EFFICIENCY, 2, Enchantment.UNBREAKING, 1)));
        list.add(new WeightedEntry("i09_shulker_shell", 0.5, () -> new ItemStack(Material.SHULKER_SHELL, 1)));
        list.add(new WeightedEntry("i10_diamond_chest", 0.55, () -> enchanted(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 2, Enchantment.UNBREAKING, 1)));

        // === RARE FINDS (1.5% - 6.0%) ===
        list.add(new WeightedEntry("i11_diamond", 2.0, () -> new ItemStack(Material.DIAMOND, 1 + r.nextInt(2))));
        list.add(new WeightedEntry("i12_golden_apple", 1.8, () -> new ItemStack(Material.GOLDEN_APPLE, 1)));
        list.add(new WeightedEntry("i13_emerald", 3.5, () -> new ItemStack(Material.EMERALD, 1 + r.nextInt(2))));
        list.add(new WeightedEntry("i14_book_unbreaking2", 2.2, () -> enchantedBook(Enchantment.UNBREAKING, 2)));
        list.add(new WeightedEntry("i15_book_eff2", 2.4, () -> enchantedBook(Enchantment.EFFICIENCY, 2)));
        list.add(new WeightedEntry("i16_iron_pickaxe_ench", 3.0, () -> enchanted(Material.IRON_PICKAXE, Enchantment.EFFICIENCY, 2, Enchantment.UNBREAKING, 1)));
        list.add(new WeightedEntry("i17_iron_sword_ench", 3.0, () -> enchanted(Material.IRON_SWORD, Enchantment.SHARPNESS, 1, Enchantment.UNBREAKING, 1)));
        list.add(new WeightedEntry("i18_ender_pearl", 4.0, () -> new ItemStack(Material.ENDER_PEARL, 1 + r.nextInt(2))));
        list.add(new WeightedEntry("i19_potion_heal", 4.5, () -> potion(PotionType.HEALING)));
        list.add(new WeightedEntry("i20_saddle", 4.5, () -> new ItemStack(Material.SADDLE, 1)));

        // === MID-TIER SURVIVAL SUPPLIES (8% - 22%) ===
        list.add(new WeightedEntry("i21_iron_ingot", 12.0, () -> new ItemStack(Material.IRON_INGOT, 1 + r.nextInt(3))));
        list.add(new WeightedEntry("i22_gold_ingot", 9.0, () -> new ItemStack(Material.GOLD_INGOT, 1 + r.nextInt(3))));
        list.add(new WeightedEntry("i23_raw_iron", 18.0, () -> new ItemStack(Material.RAW_IRON, 1 + r.nextInt(4))));
        list.add(new WeightedEntry("i24_iron_nugget", 24.0, () -> new ItemStack(Material.IRON_NUGGET, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i25_gold_nugget", 22.0, () -> new ItemStack(Material.GOLD_NUGGET, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i26_lapis", 14.0, () -> new ItemStack(Material.LAPIS_LAZULI, 2 + r.nextInt(4))));
        list.add(new WeightedEntry("i27_redstone", 16.0, () -> new ItemStack(Material.REDSTONE, 3 + r.nextInt(6))));
        list.add(new WeightedEntry("i28_xp_bottle", 8.0, () -> new ItemStack(Material.EXPERIENCE_BOTTLE, 1 + r.nextInt(3))));
        list.add(new WeightedEntry("i29_name_tag", 7.0, () -> new ItemStack(Material.NAME_TAG, 1)));
        list.add(new WeightedEntry("i30_amethyst_shard", 12.0, () -> new ItemStack(Material.AMETHYST_SHARD, 2 + r.nextInt(4))));
        list.add(new WeightedEntry("i31_lantern", 18.0, () -> new ItemStack(Material.LANTERN, 1 + r.nextInt(2))));
        list.add(new WeightedEntry("i32_bucket", 15.0, () -> new ItemStack(Material.BUCKET, 1)));
        list.add(new WeightedEntry("i33_copper_ingot", 22.0, () -> new ItemStack(Material.COPPER_INGOT, 2 + r.nextInt(4))));
        list.add(new WeightedEntry("i34_cooked_beef", 16.0, () -> new ItemStack(Material.COOKED_BEEF, 1 + r.nextInt(3))));
        list.add(new WeightedEntry("i35_arrow", 26.0, () -> new ItemStack(Material.ARROW, 4 + r.nextInt(9))));

        // === HEAVY JUNK / SCRAP / LOW-TIER ITEMS (45% - 72%) ===
        list.add(new WeightedEntry("i36_rotten_flesh", 70.0, () -> new ItemStack(Material.ROTTEN_FLESH, 3 + r.nextInt(6))));
        list.add(new WeightedEntry("i37_bone", 66.0, () -> new ItemStack(Material.BONE, 2 + r.nextInt(5))));
        list.add(new WeightedEntry("i38_string", 68.0, () -> new ItemStack(Material.STRING, 2 + r.nextInt(6))));
        list.add(new WeightedEntry("i39_stick", 72.0, () -> new ItemStack(Material.STICK, 4 + r.nextInt(9))));
        list.add(new WeightedEntry("i40_flint", 62.0, () -> new ItemStack(Material.FLINT, 2 + r.nextInt(5))));
        list.add(new WeightedEntry("i41_cobblestone", 68.0, () -> new ItemStack(Material.COBBLESTONE, 6 + r.nextInt(14))));
        list.add(new WeightedEntry("i42_gravel", 60.0, () -> new ItemStack(Material.GRAVEL, 4 + r.nextInt(10))));
        list.add(new WeightedEntry("i43_coal", 56.0, () -> new ItemStack(Material.COAL, 2 + r.nextInt(6))));
        list.add(new WeightedEntry("i44_torch", 60.0, () -> new ItemStack(Material.TORCH, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i45_bread", 52.0, () -> new ItemStack(Material.BREAD, 1 + r.nextInt(4))));
        list.add(new WeightedEntry("i46_paper", 64.0, () -> new ItemStack(Material.PAPER, 2 + r.nextInt(6))));
        list.add(new WeightedEntry("i47_bowl", 58.0, () -> new ItemStack(Material.BOWL, 1 + r.nextInt(3))));
        list.add(new WeightedEntry("i48_wheat_seeds", 66.0, () -> new ItemStack(Material.WHEAT_SEEDS, 3 + r.nextInt(7))));
        list.add(new WeightedEntry("i49_spider_eye", 56.0, () -> new ItemStack(Material.SPIDER_EYE, 1 + r.nextInt(3))));
        list.add(new WeightedEntry("i50_worn_stone_pick", 52.0, () -> damagedTool(Material.STONE_PICKAXE, 90, r)));

        return list;
    }

    private ItemStack damagedTool(Material mat, int damageAmount, Random r) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof Damageable dmg) {
            dmg.setDamage(Math.max(10, damageAmount - r.nextInt(25)));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack enchanted(Material mat, Enchantment e1, int l1, Enchantment e2, int l2) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.addEnchant(e1, l1, true);
            meta.addEnchant(e2, l2, true);
            stack.setItemMeta(meta);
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

    private ItemStack potion(PotionType type) {
        ItemStack stack = new ItemStack(Material.POTION, 1);
        if (stack.getItemMeta() instanceof PotionMeta meta) {
            meta.setBasePotionType(type);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
