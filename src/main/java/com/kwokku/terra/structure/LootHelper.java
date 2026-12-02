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

public final class LootHelper {

    public enum LootTier {
        OVERWORLD_RUIN,
        FESTIVE_CABIN,
        MINESHAFT_RICH,
        VANILLA_CHEST,
        NETHER_RUIN,
        DRAGON_SUPPLY,
        END_RUIN
    }

    private record WeightedEntry(String id, double chancePercent, Supplier<ItemStack> factory) {
    }

    private final NamespacedKey filledKey;
    private final List<WeightedEntry> catalog50;

    public LootHelper(KwokkuTerraPlugin plugin) {
        this.filledKey = new NamespacedKey(plugin, "loot_filled_v569");
        this.catalog50 = build50ItemCatalog();
    }

    public boolean populateContainerBlock(Block block, Random random, LootTier tier, boolean keepExisting) {
        if (block == null) return false;
        if (block.getType() != Material.CHEST && block.getType() != Material.TRAPPED_CHEST && block.getType() != Material.BARREL) {
            block.setType(Material.CHEST, false);
        }

        BlockState state = block.getState();
        if (state instanceof Chest chest) {
            if (chest.getLootTable() != null && keepExisting) return true;
            Inventory snap = chest.getSnapshotInventory();
            int existing = countItems(snap);
            if (keepExisting && existing >= 3) {
                addWeightedUnique(snap, random, tier, 3 + random.nextInt(3));
            } else {
                snap.clear();
                int rolls = switch (tier) {
                    case DRAGON_SUPPLY -> 14;
                    case END_RUIN, NETHER_RUIN -> 12 + random.nextInt(4);
                    default -> 10 + random.nextInt(4);
                };
                addWeightedUnique(snap, random, tier, rolls);
                if (tier == LootTier.FESTIVE_CABIN) {
                    addFestiveTreats(snap, random);
                } else if (tier == LootTier.MINESHAFT_RICH) {
                    addMineshaftWealth(snap, random);
                }
            }
            if (countItems(snap) == 0) {
                snap.setItem(12, new ItemStack(Material.IRON_INGOT, 4));
                snap.setItem(14, new ItemStack(Material.BREAD, 6));
            }
            chest.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
            chest.update(true, false);
            return true;
        } else if (state instanceof Barrel barrel) {
            Inventory snap = barrel.getSnapshotInventory();
            if (countItems(snap) == 0) {
                addWeightedUnique(snap, random, tier, 7 + random.nextInt(4));
                if (tier == LootTier.FESTIVE_CABIN) {
                    addFestiveTreats(snap, random);
                } else if (tier == LootTier.MINESHAFT_RICH) {
                    addMineshaftWealth(snap, random);
                }
                barrel.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
                barrel.update(true, false);
            }
            return true;
        }
        return false;
    }

    private void addFestiveTreats(Inventory inv, Random random) {
        List<ItemStack> treats = List.of(
                new ItemStack(Material.COOKIE, 6 + random.nextInt(7)),
                new ItemStack(Material.SWEET_BERRIES, 8 + random.nextInt(9)),
                new ItemStack(Material.FIREWORK_ROCKET, 6 + random.nextInt(7)),
                new ItemStack(Material.CAKE, 1),
                new ItemStack(Material.BELL, 1)
        );
        for (int i = 0; i < 3; i++) {
            int slot = random.nextInt(inv.getSize());
            if (inv.getItem(slot) == null || inv.getItem(slot).getType() == Material.AIR) {
                inv.setItem(slot, treats.get(random.nextInt(treats.size())).clone());
            }
        }
    }

    private void addMineshaftWealth(Inventory inv, Random random) {
        List<ItemStack> riches = List.of(
                new ItemStack(Material.DIAMOND, 2 + random.nextInt(5)),
                new ItemStack(Material.GOLD_INGOT, 6 + random.nextInt(10)),
                new ItemStack(Material.RAW_GOLD_BLOCK, 1 + random.nextInt(3)),
                new ItemStack(Material.RAW_IRON_BLOCK, 2 + random.nextInt(4)),
                new ItemStack(Material.EMERALD, 3 + random.nextInt(6)),
                new ItemStack(Material.GOLDEN_APPLE, 1 + random.nextInt(3)),
                new ItemStack(Material.TNT, 3 + random.nextInt(6)),
                enchanted(Material.DIAMOND_PICKAXE, Enchantment.FORTUNE, 3, Enchantment.EFFICIENCY, 4),
                enchanted(Material.IRON_PICKAXE, Enchantment.EFFICIENCY, 4, Enchantment.UNBREAKING, 3),
                new ItemStack(Material.NETHERITE_SCRAP, 1)
        );
        int bonusCount = 3 + random.nextInt(3);
        for (int i = 0; i < bonusCount; i++) {
            int slot = random.nextInt(inv.getSize());
            ItemStack cur = inv.getItem(slot);
            if (cur == null || cur.getType() == Material.AIR) {
                ItemStack pick = riches.get(random.nextInt(riches.size())).clone();
                if (pick.getType() == Material.NETHERITE_SCRAP && random.nextInt(4) != 0) {
                    pick = new ItemStack(Material.GOLD_INGOT, 8);
                }
                inv.setItem(slot, pick);
            }
        }
    }

    public void fillOpenInventoryIfEmpty(Inventory inv, Random random, LootTier tier) {
        if (inv == null || countItems(inv) > 0) return;
        int rolls = switch (tier) {
            case DRAGON_SUPPLY -> 14;
            case END_RUIN, NETHER_RUIN -> 12 + random.nextInt(4);
            default -> 10 + random.nextInt(4);
        };
        addWeightedUnique(inv, random, tier, rolls);
        if (countItems(inv) == 0) {
            inv.setItem(13, new ItemStack(Material.EMERALD, 3));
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
            case DRAGON_SUPPLY -> 1.35;
            case END_RUIN -> 1.25;
            case NETHER_RUIN -> 1.18;
            case MINESHAFT_RICH -> 1.32;
            case VANILLA_CHEST, FESTIVE_CABIN -> 1.05;
            default -> 1.0;
        };

        List<WeightedEntry> shuffled = new ArrayList<>(catalog50);
        Collections.shuffle(shuffled, random);

        for (WeightedEntry entry : shuffled) {
            if (slotIdx >= emptySlots.size() || pickedIds.size() >= attempts) break;
            if (pickedIds.contains(entry.id())) continue;

            double effectiveChance = Math.min(70.0, entry.chancePercent() * tierBonus);
            if (random.nextDouble() * 100.0 <= effectiveChance) {
                inv.setItem(emptySlots.get(slotIdx++), entry.factory().get());
                pickedIds.add(entry.id());
            }
        }

        for (WeightedEntry entry : catalog50) {
            if (pickedIds.size() >= 4 || slotIdx >= emptySlots.size()) break;
            if (entry.chancePercent() >= 40.0 && !pickedIds.contains(entry.id())) {
                inv.setItem(emptySlots.get(slotIdx++), entry.factory().get());
                pickedIds.add(entry.id());
            }
        }
    }

    private List<WeightedEntry> build50ItemCatalog() {
        List<WeightedEntry> list = new ArrayList<>(50);
        Random r = new Random();

        list.add(new WeightedEntry("i01_netherite_ingot", 1.5, () -> new ItemStack(Material.NETHERITE_INGOT, 1)));
        list.add(new WeightedEntry("i02_enchanted_gapple", 2.0, () -> new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1)));
        list.add(new WeightedEntry("i03_nether_star", 1.0, () -> new ItemStack(Material.NETHER_STAR, 1)));
        list.add(new WeightedEntry("i04_netherite_sword", 2.5, () -> enchanted(Material.NETHERITE_SWORD, Enchantment.SHARPNESS, 4, Enchantment.UNBREAKING, 3)));
        list.add(new WeightedEntry("i05_netherite_pickaxe", 2.5, () -> enchanted(Material.NETHERITE_PICKAXE, Enchantment.EFFICIENCY, 4, Enchantment.UNBREAKING, 3)));
        list.add(new WeightedEntry("i06_shulker_shell", 4.0, () -> new ItemStack(Material.SHULKER_SHELL, 1 + r.nextInt(2))));
        list.add(new WeightedEntry("i07_netherite_scrap", 5.0, () -> new ItemStack(Material.NETHERITE_SCRAP, 1 + r.nextInt(2))));
        list.add(new WeightedEntry("i08_totem_undying", 3.5, () -> new ItemStack(Material.TOTEM_OF_UNDYING, 1)));
        list.add(new WeightedEntry("i09_trident", 3.0, () -> new ItemStack(Material.TRIDENT, 1)));
        list.add(new WeightedEntry("i10_book_mending", 4.5, () -> enchantedBook(Enchantment.MENDING, 1)));

        list.add(new WeightedEntry("i11_diamond_sword", 10.0, () -> enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 3, Enchantment.UNBREAKING, 2)));
        list.add(new WeightedEntry("i12_diamond_pickaxe", 11.0, () -> enchanted(Material.DIAMOND_PICKAXE, Enchantment.EFFICIENCY, 3, Enchantment.UNBREAKING, 2)));
        list.add(new WeightedEntry("i13_diamond_axe", 10.0, () -> enchanted(Material.DIAMOND_AXE, Enchantment.SHARPNESS, 3, Enchantment.EFFICIENCY, 2)));
        list.add(new WeightedEntry("i14_diamond_chest", 9.0, () -> enchanted(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 2)));
        list.add(new WeightedEntry("i15_diamond_boots", 12.0, () -> enchanted(Material.DIAMOND_BOOTS, Enchantment.FEATHER_FALLING, 3, Enchantment.PROTECTION, 2)));
        list.add(new WeightedEntry("i16_bow_power", 12.0, () -> enchanted(Material.BOW, Enchantment.POWER, 3, Enchantment.UNBREAKING, 2)));
        list.add(new WeightedEntry("i17_book_sharp4", 11.0, () -> enchantedBook(Enchantment.SHARPNESS, 4)));
        list.add(new WeightedEntry("i18_book_prot4", 11.0, () -> enchantedBook(Enchantment.PROTECTION, 4)));
        list.add(new WeightedEntry("i19_book_fortune3", 10.0, () -> enchantedBook(Enchantment.FORTUNE, 3)));
        list.add(new WeightedEntry("i20_golden_apple", 18.0, () -> new ItemStack(Material.GOLDEN_APPLE, 1 + r.nextInt(3))));

        list.add(new WeightedEntry("i21_diamond", 24.0, () -> new ItemStack(Material.DIAMOND, 1 + r.nextInt(4))));
        list.add(new WeightedEntry("i22_emerald", 32.0, () -> new ItemStack(Material.EMERALD, 2 + r.nextInt(5))));
        list.add(new WeightedEntry("i23_gold_ingot", 36.0, () -> new ItemStack(Material.GOLD_INGOT, 3 + r.nextInt(6))));
        list.add(new WeightedEntry("i24_ender_pearl", 28.0, () -> new ItemStack(Material.ENDER_PEARL, 2 + r.nextInt(5))));
        list.add(new WeightedEntry("i25_blaze_rod", 25.0, () -> new ItemStack(Material.BLAZE_ROD, 1 + r.nextInt(4))));
        list.add(new WeightedEntry("i26_xp_bottle", 34.0, () -> new ItemStack(Material.EXPERIENCE_BOTTLE, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i27_potion_heal", 30.0, () -> potion(PotionType.STRONG_HEALING)));
        list.add(new WeightedEntry("i28_potion_fire_res", 28.0, () -> potion(PotionType.FIRE_RESISTANCE)));
        list.add(new WeightedEntry("i29_potion_slow_fall", 26.0, () -> potion(PotionType.SLOW_FALLING)));
        list.add(new WeightedEntry("i30_potion_strength", 25.0, () -> potion(PotionType.STRENGTH)));
        list.add(new WeightedEntry("i31_amethyst_shard", 38.0, () -> new ItemStack(Material.AMETHYST_SHARD, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i32_obsidian", 40.0, () -> new ItemStack(Material.OBSIDIAN, 3 + r.nextInt(6))));
        list.add(new WeightedEntry("i33_spectral_arrow", 38.0, () -> new ItemStack(Material.SPECTRAL_ARROW, 8 + r.nextInt(12))));
        list.add(new WeightedEntry("i34_iron_sword", 35.0, () -> enchanted(Material.IRON_SWORD, Enchantment.SHARPNESS, 2, Enchantment.UNBREAKING, 2)));
        list.add(new WeightedEntry("i35_iron_pickaxe", 35.0, () -> enchanted(Material.IRON_PICKAXE, Enchantment.EFFICIENCY, 2, Enchantment.UNBREAKING, 2)));

        list.add(new WeightedEntry("i36_iron_ingot", 58.0, () -> new ItemStack(Material.IRON_INGOT, 3 + r.nextInt(7))));
        list.add(new WeightedEntry("i37_cooked_beef", 65.0, () -> new ItemStack(Material.COOKED_BEEF, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i38_cooked_pork", 60.0, () -> new ItemStack(Material.COOKED_PORKCHOP, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i39_bread", 70.0, () -> new ItemStack(Material.BREAD, 6 + r.nextInt(10))));
        list.add(new WeightedEntry("i40_arrow", 68.0, () -> new ItemStack(Material.ARROW, 12 + r.nextInt(20))));
        list.add(new WeightedEntry("i41_torch", 70.0, () -> new ItemStack(Material.TORCH, 12 + r.nextInt(20))));
        list.add(new WeightedEntry("i42_coal", 65.0, () -> new ItemStack(Material.COAL, 6 + r.nextInt(12))));
        list.add(new WeightedEntry("i43_copper_ingot", 55.0, () -> new ItemStack(Material.COPPER_INGOT, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i44_lapis", 48.0, () -> new ItemStack(Material.LAPIS_LAZULI, 4 + r.nextInt(8))));
        list.add(new WeightedEntry("i45_redstone", 48.0, () -> new ItemStack(Material.REDSTONE, 5 + r.nextInt(10))));
        list.add(new WeightedEntry("i46_oak_planks", 62.0, () -> new ItemStack(Material.OAK_PLANKS, 12 + r.nextInt(16))));
        list.add(new WeightedEntry("i47_cobblestone", 66.0, () -> new ItemStack(Material.COBBLESTONE, 16 + r.nextInt(24))));
        list.add(new WeightedEntry("i48_water_bucket", 45.0, () -> new ItemStack(Material.WATER_BUCKET, 1)));
        list.add(new WeightedEntry("i49_golden_carrot", 44.0, () -> new ItemStack(Material.GOLDEN_CARROT, 3 + r.nextInt(6))));
        list.add(new WeightedEntry("i50_saddle", 42.0, () -> new ItemStack(Material.SADDLE, 1)));

        return list;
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
