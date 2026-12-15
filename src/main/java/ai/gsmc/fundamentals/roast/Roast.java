package ai.gsmc.fundamentals.roast;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.separation.Separation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.List;
import java.util.function.BiConsumer;

/** A smelter's sulfur plant: the fluid-bed roaster that burns the sulfide off a concentrate, and the contact-process acid plant that makes its gas into acid. */
public final class Roast {

    private static ColumnBlock<RoasterBlockEntity> roaster;
    private static ColumnBlock<CatalystBedBlockEntity> catalystBed;
    private static ColumnBlock<AbsorptionTowerBlockEntity> absorptionTower;
    private static BlockEntityType<RoasterBlockEntity> roasterEntity;
    private static BlockEntityType<CatalystBedBlockEntity> catalystBedEntity;
    private static BlockEntityType<AbsorptionTowerBlockEntity> absorptionTowerEntity;
    private static List<Item> items = List.of();

    private Roast() {}

    public static BlockEntityType<RoasterBlockEntity> roasterEntity() { return roasterEntity; }
    public static BlockEntityType<CatalystBedBlockEntity> catalystBedEntity() { return catalystBedEntity; }
    public static BlockEntityType<AbsorptionTowerBlockEntity> absorptionTowerEntity() { return absorptionTowerEntity; }
    public static List<Item> items() { return items; }
    public static Block roaster() { return roaster; }
    public static Block catalystBed() { return catalystBed; }
    public static Block absorptionTower() { return absorptionTower; }

    public static Fluid air() { return BuiltInRegistries.FLUID.get(ResourceLocation.parse("tfmg:air")); }
    static Fluid sulfuricAcid() { return BuiltInRegistries.FLUID.get(ResourceLocation.parse("tfmg:sulfuric_acid")); }
    public static Fluid sulfurDioxide() { return Separation.fluid("sulfur_dioxide"); }
    static Fluid sulfurTrioxide() { return Separation.fluid("sulfur_trioxide"); }
    static Item vanadiumPentoxide() { return BuiltInRegistries.ITEM.get(Fundamentals.id("vanadium_pentoxide")); }

    private static BlockBehaviour.Properties shell(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).requiresCorrectToolForDrops().strength(5.0F, 6.0F).sound(SoundType.NETHERITE_BLOCK);
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        roaster = new ColumnBlock<>(shell(MapColor.COLOR_RED), RoasterBlockEntity::new, () -> roasterEntity);
        catalystBed = new ColumnBlock<>(shell(MapColor.METAL), CatalystBedBlockEntity::new, () -> catalystBedEntity);
        absorptionTower = new ColumnBlock<>(shell(MapColor.METAL), AbsorptionTowerBlockEntity::new, () -> absorptionTowerEntity);
        registry.accept(Fundamentals.id("fluid_bed_roaster"), roaster);
        registry.accept(Fundamentals.id("catalyst_bed"), catalystBed);
        registry.accept(Fundamentals.id("absorption_tower"), absorptionTower);
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
        roasterEntity = BlockEntityType.Builder.of(RoasterBlockEntity::new, roaster).build(null);
        catalystBedEntity = BlockEntityType.Builder.of(CatalystBedBlockEntity::new, catalystBed).build(null);
        absorptionTowerEntity = BlockEntityType.Builder.of(AbsorptionTowerBlockEntity::new, absorptionTower).build(null);
        registry.accept(Fundamentals.id("fluid_bed_roaster"), roasterEntity);
        registry.accept(Fundamentals.id("catalyst_bed"), catalystBedEntity);
        registry.accept(Fundamentals.id("absorption_tower"), absorptionTowerEntity);
    }

    public static void registerRecipeTypes(BiConsumer<ResourceLocation, RecipeType<?>> registry) {
        registry.accept(Fundamentals.id("roaster"), RoasterRecipe.TYPE);
    }

    public static void registerRecipeSerializers(BiConsumer<ResourceLocation, RecipeSerializer<?>> registry) {
        registry.accept(Fundamentals.id("roaster"), RoasterRecipe.SERIALIZER);
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        Item roasterItem = new BlockItem(roaster, new Item.Properties());
        Item bedItem = new BlockItem(catalystBed, new Item.Properties());
        Item towerItem = new BlockItem(absorptionTower, new Item.Properties());
        registry.accept(Fundamentals.id("fluid_bed_roaster"), roasterItem);
        registry.accept(Fundamentals.id("catalyst_bed"), bedItem);
        registry.accept(Fundamentals.id("absorption_tower"), towerItem);
        // the ceramic packing an absorption tower's acid trickles over
        Item unfired = new Item(new Item.Properties()), rings = new Item(new Item.Properties());
        registry.accept(Fundamentals.id("unfired_raschig_rings"), unfired);
        registry.accept(Fundamentals.id("raschig_rings"), rings);
        items = List.of(roasterItem, bedItem, towerItem, unfired, rings);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, roasterEntity, RoasterBlockEntity::items);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, roasterEntity, RoasterBlockEntity::fluids);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, catalystBedEntity, CatalystBedBlockEntity::items);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, catalystBedEntity, CatalystBedBlockEntity::fluids);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, absorptionTowerEntity, AbsorptionTowerBlockEntity::fluids);
    }
}
