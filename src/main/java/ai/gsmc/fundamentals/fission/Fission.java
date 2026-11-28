package ai.gsmc.fundamentals.fission;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.separation.Separation;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * A real fission plant: a pressurised-water reactor whose primary circuit boils feedwater into steam, a turbine-generator that turns
 * the steam into electricity on The Factory's grid and condenses it back to feedwater, and a natural-draft cooling tower that carries
 * the condenser's heat off by evaporating some of its circulating water; the fuel assemblies and control rods the reactor is loaded
 * with, and the corium a molten core leaves.
 */
public final class Fission {

    public static final String REACTOR = "pressurised_water_reactor", TURBINE = "steam_turbine", TOWER = "cooling_tower";
    /** Each rod cluster's worth, in reactivity, by its absorber: boron carbide is the strongest, hafnium a little weaker than Ag-In-Cd. */
    public static final Map<String, Double> ROD_WORTH = new LinkedHashMap<>();

    static {
        ROD_WORTH.put("fundamentals:silver_indium_cadmium_control_rod", 1620e-5);
        ROD_WORTH.put("fundamentals:boron_carbide_control_rod", 1800e-5);
        ROD_WORTH.put("fundamentals:hafnium_control_rod", 1550e-5);
        // Create: Nuclear's control rod, which our recipes make of hafnium or boron carbide
        ROD_WORTH.put("createnuclear:graphite_rod", 1550e-5);
    }

    /** Fresh fuel: our assembly, or Create: Nuclear's uranium rod, which our recipe makes of the same pellets in the same Zircaloy. */
    public static final List<String> FUEL = List.of("fundamentals:fuel_assembly", "createnuclear:uranium_rod");

    private static final DataComponentType<Float> BURNUP = DataComponentType.<Float>builder()
            .persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build();

    private static PlantBlock<ReactorBlockEntity> reactor;
    private static PlantBlock<TurbineBlockEntity> turbine;
    private static PlantBlock<CoolingTowerBlockEntity> tower;
    private static Block part, shell, corium;
    private static BlockEntityType<ReactorBlockEntity> reactorEntity;
    private static BlockEntityType<TurbineBlockEntity> turbineEntity;
    private static BlockEntityType<CoolingTowerBlockEntity> towerEntity;
    private static BlockEntityType<PartBlockEntity> partEntity;
    private static final Map<String, Item> KITS = new LinkedHashMap<>();
    private static final List<Item> ITEMS = new ArrayList<>();

    private Fission() {}

    public static Block reactor() { return reactor; }
    public static Block turbine() { return turbine; }
    public static Block tower() { return tower; }
    public static Block part() { return part; }
    public static Block shell() { return shell; }
    public static Block corium() { return corium; }
    public static BlockEntityType<ReactorBlockEntity> reactorEntity() { return reactorEntity; }
    public static BlockEntityType<TurbineBlockEntity> turbineEntity() { return turbineEntity; }
    public static BlockEntityType<CoolingTowerBlockEntity> towerEntity() { return towerEntity; }
    public static BlockEntityType<PartBlockEntity> partEntity() { return partEntity; }
    public static DataComponentType<Float> burnup() { return BURNUP; }
    public static Item kit(String plan) { return KITS.get(plan); }
    public static List<Item> items() { return ITEMS; }

    public static Fluid steam() {
        return Separation.fluid("steam");
    }

    public static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static BlockBehaviour.Properties plant(MapColor colour, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(5.0F, 12.0F).sound(sound).noOcclusion().noLootTable()
                .pushReaction(PushReaction.BLOCK).isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false);
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        registry.accept(Fundamentals.id(REACTOR), reactor = new PlantBlock<>(plant(MapColor.METAL, SoundType.NETHERITE_BLOCK), ReactorBlockEntity.class, () -> reactorEntity));
        registry.accept(Fundamentals.id(TURBINE), turbine = new PlantBlock<>(plant(MapColor.COLOR_BLUE, SoundType.NETHERITE_BLOCK), TurbineBlockEntity.class, () -> turbineEntity));
        registry.accept(Fundamentals.id(TOWER), tower = new PlantBlock<>(plant(MapColor.STONE, SoundType.STONE), CoolingTowerBlockEntity.class, () -> towerEntity));
        registry.accept(Fundamentals.id("plant_part"), part = new PartBlock(plant(MapColor.METAL, SoundType.NETHERITE_BLOCK)));
        registry.accept(Fundamentals.id("plant_shell"), shell = new ShellBlock(plant(MapColor.STONE, SoundType.STONE)));
        registry.accept(Fundamentals.id("corium"), corium = new CoriumBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                .requiresCorrectToolForDrops().strength(30.0F, 1200.0F).sound(SoundType.BASALT).lightLevel(state -> 7)));
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
        registry.accept(Fundamentals.id(REACTOR), reactorEntity = BlockEntityType.Builder.of(ReactorBlockEntity::new, reactor).build(null));
        registry.accept(Fundamentals.id(TURBINE), turbineEntity = BlockEntityType.Builder.of(TurbineBlockEntity::new, turbine).build(null));
        registry.accept(Fundamentals.id(TOWER), towerEntity = BlockEntityType.Builder.of(CoolingTowerBlockEntity::new, tower).build(null));
        registry.accept(Fundamentals.id("plant_part"), partEntity = BlockEntityType.Builder.of(PartBlockEntity::new, part).build(null));
    }

    public static void registerComponents(BiConsumer<ResourceLocation, DataComponentType<?>> registry) {
        registry.accept(Fundamentals.id("burnup"), BURNUP);
    }

    private static Item listed(Item item) {
        ITEMS.add(item);
        return item;
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        ITEMS.clear();
        KITS.clear();
        Item fuel = new Item(new Item.Properties().stacksTo(16)) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                Float burnt = stack.get(BURNUP);
                if (burnt != null) tooltip.add(Component.translatable("tooltip.fundamentals.fuel_assembly.burnup", Math.round(burnt * 1000) / 10.0).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.fundamentals.fuel_assembly").withStyle(ChatFormatting.GRAY));
            }
        };
        registry.accept(Fundamentals.id("fuel_assembly"), listed(fuel));
        for (String rod : List.of("silver_indium_cadmium_control_rod", "boron_carbide_control_rod", "hafnium_control_rod")) {
            double worth = ROD_WORTH.get("fundamentals:" + rod);
            registry.accept(Fundamentals.id(rod), listed(new Item(new Item.Properties().stacksTo(16)) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("tooltip.fundamentals.control_rod", Math.round(worth * 1e5)).withStyle(ChatFormatting.GRAY));
                }
            }));
        }
        for (var entry : Map.<String, java.util.function.Supplier<Block>>of(REACTOR, () -> reactor, TURBINE, () -> turbine, TOWER, () -> tower).entrySet()) {
            Item kit = new PlantKitItem(new Item.Properties().stacksTo(1), entry.getKey(), entry.getValue());
            KITS.put(entry.getKey(), kit);
        }
        for (String name : List.of(REACTOR, TURBINE, TOWER)) registry.accept(Fundamentals.id(name), listed(KITS.get(name)));
        registry.accept(Fundamentals.id("corium"), listed(new BlockItem(corium, new Item.Properties())));
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, partEntity, (part, side) -> {
            PlantController c = part.controller();
            return c == null ? null : c.fluid(part.port());
        });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, partEntity, (part, side) -> {
            PlantController c = part.controller();
            return c == null ? null : c.items(part.port());
        });
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, towerEntity, (tower, side) -> tower.fluid("controller"));
    }
}
