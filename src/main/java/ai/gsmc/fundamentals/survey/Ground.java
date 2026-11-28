package ai.gsmc.fundamentals.survey;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.Tags;

import java.util.Set;

/**
 * What the subsurface instruments take the ground to be: each block's class in a {@link SurveyRecord}, its density for the muon
 * telescope, and its seismic impedance for the seismograph. Rock is natural ground; whatever else is solid underground, planks,
 * bricks, cobblestone, metal, was put there by someone.
 */
public final class Ground {

    public static final byte UNKNOWN = 0, VOID = 1, ROCK = 2, ORE = 3, WATER = 4, LAVA = 5, OIL = 6, STRUCTURE = 7;
    /** Ore bodies by how much denser than the country rock they are, in kg/m³: disseminated, massive, native metal. */
    public static final String[] BANDS = {"disseminated", "massive", "metal"};
    private static final double ORE_MIN = 150;
    private static final ResourceLocation OIL_DEPOSIT = ResourceLocation.fromNamespaceAndPath("tfmg", "oil_deposit");
    private static final Set<Block> NATURAL = Set.of(Blocks.BEDROCK, Blocks.CLAY, Blocks.CALCITE, Blocks.TUFF, Blocks.DRIPSTONE_BLOCK,
            Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST, Blocks.MAGMA_BLOCK, Blocks.MUD, Blocks.MOSS_BLOCK, Blocks.SMOOTH_BASALT,
            Blocks.END_STONE, Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.GLOWSTONE, Blocks.ANCIENT_DEBRIS, Blocks.SCULK, Blocks.POWDER_SNOW);

    private Ground() {}

    public static boolean oil(BlockState state) {
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid.getType());
            return id.getNamespace().equals("tfmg") && (id.getPath().contains("crude_oil") || id.getPath().contains("heavy_oil"));
        }
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(OIL_DEPOSIT);
    }

    public static boolean natural(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(BlockTags.TERRACOTTA) || state.is(BlockTags.ICE) || state.is(BlockTags.SNOW) || state.is(BlockTags.NYLIUM)
                || state.is(Tags.Blocks.ORES) || state.is(Tags.Blocks.STONES) || state.is(Tags.Blocks.GRAVELS) || state.is(Tags.Blocks.SANDSTONE_BLOCKS)
                || state.is(Tags.Blocks.OBSIDIANS) || NATURAL.contains(state.getBlock());
    }

    /** A block's class: anything a body can pass through is an opening. */
    public static byte kind(BlockState state) {
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) return fluid.is(FluidTags.LAVA) ? LAVA : oil(state) ? OIL : WATER;
        if (state.isAir() || !state.blocksMotion()) return VOID;
        if (oil(state)) return OIL;
        boolean natural = natural(state);
        if (natural && Densities.contrast(state) > ORE_MIN) return ORE;
        return natural ? ROCK : STRUCTURE;
    }

    /** An ore's band, by its density contrast. */
    public static int band(BlockState state) {
        double contrast = Densities.contrast(state);
        return contrast > 4000 ? 2 : contrast > 1000 ? 1 : 0;
    }

    /** Bulk density in g/cm³, from the handbooks: soils and sediments loose, rock at the Bouguer 2.67, ore its mineral in rock. */
    public static double density(BlockState state) {
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) return fluid.is(FluidTags.LAVA) ? 2.7 : oil(state) ? 0.85 : 1.0;
        if (state.isAir() || !state.blocksMotion()) return 0;
        if (oil(state)) return 2.3;
        double contrast = Densities.contrast(state) / 1000;
        if (contrast > 0) return Densities.COUNTRY / 1000 + contrast;
        if (state.is(BlockTags.SNOW)) return 0.3;
        if (state.is(BlockTags.ICE)) return 0.92;
        if (state.is(BlockTags.SAND)) return 1.6;
        if (state.is(BlockTags.DIRT)) return 1.5;
        if (state.is(Tags.Blocks.GRAVELS)) return 1.8;
        if (state.is(Blocks.CLAY) || state.is(Blocks.MUD)) return 1.9;
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_SLABS)) return 0.6;
        if (state.is(Blocks.DEEPSLATE) || state.is(Blocks.BASALT) || state.is(Blocks.SMOOTH_BASALT)) return 2.9;
        return natural(state) ? 2.67 : 2.3;
    }

    /** Acoustic impedance in (g/cm³)·(km/s): air nothing, fluids a third of rock's or less, ore well above it. */
    public static double impedance(byte kind, int band) {
        return switch (kind) {
            case VOID -> 0.0004;
            case WATER -> 1.5;
            case OIL -> 1.1;
            case LAVA -> 6.5;
            case STRUCTURE -> 7.0;
            case ORE -> 15 + band * 6;
            default -> 12;
        };
    }
}
