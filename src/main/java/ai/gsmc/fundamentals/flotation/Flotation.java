package ai.gsmc.fundamentals.flotation;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.List;
import java.util.function.BiConsumer;

/** A bank of froth flotation cells, turned by one shaft. */
public final class Flotation {

    private static Block cell;
    private static BlockEntityType<FlotationCellBlockEntity> cellEntity;
    private static Item cellItem;

    private Flotation() {}

    public static Block cell() { return cell; }
    public static BlockEntityType<FlotationCellBlockEntity> cellEntity() { return cellEntity; }
    public static List<Item> items() { return List.of(cellItem); }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        cell = new FlotationCellBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops()
                .strength(5.0F, 6.0F).sound(SoundType.NETHERITE_BLOCK).noOcclusion());
        registry.accept(Fundamentals.id("flotation_cell"), cell);
    }

    public static void commonSetup() {
        // an impeller stirring a tank of pulp
        BlockStressValues.IMPACTS.register(cell, () -> 4.0);
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
        cellEntity = BlockEntityType.Builder.of((pos, state) -> new FlotationCellBlockEntity(cellEntity, pos, state), cell).build(null);
        registry.accept(Fundamentals.id("flotation_cell"), cellEntity);
    }

    public static void registerRecipeTypes(BiConsumer<ResourceLocation, RecipeType<?>> registry) {
        registry.accept(Fundamentals.id("flotation"), FlotationRecipe.TYPE);
    }

    public static void registerRecipeSerializers(BiConsumer<ResourceLocation, RecipeSerializer<?>> registry) {
        registry.accept(Fundamentals.id("flotation"), FlotationRecipe.SERIALIZER);
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        registry.accept(Fundamentals.id("flotation_cell"), cellItem = new BlockItem(cell, new Item.Properties()));
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, cellEntity, FlotationCellBlockEntity::items);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, cellEntity, FlotationCellBlockEntity::fluids);
    }
}
