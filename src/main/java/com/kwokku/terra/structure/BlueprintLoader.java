package com.kwokku.terra.structure;

import com.kwokku.terra.KwokkuTerraPlugin;
import org.bukkit.Material;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BlueprintLoader {

    public record BlockSpec(Material material, String blockDataString) {
        public static final BlockSpec AIR = new BlockSpec(Material.AIR, null);

        public boolean isAir() {
            return material == null || material == Material.AIR;
        }
    }

    public record Blueprint(String name, int sizeX, int sizeZ, List<BlockSpec[][]> layers) {
    }

    private final KwokkuTerraPlugin plugin;
    private final Map<String, Blueprint> blueprints = new HashMap<>();

    public BlueprintLoader(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        blueprints.clear();
        String[] paths = {
                "structures/ow_watchtower.terra",
                "structures/ow_sunken_chapel.terra",
                "structures/ow_ranger_camp.terra",
                "structures/ow_aqueduct_arch.terra",
                "structures/detail_road_shrine.terra",
                "structures/outpost_watchtower.terra",
                "structures/outpost_tent.terra",
                "structures/outpost_cage.terra",
                "structures/outpost_wagon.terra",
                "structures/outpost_targets.terra",
                "structures/village_well_plaza.terra",
                "structures/village_plains_blacksmith.terra",
                "structures/village_plains_cottage.terra",
                "structures/village_plains_library.terra",
                "structures/village_taiga_lodge.terra",
                "structures/village_savanna_hut.terra",
                "structures/village_cherry_pagoda.terra",
                "structures/village_swamp_stilt_house.terra",
                "structures/village_desert_market.terra",
                "structures/village_snowy_christmas_cabin.terra",
                "structures/village_farm_plot.terra",
                "structures/biome_lush_sanctuary.terra",
                "structures/biome_crimson_altar.terra",
                "structures/ne_obsidian_fort.terra",
                "structures/end_crystal_observatory.terra",
                "structures/ug_mine_vault.terra"
        };
        for (String path : paths) {
            Blueprint bp = parseResource(path);
            if (bp != null) blueprints.put(bp.name(), bp);
        }
    }

    public Blueprint get(String name) {
        return blueprints.get(name);
    }

    public List<Blueprint> getOverworldBlueprints() {
        List<Blueprint> list = new ArrayList<>();
        for (String key : List.of(
                "ow_watchtower", "ow_sunken_chapel", "ow_ranger_camp",
                "detail_road_shrine", "village_cherry_pagoda", "village_swamp_stilt_house",
                "village_plains_library", "village_desert_market", "biome_lush_sanctuary"
        )) {
            Blueprint bp = blueprints.get(key);
            if (bp != null) list.add(bp);
        }
        return list;
    }

    private BlockSpec parseSpec(String rawValue) {
        String val = rawValue.trim();
        int bracket = val.indexOf('[');
        if (bracket > 0 && val.endsWith("]")) {
            String matPart = val.substring(0, bracket).trim();
            String propsPart = val.substring(bracket).trim().toLowerCase(Locale.ROOT);
            Material mat = Material.matchMaterial(matPart.toUpperCase(Locale.ROOT));
            if (mat == null) return null;
            String dataStr = "minecraft:" + mat.getKey().getKey() + propsPart;
            return new BlockSpec(mat, dataStr);
        }
        Material mat = Material.matchMaterial(val.toUpperCase(Locale.ROOT));
        if (mat == null) return null;
        return new BlockSpec(mat, null);
    }

    private Blueprint parseResource(String resourcePath) {
        try (InputStream in = plugin.getResource(resourcePath)) {
            if (in == null) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            Map<Character, BlockSpec> legend = new HashMap<>();
            legend.put('.', BlockSpec.AIR);

            List<List<String>> rawLayers = new ArrayList<>();
            List<String> currentLayer = null;
            boolean readingLegend = false;

            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

                if (trimmed.equalsIgnoreCase("LEGEND:")) {
                    readingLegend = true;
                    currentLayer = null;
                    continue;
                }
                if (trimmed.toUpperCase(Locale.ROOT).startsWith("LAYER ")) {
                    readingLegend = false;
                    currentLayer = new ArrayList<>();
                    rawLayers.add(currentLayer);
                    continue;
                }
                if (readingLegend && trimmed.length() >= 3 && trimmed.charAt(1) == '=') {
                    char sym = trimmed.charAt(0);
                    BlockSpec spec = parseSpec(trimmed.substring(2));
                    if (spec != null) legend.put(sym, spec);
                } else if (currentLayer != null) {
                    currentLayer.add(trimmed.replace(" ", ""));
                }
            }

            if (rawLayers.isEmpty() || rawLayers.get(0).isEmpty()) return null;
            int sizeZ = rawLayers.get(0).size();
            int sizeX = rawLayers.get(0).get(0).length();
            List<BlockSpec[][]> parsedLayers = new ArrayList<>();

            for (List<String> layerRows : rawLayers) {
                BlockSpec[][] grid = new BlockSpec[sizeX][sizeZ];
                for (int z = 0; z < sizeZ; z++) {
                    String row = z < layerRows.size() ? layerRows.get(z) : "";
                    for (int x = 0; x < sizeX; x++) {
                        char ch = x < row.length() ? row.charAt(x) : '.';
                        grid[x][z] = legend.getOrDefault(ch, BlockSpec.AIR);
                    }
                }
                parsedLayers.add(grid);
            }

            String shortName = resourcePath.substring(resourcePath.lastIndexOf('/') + 1).replace(".terra", "");
            return new Blueprint(shortName, sizeX, sizeZ, parsedLayers);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed parsing blueprint " + resourcePath + ": " + e.getMessage());
            return null;
        }
    }
}
