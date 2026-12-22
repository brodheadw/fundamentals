package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.registry.OreBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * How much denser than the country rock a block is, in kg/m³, for the gravimeter. Ordinary rock is the reference, the Bouguer
 * density of 2,670 kg/m³, and counts nothing. An ore block is its mineral in rock in the share the spectrometer gives its face, at
 * the mineral's real density, thinning to the edge and trace of a deposit as the ore does; a storage block is its metal.
 */
public final class Densities {

    public static final double COUNTRY = 2670;
    private static final double SHARE = 0.25;

    /** Mineral densities in g/cm³, from Mindat and the Handbook of Mineralogy. */
    private static final Map<String, Double> MINERALS = Map.ofEntries(
            Map.entry("argentite", 7.2), Map.entry("azurite", 3.8), Map.entry("bastnasite", 4.95), Map.entry("bauxite", 2.5),
            Map.entry("bertrandite", 2.6), Map.entry("beryl", 2.76), Map.entry("bismuthinite", 6.8), Map.entry("borax", 1.71),
            Map.entry("bornite", 5.08), Map.entry("braggite", 10.0), Map.entry("cassiterite", 6.95), Map.entry("chalcocite", 5.65),
            Map.entry("chalcopyrite", 4.19), Map.entry("chromite", 4.79), Map.entry("cinnabar", 8.1), Map.entry("cobaltite", 6.33),
            Map.entry("columbite", 6.5), Map.entry("cooperite", 9.5), Map.entry("covellite", 4.68), Map.entry("cuprite", 6.14),
            Map.entry("emery", 3.9), Map.entry("euxenite", 5.0), Map.entry("fluorite", 3.18), Map.entry("galena", 7.58),
            Map.entry("garnet", 3.9), Map.entry("goethite", 4.27), Map.entry("graphite", 2.16), Map.entry("halite", 2.17),
            Map.entry("hematite", 5.26), Map.entry("hemimorphite", 3.45), Map.entry("ilmenite", 4.72), Map.entry("ion_adsorption_clay", 2.6),
            Map.entry("lepidolite", 2.84), Map.entry("loparite", 4.75), Map.entry("magnetite", 5.18), Map.entry("malachite", 4.0), Map.entry("molybdenite", 4.73),
            Map.entry("monazite", 5.15), Map.entry("native_bismuth", 9.75), Map.entry("native_copper", 8.94), Map.entry("native_gold", 17.5),
            Map.entry("native_silver", 10.5), Map.entry("native_sulfur", 2.07), Map.entry("nickel_laterite", 2.4), Map.entry("pentlandite", 4.8),
            Map.entry("pyrite", 5.01), Map.entry("pyrochlore", 4.3), Map.entry("pyrolusite", 5.06), Map.entry("ruby", 4.0),
            Map.entry("rutile", 4.25), Map.entry("sapphire", 4.0), Map.entry("scheelite", 6.1), Map.entry("siderite", 3.96),
            Map.entry("smithsonite", 4.45), Map.entry("sperrylite", 10.6), Map.entry("sphalerite", 4.05), Map.entry("spodumene", 3.15),
            Map.entry("stibnite", 4.63), Map.entry("sylvite", 1.99), Map.entry("tenorite", 6.5), Map.entry("thortveitite", 3.6),
            Map.entry("topaz", 3.55), Map.entry("tourmaline", 3.1), Map.entry("trona", 2.14), Map.entry("uraninite", 8.7),
            Map.entry("wolframite", 7.3), Map.entry("xenotime", 4.75), Map.entry("zircon", 4.65));

    /** Metal densities in g/cm³, by the storage-block tag a metal's block carries. */
    private static final Map<String, Double> METALS = Map.ofEntries(
            Map.entry("iron", 7.87), Map.entry("steel", 7.85), Map.entry("copper", 8.96), Map.entry("gold", 19.3), Map.entry("lead", 11.34),
            Map.entry("silver", 10.49), Map.entry("tin", 7.29), Map.entry("zinc", 7.14), Map.entry("nickel", 8.9), Map.entry("tungsten", 19.25),
            Map.entry("platinum", 21.45), Map.entry("uranium", 19.1), Map.entry("brass", 8.5), Map.entry("bronze", 8.8),
            Map.entry("aluminum", 2.70), Map.entry("aluminium", 2.70), Map.entry("titanium", 4.51), Map.entry("osmium", 22.59),
            Map.entry("iridium", 22.56), Map.entry("cobalt", 8.9), Map.entry("chromium", 7.19), Map.entry("molybdenum", 10.28),
            Map.entry("bismuth", 9.78), Map.entry("antimony", 6.69), Map.entry("netherite", 10.0));

    /** Vanilla's ores that are one of our minerals. */
    private static final Map<String, String> VANILLA = Map.of("copper_ore", "native_copper", "deepslate_copper_ore", "native_copper",
            "gold_ore", "native_gold", "deepslate_gold_ore", "native_gold");

    private static final Map<Block, Double> CONTRAST = new IdentityHashMap<>();

    private Densities() {}

    /** The block's density above the country rock's, in kg/m³; zero for rock, air, water and whatever else is not dense. */
    public static double contrast(BlockState state) {
        double contrast = CONTRAST.computeIfAbsent(state.getBlock(), Densities::of);
        if (contrast == 0 || !state.hasProperty(OreBlock.GRADE)) return contrast;
        return contrast * switch (state.getValue(OreBlock.GRADE)) { case CORE -> 1.0; case EDGE -> 0.5; case TRACE -> 0.1; };
    }

    private static double of(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String path = id.getPath();
        String mineral = id.getNamespace().equals("minecraft") ? VANILLA.get(path)
                : id.getNamespace().equals("fundamentals") && path.endsWith("_ore") ? path.substring(0, path.length() - 4) : null;
        if (mineral != null && MINERALS.containsKey(mineral)) {
            Assay assay = Assay.of(new ItemStack(block));
            double share = assay == null ? SHARE : assay.mineral().orElse(SHARE);
            return Math.max(0, share * MINERALS.get(mineral) * 1000 + (1 - share) * COUNTRY - COUNTRY);
        }
        for (Map.Entry<String, Double> metal : METALS.entrySet()) {
            if (block.defaultBlockState().is(TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "storage_blocks/" + metal.getKey())))) {
                return Math.max(0, metal.getValue() * 1000 - COUNTRY);
            }
        }
        return 0;
    }
}
