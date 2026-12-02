package com.kwokku.terra.biome;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.block.Biome;

import java.util.Locale;

public enum CustomBiome {
    // === OVERWORLD (10 Exotic Biomes) ===
    AETHER_SPIRES(
            DimensionType.OVERWORLD,
            "&b&lAether Spires",
            "&b&lĐỉnh Đá Mây Trời",
            "Towering moss-capped stone pillars suspended above misty emerald waters.",
            "Những cột núi đá dựng đứng phủ rêu vươn lên từ mặt hồ mù sương.",
            new String[]{"meadow", "jungle"},
            Material.MOSS_BLOCK, Material.STONE, Material.DEEPSLATE,
            new String[]{"END_ROD", "GLOW"},
            "ambient.crimson_forest.mood",
            66, 78
    ),
    ASHEN_CALDERA(
            DimensionType.OVERWORLD,
            "&8&lAshen Caldera",
            "&8&lHõm Chảo Tro Tàn",
            "Volcanic basalt craters veiled in thick grey mist, glowing embers, and falling ash.",
            "Hõm núi lửa bazan ngập khói tro xám, mạch dung nham rực đỏ và bụi tro bay.",
            new String[]{"basalt_deltas", "stony_peaks"},
            Material.BASALT, Material.BLACKSTONE, Material.OBSIDIAN,
            new String[]{"WHITE_ASH", "ASH", "FLAME"},
            "ambient.basalt_deltas.mood",
            68, 52
    ),
    LUMINOUS_CRYSTALWOOD(
            DimensionType.OVERWORLD,
            "&3&lLuminous Crystalwood",
            "&3&lRừng Pha Lê Phát Sáng",
            "Bioluminescent amethyst spires and teal spirit trees drifting in glowing cyan spores.",
            "Khu rừng tinh thể thạch anh tím phát sáng giữa màn sương xanh và bào tử ma thuật.",
            new String[]{"warped_forest", "dark_forest"},
            Material.GRASS_BLOCK, Material.DEEPSLATE, Material.TUFF,
            new String[]{"WARPED_SPORE", "GLOW"},
            "ambient.warped_forest.mood",
            68, 34
    ),
    CRIMSON_CANYONLANDS(
            DimensionType.OVERWORLD,
            "&6&lCrimson Canyonlands",
            "&6&lHẻm Núi Đỏ Rực",
            "Multi-tiered terracotta gorges, natural stone arches, and crimson desert monoliths.",
            "Hẻm núi đất nung phân tầng hùng vĩ với những vòm cầu đá đỏ tự nhiên.",
            new String[]{"eroded_badlands", "badlands"},
            Material.RED_SAND, Material.TERRACOTTA, Material.RED_SANDSTONE,
            new String[]{"ASH", "FLAME"},
            "ambient.nether_wastes.mood",
            78, 58
    ),
    SAKURA_HIGHLANDS(
            DimensionType.OVERWORLD,
            "&d&lSakura Floating Highlands",
            "&d&lCao Nguyên Hoa Anh Đào",
            "Terraced blossom plateaus with giant curved sakura trees and drifting pink petals.",
            "Cao nguyên bậc thang rực sắc hoa anh đào với thác nước và đảo đá lơ lửng.",
            new String[]{"cherry_grove", "flower_forest", "meadow"},
            Material.GRASS_BLOCK, Material.DIRT, Material.CALCITE,
            new String[]{"CHERRY_LEAVES", "END_ROD"},
            "block.amethyst_block.chime",
            76, 46
    ),
    FROSTSPIRE_GLACIER(
            DimensionType.OVERWORLD,
            "&f&lFrostspire Glacier",
            "&f&lBăng Đỉnh Vĩnh Cửu",
            "Razor-sharp blue-ice needles erupting from glacial basins beneath swirling snow.",
            "Những mũi băng xanh sắc nhọn vươn lên giữa lòng chảo tuyết trắng vĩnh cửu.",
            new String[]{"ice_spikes", "frozen_peaks"},
            Material.SNOW_BLOCK, Material.PACKED_ICE, Material.BLUE_ICE,
            new String[]{"SNOWFLAKE", "END_ROD"},
            "weather.rain.above",
            72, 66
    ),
    SALTFLAT_MIRAGE(
            DimensionType.OVERWORLD,
            "&e&lSaltflat Mirage",
            "&e&lSa Mạc Muối Ảo Ảnh",
            "Blinding white calcite salt flats broken by turquoise brine pools and bleached ribs.",
            "Cánh đồng muối trắng xóa điểm xuyết hồ khoáng xanh ngọc và khung đá cổ đại.",
            new String[]{"desert"},
            Material.CALCITE, Material.SMOOTH_QUARTZ, Material.SANDSTONE,
            new String[]{"WHITE_ASH", "END_ROD"},
            "block.amethyst_cluster.hit",
            64, 18
    ),
    WHISPERING_MIRE(
            DimensionType.OVERWORLD,
            "&2&lWhispering Mire",
            "&2&lĐầm Lầy Thì Thầm",
            "Dark misty waters crowned with colossal arched root-trees and dancing fireflies.",
            "Đầm lầy nước sẫm huyền bí với đại thụ rễ cong và đàn đom đóm phát sáng.",
            new String[]{"mangrove_swamp", "swamp"},
            Material.MUD, Material.CLAY, Material.MOSS_BLOCK,
            new String[]{"SPORE_BLOSSOM_AIR", "GLOW"},
            "ambient.crimson_forest.additions",
            60, 22
    ),
    EMERALD_KARST(
            DimensionType.OVERWORLD,
            "&a&lEmerald Karst Valley",
            "&a&lThung Lũng Karst Lục Bảo",
            "Sculpted limestone domes rising over serene emerald rivers and lush buildable terraces.",
            "Những ngọn núi đá vôi tròn phủ cây xanh vươn lên giữa dòng sông ngọc bích.",
            new String[]{"lush_caves", "meadow"},
            Material.GRASS_BLOCK, Material.MOSS_BLOCK, Material.CALCITE,
            new String[]{"SPORE_BLOSSOM_AIR", "END_ROD"},
            "block.azalea.step",
            65, 52
    ),
    OBSIDIAN_RIFT(
            DimensionType.OVERWORLD,
            "&5&lObsidian Rift",
            "&5&lVết Nứt Hắc Diện",
            "A shattered tectonic scar pulsing with crying obsidian shards and haunting soul fire.",
            "Vết nứt địa chất u tối rực sáng tinh thể hắc diện thạch và ngọn lửa linh hồn.",
            new String[]{"soul_sand_valley", "deep_dark"},
            Material.DEEPSLATE, Material.OBSIDIAN, Material.SCULK,
            new String[]{"SOUL_FIRE_FLAME", "PORTAL"},
            "ambient.soul_sand_valley.mood",
            63, 48
    ),

    // === NETHER (4 Biomes) ===
    OBSIDIAN_SPIRE_SEA(
            DimensionType.NETHER,
            "&8&lObsidian Spire Sea",
            "&8&lBiển Cột Hắc Diện",
            "Blackstone needles and shattered basalt arches towering above molten lava seas.",
            "Những cột đá đen và vòm bazan vỡ vươn cao trên biển dung nham cuộn trào.",
            new String[]{"basalt_deltas"},
            Material.BLACKSTONE, Material.BASALT, Material.OBSIDIAN,
            new String[]{"WHITE_ASH", "LAVA"},
            "ambient.basalt_deltas.mood",
            48, 36
    ),
    SANGUINE_CANOPY(
            DimensionType.NETHER,
            "&c&lSanguine Fungal Canopy",
            "&c&lRừng Nấm Huyết Hồng",
            "Terraced crimson cliffs draped in colossal luminous umbrella fungi and glowing vines.",
            "Vách đá đỏ thẫm tầng lớp phủ kín nấm tán khổng lồ phát sáng rực rỡ.",
            new String[]{"crimson_forest"},
            Material.CRIMSON_NYLIUM, Material.NETHERRACK, Material.NETHER_WART_BLOCK,
            new String[]{"CRIMSON_SPORE", "FLAME"},
            "ambient.crimson_forest.mood",
            56, 30
    ),
    SOULGLASS_EXPANSE(
            DimensionType.NETHER,
            "&b&lSoulglass Expanse",
            "&b&lThung Lũng Hồn Thạch",
            "Ghostly blue-lit canyons bristling with quartz crystal clusters and ancient titan ribs.",
            "Hẻm núi xanh ma mị phủ tinh thể thạch anh và xương hóa thạch khổng lồ.",
            new String[]{"soul_sand_valley"},
            Material.SOUL_SOIL, Material.SOUL_SAND, Material.BASALT,
            new String[]{"SOUL_FIRE_FLAME", "ASH"},
            "ambient.soul_sand_valley.mood",
            50, 26
    ),
    CINDER_FORGE(
            DimensionType.NETHER,
            "&6&lCinder Forge Terraces",
            "&6&lBậc Thềm Lò Dung Nham",
            "Gilded magma terraces pouring firefalls into glowing subterranean cauldrons.",
            "Địa hình bậc thang đá mạ vàng với những thác dung nham đổ xuống vực sâu.",
            new String[]{"nether_wastes"},
            Material.NETHERRACK, Material.MAGMA_BLOCK, Material.BLACKSTONE,
            new String[]{"FLAME", "LAVA"},
            "ambient.nether_wastes.mood",
            54, 34
    ),

    // === THE END (4 Biomes) ===
    STARLIGHT_ARCHIPELAGO(
            DimensionType.END,
            "&d&lStarlight Archipelago",
            "&d&lQuần Đảo Ánh Sao",
            "Curved floating islands with crystal tails drifting beneath cosmic stardust rings.",
            "Quần đảo nổi uốn cong với đuôi pha lê lơ lửng giữa màn bụi sao lung linh.",
            new String[]{"end_highlands"},
            Material.END_STONE, Material.END_STONE_BRICKS, Material.AMETHYST_BLOCK,
            new String[]{"END_ROD", "PORTAL"},
            "block.amethyst_block.chime",
            72, 24
    ),
    CHORUS_NEBULA(
            DimensionType.END,
            "&5&lChorus Nebula Forest",
            "&5&lRừng Tinh Vân Chorus",
            "Glowing violet groves of giant chorus trees across layered astral plateaus.",
            "Rừng cây tinh vân tím rực sáng trên những cao nguyên đá End phân tầng.",
            new String[]{"end_midlands"},
            Material.END_STONE, Material.PURPUR_BLOCK, Material.MAGENTA_TERRACOTTA,
            new String[]{"PORTAL", "WARPED_SPORE"},
            "ambient.warped_forest.additions",
            68, 20
    ),
    VOID_GLASS_SPIRES(
            DimensionType.END,
            "&3&lVoid Glass Spires",
            "&3&lMũi Tinh Thể Hư Không",
            "Inverted obsidian shards and floating prismarine cores hovering above the abyss.",
            "Những mảnh hắc diện thạch đảo ngược chứa lõi phát sáng lơ lửng trên hư không.",
            new String[]{"small_end_islands"},
            Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Material.PRISMARINE,
            new String[]{"SOUL_FIRE_FLAME", "END_ROD"},
            "ambient.soul_sand_valley.additions",
            82, 32
    ),
    ASTRAL_RUINS_SHELF(
            DimensionType.END,
            "&f&lAstral Ruins Shelf",
            "&f&lThềm Phế Tích Tinh Tú",
            "Ancient quartz-trimmed floating terraces echoing with forgotten cosmic architecture.",
            "Thềm đá thạch anh cổ đại lơ lửng lưu giữ dấu tích kiến trúc tinh tú.",
            new String[]{"end_barrens", "end_highlands"},
            Material.END_STONE_BRICKS, Material.QUARTZ_BLOCK, Material.PURPUR_PILLAR,
            new String[]{"END_ROD", "WHITE_ASH"},
            "block.beacon.ambient",
            75, 18
    );

    public enum DimensionType {
        OVERWORLD,
        NETHER,
        END
    }

    private final DimensionType dimension;
    private final String nameEn;
    private final String nameVi;
    private final String descEn;
    private final String descVi;
    private final String[] vanillaBiomeKeys;
    private final Material topBlock;
    private final Material subBlock;
    private final Material accentBlock;
    private final String[] particleKeys;
    private final String ambientSoundKey;
    private final int baseHeight;
    private final int heightVariation;

    CustomBiome(DimensionType dimension, String nameEn, String nameVi, String descEn, String descVi,
                String[] vanillaBiomeKeys, Material topBlock, Material subBlock, Material accentBlock,
                String[] particleKeys, String ambientSoundKey, int baseHeight, int heightVariation) {
        this.dimension = dimension;
        this.nameEn = nameEn;
        this.nameVi = nameVi;
        this.descEn = descEn;
        this.descVi = descVi;
        this.vanillaBiomeKeys = vanillaBiomeKeys;
        this.topBlock = topBlock;
        this.subBlock = subBlock;
        this.accentBlock = accentBlock;
        this.particleKeys = particleKeys;
        this.ambientSoundKey = ambientSoundKey;
        this.baseHeight = baseHeight;
        this.heightVariation = heightVariation;
    }

    public DimensionType getDimension() { return dimension; }

    public String getDisplayName(boolean vi) {
        return ChatColor.translateAlternateColorCodes('&', vi ? nameVi : nameEn);
    }

    public String getDescription(boolean vi) {
        return vi ? descVi : descEn;
    }

    public Biome getVanillaBiome() {
        for (String key : vanillaBiomeKeys) {
            Biome b = Registry.BIOME.get(NamespacedKey.minecraft(key));
            if (b != null) return b;
        }
        return switch (dimension) {
            case NETHER -> Biome.NETHER_WASTES;
            case END -> Biome.END_HIGHLANDS;
            default -> Biome.PLAINS;
        };
    }

    public Material getTopBlock() { return topBlock; }
    public Material getSubBlock() { return subBlock; }
    public Material getAccentBlock() { return accentBlock; }
    public String getAmbientSoundKey() { return ambientSoundKey; }
    public int getBaseHeight() { return baseHeight; }
    public int getHeightVariation() { return heightVariation; }

    public Particle getParticle() {
        for (String key : particleKeys) {
            try {
                return Particle.valueOf(key);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Particle.END_ROD;
    }

    public static CustomBiome matchById(String input) {
        if (input == null || input.isBlank()) return null;
        String norm = input.trim().toUpperCase(Locale.ROOT).replace("-", "_").replace(" ", "_");
        for (CustomBiome b : values()) {
            if (b.name().equals(norm)) return b;
        }
        for (CustomBiome b : values()) {
            if (b.name().contains(norm)) return b;
        }
        return null;
    }
}
