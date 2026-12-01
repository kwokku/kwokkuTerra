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
import java.util.List;
import java.util.Random;

/**
 * Sua triet de loi ruong trong:
 * - Do do vao getSnapshotInventory() truoc khi update(true, false) (tranh viec snapshot trong ghi de len ruong)
 * - Dong thoi ho tro kiem tra & bom do ngay luc nguoi choi mo ruong (InventoryOpenEvent)
 */
public final class LootHelper {

    public enum LootTier {
        OVERWORLD_RUIN,
        VANILLA_CHEST,
        NETHER_RUIN,
        DRAGON_SUPPLY,
        END_RUIN
    }

    private final NamespacedKey filledKey;

    public LootHelper(KwokkuTerraPlugin plugin) {
        this.filledKey = new NamespacedKey(plugin, "loot_filled_v5");
    }

    public boolean populateContainerBlock(Block block, Random random, LootTier tier, boolean keepExisting) {
        if (block == null) return false;
        if (block.getType() != Material.CHEST && block.getType() != Material.TRAPPED_CHEST && block.getType() != Material.BARREL) {
            block.setType(Material.CHEST, false);
        }

        BlockState state = block.getState();
        if (state instanceof Chest chest) {
            // Neu la ruong vanilla co san LootTable va dang cho player mo -> giu nguyen hoac bo sung an toan
            if (chest.getLootTable() != null && keepExisting) {
                return true;
            }
            Inventory snap = chest.getSnapshotInventory();
            int existing = countItems(snap);
            if (keepExisting && existing >= 3) {
                addUniqueToInventory(snap, buildPool(random, LootTier.VANILLA_CHEST), 3 + random.nextInt(2), random);
            } else {
                snap.clear();
                int target = switch (tier) {
                    case DRAGON_SUPPLY -> 13;
                    case END_RUIN, NETHER_RUIN -> 10 + random.nextInt(4);
                    default -> 8 + random.nextInt(4);
                };
                addUniqueToInventory(snap, buildPool(random, tier), target, random);
            }
            if (countItems(snap) == 0) {
                snap.setItem(12, new ItemStack(Material.DIAMOND, 3));
                snap.setItem(14, new ItemStack(Material.GOLDEN_APPLE, 2));
            }
            chest.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
            chest.update(true, false);
            return true;
        } else if (state instanceof Barrel barrel) {
            Inventory snap = barrel.getSnapshotInventory();
            if (countItems(snap) == 0) {
                addUniqueToInventory(snap, buildPool(random, tier), 6 + random.nextInt(4), random);
                barrel.getPersistentDataContainer().set(filledKey, PersistentDataType.BYTE, (byte) 1);
                barrel.update(true, false);
            }
            return true;
        }
        return false;
    }

    /**
     * Goi ngay trong InventoryOpenEvent: neu ruong mo ra ma van trong -> do day do lap tuc!
     */
    public void fillOpenInventoryIfEmpty(Inventory inv, Random random, LootTier tier) {
        if (inv == null) return;
        if (countItems(inv) > 0) return;
        int target = switch (tier) {
            case DRAGON_SUPPLY -> 13;
            case END_RUIN, NETHER_RUIN -> 10 + random.nextInt(4);
            default -> 8 + random.nextInt(4);
        };
        addUniqueToInventory(inv, buildPool(random, tier), target, random);
        if (countItems(inv) == 0) {
            inv.setItem(13, new ItemStack(Material.DIAMOND, 3));
        }
    }

    public int countItems(Inventory inv) {
        int c = 0;
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() != Material.AIR && item.getAmount() > 0) c++;
        }
        return c;
    }

    private void addUniqueToInventory(Inventory inv, List<ItemStack> pool, int count, Random random) {
        if (pool.isEmpty()) return;
        Collections.shuffle(pool, random);

        List<Integer> emptySlots = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack cur = inv.getItem(i);
            if (cur == null || cur.getType() == Material.AIR) emptySlots.add(i);
        }
        Collections.shuffle(emptySlots, random);

        int limit = Math.min(count, Math.min(pool.size(), emptySlots.size()));
        for (int i = 0; i < limit; i++) {
            inv.setItem(emptySlots.get(i), pool.get(i).clone());
        }
    }

    private List<ItemStack> buildPool(Random random, LootTier tier) {
        List<ItemStack> items = new ArrayList<>();
        switch (tier) {
            case DRAGON_SUPPLY -> {
                items.add(enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 4, Enchantment.UNBREAKING, 3));
                items.add(enchanted(Material.BOW, Enchantment.POWER, 4, Enchantment.UNBREAKING, 3));
                items.add(new ItemStack(Material.ARROW, 48 + random.nextInt(17)));
                items.add(new ItemStack(Material.GOLDEN_APPLE, 4 + random.nextInt(4)));
                items.add(new ItemStack(Material.ENDER_PEARL, 8 + random.nextInt(9)));
                items.add(potion(PotionType.SLOW_FALLING));
                items.add(potion(PotionType.STRONG_HEALING));
                items.add(potion(PotionType.STRENGTH));
                items.add(new ItemStack(Material.COOKED_BEEF, 16 + random.nextInt(9)));
                items.add(new ItemStack(Material.COBBLESTONE, 64));
                items.add(new ItemStack(Material.WHITE_BED, 3));
                items.add(enchanted(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                items.add(enchanted(Material.DIAMOND_PICKAXE, Enchantment.EFFICIENCY, 4, Enchantment.UNBREAKING, 3));
                items.add(new ItemStack(Material.WATER_BUCKET, 1));
            }
            case END_RUIN -> {
                items.add(new ItemStack(Material.DIAMOND, 4 + random.nextInt(5)));
                items.add(new ItemStack(Material.NETHERITE_SCRAP, 1 + random.nextInt(2)));
                items.add(new ItemStack(Material.EMERALD, 8 + random.nextInt(9)));
                items.add(new ItemStack(Material.ENDER_PEARL, 8 + random.nextInt(8)));
                items.add(new ItemStack(Material.SHULKER_SHELL, 2 + random.nextInt(3)));
                items.add(new ItemStack(Material.GOLDEN_APPLE, 3 + random.nextInt(3)));
                items.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 10 + random.nextInt(9)));
                items.add(enchanted(Material.DIAMOND_PICKAXE, Enchantment.EFFICIENCY, 4, Enchantment.FORTUNE, 2));
                items.add(enchanted(Material.DIAMOND_BOOTS, Enchantment.FEATHER_FALLING, 4, Enchantment.PROTECTION, 4));
                items.add(enchantedBook(Enchantment.SHARPNESS, 4));
                items.add(potion(PotionType.SLOW_FALLING));
                items.add(new ItemStack(Material.AMETHYST_SHARD, 12 + random.nextInt(12)));
            }
            case NETHER_RUIN -> {
                items.add(new ItemStack(Material.NETHERITE_SCRAP, 2 + random.nextInt(3)));
                items.add(new ItemStack(Material.DIAMOND, 3 + random.nextInt(5)));
                items.add(new ItemStack(Material.GOLD_INGOT, 12 + random.nextInt(12)));
                items.add(new ItemStack(Material.BLAZE_ROD, 4 + random.nextInt(5)));
                items.add(new ItemStack(Material.GOLDEN_APPLE, 3 + random.nextInt(3)));
                items.add(new ItemStack(Material.OBSIDIAN, 8 + random.nextInt(8)));
                items.add(new ItemStack(Material.SPECTRAL_ARROW, 24 + random.nextInt(17)));
                items.add(potion(PotionType.FIRE_RESISTANCE));
                items.add(potion(PotionType.STRONG_HEALING));
                items.add(enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 3, Enchantment.FIRE_ASPECT, 2));
                items.add(enchantedBook(Enchantment.LOOTING, 3));
                items.add(new ItemStack(Material.COOKED_PORKCHOP, 12 + random.nextInt(9)));
            }
            case VANILLA_CHEST -> {
                items.add(new ItemStack(Material.DIAMOND, 2 + random.nextInt(3)));
                items.add(new ItemStack(Material.EMERALD, 4 + random.nextInt(6)));
                items.add(new ItemStack(Material.GOLD_INGOT, 5 + random.nextInt(6)));
                items.add(new ItemStack(Material.GOLDEN_APPLE, 2 + random.nextInt(2)));
                items.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 6 + random.nextInt(7)));
                items.add(enchantedBook(Enchantment.UNBREAKING, 3));
                items.add(enchantedBook(Enchantment.PROTECTION, 3));
            }
            default -> {
                items.add(new ItemStack(Material.IRON_INGOT, 8 + random.nextInt(9)));
                items.add(new ItemStack(Material.GOLD_INGOT, 5 + random.nextInt(7)));
                items.add(new ItemStack(Material.EMERALD, 4 + random.nextInt(7)));
                items.add(new ItemStack(Material.DIAMOND, 2 + random.nextInt(4)));
                items.add(new ItemStack(Material.COOKED_BEEF, 8 + random.nextInt(9)));
                items.add(new ItemStack(Material.GOLDEN_APPLE, 2 + random.nextInt(2)));
                items.add(new ItemStack(Material.TORCH, 24 + random.nextInt(17)));
                items.add(new ItemStack(Material.ARROW, 24 + random.nextInt(17)));
                items.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 6 + random.nextInt(8)));
                items.add(enchanted(Material.IRON_SWORD, Enchantment.SHARPNESS, 3, Enchantment.UNBREAKING, 2));
                items.add(enchanted(Material.DIAMOND_PICKAXE, Enchantment.EFFICIENCY, 3, Enchantment.UNBREAKING, 2));
                items.add(enchantedBook(Enchantment.PROTECTION, 3));
            }
        }
        return items;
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
