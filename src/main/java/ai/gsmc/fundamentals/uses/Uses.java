package ai.gsmc.fundamentals.uses;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public final class Uses {

    public static final List<String> IDS = List.of(
            "phosphor", "didymium_glass", "roasted_cobaltite", "roasted_chalcopyrite", "rhenium_flue_dust", "tungsten_carbide",
            "tungsten_filament", "clarifier_sludge", "copper_calcine", "zinc_oxide", "roasted_pentlandite", "lithium_chloride",
            "ferroboron", "soda_ash", "sodium_chromate", "sodium_dichromate", "aluminium_powder", "roasted_tin_concentrate",
            "solder", "titania_slag", "magnesium_chloride", "silver_zinc_crust", "litharge", "thorium_nitrate", "gas_mantle",
            "mercury", "crude_zirconium_tetrachloride", "zirconium_tetrachloride", "hafnium_tetrachloride",
            "yttria_stabilised_zirconia", "beryl_frit", "beryllium_hydroxide", "ammonium_fluoroberyllate", "beryllium_pebbles",
            "dimensionally_stable_anode", "red_mud", "aluminium_hydroxide", "alumina", "cryolite", "nickel_oxide", "nickel_pellets",
            "tungstic_acid", "ammonium_paratungstate", "ammonium_perrhenate", "lithium_carbonate", "mcraly_powder", "boric_acid",
            "galvanized_steel_plate", "roasted_siderite", "yellowcake", "uranium_tetrafluoride", "uranium_dioxide",
            "uranium_fuel_pellet", "depleted_uranium_oxide", "zircaloy_tube", "boron_carbide", "potassium_bifluoride", "thorium_dioxide",
            "puddle_ball",
            "graphite", "potash", "gold_amalgam", "potassium_fluorotantalate",
            "lead_grid", "lead_paste", "pasted_lead_plate", "lead_dioxide_plate", "sponge_lead_plate", "lead_acid_cell", "manganese_sulfate",
            "cobalt_sulfate", "nmc_hydroxide", "nmc_cathode", "iron_phosphate", "lfp_cathode", "lithium_fluoride",
            "lithium_hexafluorophosphate", "ethylene_carbonate", "nickel_hydroxide", "hydride_alloy", "nickel_metal_hydride_cell", "nickel_cadmium_cell",
            "polysilicon", "silicon_boule", "silicon_wafer", "zinc_leach_residue", "led_chip", "indium_tin_oxide",
            "vanadium_pentoxide", "cement_clinker", "gypsum", "plagioclase_feldspar", "muscovite", "spodumene_pegmatite", "high_purity_quartz", "phosphogypsum",
            "calomel", "copper_cement", "cobalt_cake", "anode_mud", "jarosite", "lead_silver_residue", "hydrotreating_catalyst",
            "spent_fuel_rod", "cooled_spent_fuel", "vitrified_waste", "hot_steel", "hardened_steel", "galvanic_cell",
            "sapphire_boule", "sapphire_wafer",
            "leached_silica", "mixed_alum", "potassium_alum", "rubidium_alum", "caesium_alum", "potassium_sulfate", "rubidium_chloride", "caesium_chloride", "rubidium_ampoule", "caesium_ampoule");

    public static final List<String> PLATINUM_IDS = List.of(
            "ammonium_chloride", "insoluble_residue", "iridium_rhodium_residue", "ammonium_chloroplatinate",
            "dichlorodiammine_palladium", "ammonium_chlororuthenate", "ammonium_chloroiridate", "ammonium_chlororhodate",
            "reforming_catalyst", "platinum_rhodium_gauze", "osmium_filament");

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static Block sludgeBlock;
    private static Block redMudBlock;
    private static Block phosphogypsumBlock;
    private static Block jarositeBlock;
    private static Block wasteCanister;
    private static Block bismuthCrystal;

    private Uses() {}

    public static Item item(String id) { return ITEMS.get(id); }
    public static Item mercury() { return ITEMS.get("mercury"); }
    public static Item cryolite() { return ITEMS.get("cryolite"); }
    public static Item goldAmalgam() { return ITEMS.get("gold_amalgam"); }

    public static List<Item> items() {
        return List.copyOf(ITEMS.values());
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        registry.accept(Fundamentals.id("clarifier_sludge_block"), sludgeBlock = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
                .strength(0.8F).sound(SoundType.MUD)));
        registry.accept(Fundamentals.id("red_mud_block"), redMudBlock = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED)
                .strength(0.8F).sound(SoundType.MUD)));
        registry.accept(Fundamentals.id("phosphogypsum_block"), phosphogypsumBlock = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE)
                .strength(0.8F).sound(SoundType.SAND)));
        registry.accept(Fundamentals.id("jarosite_block"), jarositeBlock = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_YELLOW)
                .strength(0.8F).sound(SoundType.MUD)));
        registry.accept(Fundamentals.id("bismuth_crystal"), bismuthCrystal = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                .strength(1.5F).sound(SoundType.AMETHYST)));
        registry.accept(Fundamentals.id("waste_canister"), wasteCanister = new ai.gsmc.fundamentals.content.nuclear.WasteCanisterBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(6.0F, 1200.0F).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()));
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        for (String id : IDS) {
            register(registry, id, new Item(new Item.Properties()));
        }
        register(registry, "clarifier_sludge_block", new BlockItem(sludgeBlock, new Item.Properties()));
        register(registry, "red_mud_block", new BlockItem(redMudBlock, new Item.Properties()));
        register(registry, "phosphogypsum_block", new BlockItem(phosphogypsumBlock, new Item.Properties()));
        register(registry, "jarosite_block", new BlockItem(jarositeBlock, new Item.Properties()));
        register(registry, "waste_canister", new BlockItem(wasteCanister, new Item.Properties().stacksTo(16)));
        register(registry, "bismuth_crystal", new BlockItem(bismuthCrystal, new Item.Properties()));
        // Garnet, harder and tougher than quartz sand, and corundum outlast Create's sand paper's 8 uses.
        register(registry, "garnet_paper", abrasive(24));
        register(registry, "emery_cloth", abrasive(40));
        // A pad of steel wool cuts with its fibres' edges and outlasts any sheet, wearing away rather than shedding grit.
        register(registry, "steel_wool", abrasive(64));
        for (String id : PLATINUM_IDS) {
            register(registry, id, new Item(new Item.Properties()));
        }
        for (Fertiliser fertiliser : Fertiliser.ALL) {
            register(registry, fertiliser.id(), fertiliser);
        }
    }

    private static Item abrasive(int uses) {
        // SandPaperItem's constructor sets Create's 8 uses on the properties it is given.
        return new SandPaperItem(new Item.Properties() {
            @Override
            public Item.Properties durability(int ignored) {
                return super.durability(uses);
            }
        });
    }

    private static void register(BiConsumer<ResourceLocation, Item> registry, String id, Item item) {
        ITEMS.put(id, item);
        registry.accept(Fundamentals.id(id), item);
    }
}
