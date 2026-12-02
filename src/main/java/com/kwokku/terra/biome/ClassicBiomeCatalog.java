package com.kwokku.terra.biome;

import com.kwokku.terra.util.CompatUtils;
import org.bukkit.block.Biome;

public final class ClassicBiomeCatalog {

    public String describeExoticTag(Biome biome, double temp, double humid, double height) {
        String key = CompatUtils.biomeKey(biome);
        if (key.contains("WARM_OCEAN") || key.equals("OCEAN")) {
            return "Luminous Coral Sea (1.0.0 + 5.6.0)";
        }
        if (key.contains("DEEP_OCEAN")) {
            return "Abyssal Biolume Trench (5.6.0)";
        }
        if (key.contains("FOREST")) {
            return humid > 0.25 ? "Emerald Ancient Grove (1.0.0)" : "Dense Fractal Forest (5.6.0)";
        }
        if (key.contains("JUNGLE")) {
            return "Primeval Canopy Jungle (1.0.0)";
        }
        if (key.contains("SAVANNA")) {
            return "Golden Acacia Steppe (1.0.0)";
        }
        if (key.contains("SNOWY")) {
            return "Boreal Snow Spruce Realm (5.6.0)";
        }
        if (key.contains("MEADOW") || key.contains("PEAKS")) {
            return height > 110 ? "Misty Sky Highlands (1.0.0)" : "Alpine Ridge";
        }
        if (key.contains("TAIGA")) {
            return temp < -0.2 ? "Glacial Pine Fjord (1.0.0)" : "Deep Timber Taiga";
        }
        if (key.contains("END")) {
            return "BetterEnd Crystal Sanctum";
        }
        return "Earth Realm (" + key + ")";
    }
}
