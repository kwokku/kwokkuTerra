package com.kwokku.terra.biome;

import com.kwokku.terra.util.CompatUtils;
import org.bukkit.block.Biome;

public final class ClassicBiomeCatalog {

    public String describeExoticTag(Biome biome, double temp, double humid, double height) {
        String key = CompatUtils.biomeKey(biome);
        if (key.contains("WARM_OCEAN") || key.equals("OCEAN")) {
            return "Luminous Coral Sea (5.6.9)";
        }
        if (key.contains("DEEP_OCEAN")) {
            return "Abyssal Biolume Trench (5.6.9)";
        }
        if (key.contains("BEACH")) {
            return "Tropical Palm Shoreline (5.6.9)";
        }
        if (key.contains("FROZEN_PEAKS") || key.contains("JAGGED_PEAKS") || key.contains("STONY_PEAKS")) {
            return "Alpine Sky Spire (5.6.9)";
        }
        if (key.contains("GROVE") || key.contains("SNOWY_SLOPES") || key.contains("MEADOW")) {
            return height > 125 ? "Misty Alpine Highlands (5.6.9)" : "Highland Terrace";
        }
        if (key.contains("FOREST")) {
            return humid > 0.25 ? "Emerald Ancient Grove" : "Dense Fractal Forest";
        }
        if (key.contains("JUNGLE")) {
            return "Primeval Canopy Jungle";
        }
        if (key.contains("SAVANNA")) {
            return "Golden Acacia Steppe";
        }
        if (key.contains("SNOWY")) {
            return "Winter Solstice Pine Realm";
        }
        if (key.contains("TAIGA")) {
            return temp < -0.2 ? "Glacial Pine Fjord" : "Deep Timber Taiga";
        }
        if (key.contains("END")) {
            return "BetterEnd Crystal Sanctum";
        }
        return "Earth Realm (" + key + ")";
    }
}
