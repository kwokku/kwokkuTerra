package com.kwokku.terra.util;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Biome;
import org.bukkit.entity.LivingEntity;

import java.util.Locale;

public final class CompatUtils {

    private CompatUtils() {
    }

    public static String biomeKey(Biome biome) {
        return biome.getKey().getKey().toUpperCase(Locale.ROOT);
    }

    public static Attribute resolveAttribute(String modernKey, String legacyKey) {
        Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(modernKey));
        if (attr != null) {
            return attr;
        }
        return Registry.ATTRIBUTE.get(NamespacedKey.minecraft(legacyKey));
    }

    public static void setAttribute(LivingEntity entity, String modernKey, String legacyKey, double value) {
        Attribute attr = resolveAttribute(modernKey, legacyKey);
        if (attr == null) return;
        AttributeInstance inst = entity.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(value);
        }
    }

    public static void scaleAttribute(LivingEntity entity, String modernKey, String legacyKey, double multiplier) {
        Attribute attr = resolveAttribute(modernKey, legacyKey);
        if (attr == null) return;
        AttributeInstance inst = entity.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(inst.getBaseValue() * multiplier);
        }
    }

    public static double getAttributeValue(LivingEntity entity, String modernKey, String legacyKey, double fallback) {
        Attribute attr = resolveAttribute(modernKey, legacyKey);
        if (attr == null) return fallback;
        AttributeInstance inst = entity.getAttribute(attr);
        return inst != null ? inst.getValue() : fallback;
    }
}
