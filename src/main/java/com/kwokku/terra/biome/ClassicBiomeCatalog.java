package com.kwokku.terra.biome;

import org.bukkit.block.Biome;

/**
 * Gop cac sinh canh dac trung tu 1.0.0 (Misty Highlands, Emerald Canopy,
 * Golden Steppe, Luminous Coral Reef, Shadow Void) vao he thong v5.2.1.
 */
public final class ClassicBiomeCatalog {

    public String describeExoticTag(Biome biome, double temp, double humid, double height) {
        if (biome == Biome.WARM_OCEAN || biome == Biome.OCEAN) {
            return "Luminous Coral Sea (1.0.0 + 5.2.1)";
        }
        if (biome == Biome.DEEP_OCEAN) {
            return "Abyssal Biolume Trench (5.2.1)";
        }
        if (biome == Biome.FOREST || biome == Biome.DARK_FOREST) {
            return humid > 0.25 ? "Emerald Ancient Grove (1.0.0)" : "Dense Fractal Forest (5.2.1)";
        }
        if (biome == Biome.JUNGLE) {
            return "Primeval Canopy Jungle (1.0.0)";
        }
        if (biome == Biome.SAVANNA) {
            return "Golden Acacia Steppe (1.0.0)";
        }
        if (biome == Biome.MEADOW || biome == Biome.JAGGED_PEAKS || biome == Biome.STONY_PEAKS) {
            return height > 110 ? "Misty Sky Highlands (1.0.0)" : "Alpine Ridge";
        }
        if (biome == Biome.TAIGA || biome == Biome.SNOWY_TAIGA) {
            return temp < -0.2 ? "Glacial Pine Fjord (1.0.0)" : "Deep Timber Taiga";
        }
        if (biome == Biome.THE_END || biome == Biome.END_HIGHLANDS) {
            return "BetterEnd Crystal Sanctum";
        }
        return "Earth Realm (" + biome.name() + ")";
    }
}
