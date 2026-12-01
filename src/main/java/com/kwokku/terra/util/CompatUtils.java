package com.kwokku.terra.util;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.block.Biome;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zero-NMS cross-version compatibility helper supporting Minecraft 1.19.x - 1.21.x - 26.x.
 * Safely resolves Materials, Biomes (enum on 1.19-1.21.3 / Registry interface on 1.21.4+),
 * and Particles without ever crashing on version differences.
 */
public final class CompatUtils {

    private static final Map<String, Material> MATERIAL_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Biome> BIOME_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Particle> PARTICLE_CACHE = new ConcurrentHashMap<>();

    private CompatUtils() {}

    public static Material material(Material fallback, String... candidates) {
        String key = candidates.length > 0 ? candidates[0] : fallback.name();
        return MATERIAL_CACHE.computeIfAbsent(key, k -> {
            for (String name : candidates) {
                Material matched = Material.matchMaterial(name);
                if (matched != null && matched.isBlock()) {
                    return matched;
                }
            }
            return fallback;
        });
    }

    public static Material item(Material fallback, String... candidates) {
        String key = "ITEM_" + (candidates.length > 0 ? candidates[0] : fallback.name());
        return MATERIAL_CACHE.computeIfAbsent(key, k -> {
            for (String name : candidates) {
                Material matched = Material.matchMaterial(name);
                if (matched != null && matched != Material.AIR) {
                    return matched;
                }
            }
            return fallback;
        });
    }

    public static Biome biome(String... minecraftKeys) {
        String cacheKey = String.join(",", minecraftKeys);
        return BIOME_CACHE.computeIfAbsent(cacheKey, k -> {
            for (String raw : minecraftKeys) {
                String lower = raw.toLowerCase().trim();
                try {
                    Biome b = Registry.BIOME.get(NamespacedKey.minecraft(lower));
                    if (b != null) {
                        return b;
                    }
                } catch (Throwable ignored) {
                }
                try {
                    Field f = Biome.class.getField(lower.toUpperCase());
                    Object val = f.get(null);
                    if (val instanceof Biome) {
                        return (Biome) val;
                    }
                } catch (Throwable ignored) {
                }
            }
            Biome plains = Registry.BIOME.get(NamespacedKey.minecraft("plains"));
            return plains != null ? plains : Biome.PLAINS;
        });
    }

    public static Particle particle(String... names) {
        String cacheKey = String.join(",", names);
        return PARTICLE_CACHE.computeIfAbsent(cacheKey, k -> {
            for (String name : names) {
                try {
                    Field f = Particle.class.getField(name.toUpperCase());
                    Object val = f.get(null);
                    if (val instanceof Particle) {
                        return (Particle) val;
                    }
                } catch (Throwable ignored) {
                }
            }
            return Particle.END_ROD;
        });
    }

    public static Material cherryLeaves() {
        return material(Material.AZALEA_LEAVES, "CHERRY_LEAVES", "FLOWERING_AZALEA_LEAVES");
    }

    public static Material cherryLog() {
        return material(Material.DARK_OAK_LOG, "CHERRY_LOG", "STRIPPED_MANGROVE_LOG");
    }

    public static Material cherryPlanks() {
        return material(Material.BIRCH_PLANKS, "CHERRY_PLANKS", "MANGROVE_PLANKS");
    }

    public static Material pinkPetals() {
        return material(Material.ALLIUM, "PINK_PETALS", "ALLIUM");
    }

    public static Material paleOakLog() {
        return material(Material.STRIPPED_BIRCH_LOG, "PALE_OAK_LOG", "BASALT");
    }

    public static Material paleMoss() {
        return material(Material.MOSS_BLOCK, "PALE_MOSS_BLOCK", "MOSS_BLOCK");
    }

    public static Material tuffBricks() {
        return material(Material.POLISHED_DEEPSLATE, "TUFF_BRICKS", "DEEPSLATE_BRICKS");
    }

    public static Material chiseledTuff() {
        return material(Material.CHISELED_DEEPSLATE, "CHISELED_TUFF_BRICKS", "CHISELED_TUFF", "CHISELED_DEEPSLATE");
    }

    public static Material copperBulb() {
        return material(Material.SHROOMLIGHT, "COPPER_BULB", "GLOWSTONE");
    }

    public static Material shortGrass() {
        return material(Material.FERN, "SHORT_GRASS", "GRASS");
    }
}
