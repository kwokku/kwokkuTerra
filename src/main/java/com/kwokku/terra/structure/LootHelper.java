package com.kwokku.terra.structure;

import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

public final class LootHelper {

    public enum Tier {
        SURFACE_RUIN,
        SKY_MONOLITH,
        DEEP_VAULT,
        END_SANCTUM,
        NETHER_CITADEL,
        ASTRAL_OBSERVATORY
    }

    private LootHelper() {}

    public static void placeChest(LimitedRegion region, int x, int y, int z, Random random, Tier tier) {
        if (!region.isInRegion(x, y, z)) return;
        region.setType(x, y, z, Material.CHEST);
        try {
            BlockState state = region.getBlockState(x, y, z);
            if (state instanceof Chest chest) {
                Inventory inv = chest.getBlockInventory();
                fillInventory(inv, random, tier);
                chest.update(true, false);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void placeSpawner(LimitedRegion region, int x, int y, int z, EntityType type) {
        if (!region.isInRegion(x, y, z)) return;
        region.setType(x, y, z, Material.SPAWNER);
        try {
            BlockState state = region.getBlockState(x, y, z);
            if (state instanceof CreatureSpawner spawner) {
                spawner.setSpawnedType(type);
                spawner.update(true, false);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void fillInventory(Inventory inv, Random r, Tier tier) {
        int rolls = 4 + r.nextInt(5);
        for (int i = 0; i < rolls; i++) {
            int slot = r.nextInt(inv.getSize());
            ItemStack item = rollItem(r, tier);
            if (item != null) {
                inv.setItem(slot, item);
            }
        }
    }

    private static ItemStack rollItem(Random r, Tier tier) {
        int p = r.nextInt(100);
        return switch (tier) {
            case SURFACE_RUIN -> {
                if (p < 18) yield new ItemStack(Material.IRON_INGOT, 2 + r.nextInt(5));
                if (p < 32) yield new ItemStack(Material.GOLD_INGOT, 1 + r.nextInt(4));
                if (p < 44) yield new ItemStack(Material.EMERALD, 1 + r.nextInt(4));
                if (p < 58) yield new ItemStack(Material.BREAD, 3 + r.nextInt(6));
                if (p < 70) yield new ItemStack(Material.COAL, 4 + r.nextInt(8));
                if (p < 82) yield new ItemStack(Material.AMETHYST_SHARD, 2 + r.nextInt(5));
                if (p < 92) yield new ItemStack(Material.EXPERIENCE_BOTTLE, 2 + r.nextInt(4));
                yield new ItemStack(Material.DIAMOND, 1 + r.nextInt(2));
            }
            case SKY_MONOLITH -> {
                if (p < 20) yield new ItemStack(Material.DIAMOND, 1 + r.nextInt(3));
                if (p < 38) yield new ItemStack(Material.EMERALD, 3 + r.nextInt(6));
                if (p < 54) yield new ItemStack(Material.ENDER_PEARL, 2 + r.nextInt(4));
                if (p < 70) yield new ItemStack(Material.GOLDEN_APPLE, 1 + r.nextInt(2));
                if (p < 85) yield new ItemStack(Material.EXPERIENCE_BOTTLE, 4 + r.nextInt(6));
                yield new ItemStack(Material.PHANTOM_MEMBRANE, 2 + r.nextInt(4));
            }
            case DEEP_VAULT -> {
                if (p < 22) yield new ItemStack(Material.DIAMOND, 2 + r.nextInt(3));
                if (p < 42) yield new ItemStack(Material.IRON_INGOT, 5 + r.nextInt(8));
                if (p < 60) yield new ItemStack(Material.LAPIS_LAZULI, 6 + r.nextInt(10));
                if (p < 75) yield new ItemStack(Material.REDSTONE, 8 + r.nextInt(12));
                if (p < 88) yield new ItemStack(Material.GOLDEN_APPLE, 1 + r.nextInt(2));
                yield new ItemStack(Material.NAME_TAG, 1);
            }
            case END_SANCTUM -> {
                if (p < 30) yield new ItemStack(Material.ENDER_PEARL, 2 + r.nextInt(5));
                if (p < 55) yield new ItemStack(Material.BLAZE_POWDER, 1 + r.nextInt(4));
                if (p < 75) yield new ItemStack(Material.DIAMOND, 2 + r.nextInt(4));
                if (p < 90) yield new ItemStack(Material.GOLDEN_APPLE, 2);
                yield new ItemStack(Material.OBSIDIAN, 6 + r.nextInt(6));
            }
            case NETHER_CITADEL -> {
                if (p < 22) yield new ItemStack(Material.BLAZE_ROD, 1 + r.nextInt(3));
                if (p < 44) yield new ItemStack(Material.NETHER_WART, 4 + r.nextInt(8));
                if (p < 64) yield new ItemStack(Material.GOLD_INGOT, 4 + r.nextInt(8));
                if (p < 80) yield new ItemStack(Material.QUARTZ, 6 + r.nextInt(10));
                if (p < 93) yield new ItemStack(Material.OBSIDIAN, 4 + r.nextInt(5));
                yield new ItemStack(Material.NETHERITE_SCRAP, 1);
            }
            case ASTRAL_OBSERVATORY -> {
                if (p < 25) yield new ItemStack(Material.DIAMOND, 3 + r.nextInt(5));
                if (p < 45) yield new ItemStack(Material.SHULKER_SHELL, 1 + r.nextInt(2));
                if (p < 65) yield new ItemStack(Material.ENDER_PEARL, 4 + r.nextInt(6));
                if (p < 82) yield new ItemStack(Material.EXPERIENCE_BOTTLE, 6 + r.nextInt(8));
                if (p < 94) yield new ItemStack(Material.GOLDEN_APPLE, 2 + r.nextInt(2));
                yield new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1);
            }
        };
    }
}
