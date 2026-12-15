package ai.gsmc.fundamentals.arc;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.List;
import java.util.function.BiConsumer;

/** The electric arc furnace: a round shell of blocks with three graphite electrodes swung over its roof. */
public final class ArcFurnace {

    private static Block shell, electrodes;
    private static BlockEntityType<ArcFurnaceBlockEntity> shellEntity;
    private static BlockEntityType<ArcElectrodesBlockEntity> electrodesEntity;
    private static Item shellItem, electrodesItem;

    private ArcFurnace() {}

    public static Block shell() { return shell; }
    public static Block electrodes() { return electrodes; }
    public static BlockEntityType<ArcFurnaceBlockEntity> shellEntity() { return shellEntity; }
    public static BlockEntityType<ArcElectrodesBlockEntity> electrodesEntity() { return electrodesEntity; }
    public static List<Item> items() { return List.of(shellItem, electrodesItem); }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        registry.accept(Fundamentals.id("arc_furnace"), shell = new ArcFurnaceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                .requiresCorrectToolForDrops().strength(5.0F, 9.0F).sound(SoundType.NETHERITE_BLOCK).noOcclusion()
                .lightLevel(state -> state.getValue(ArcFurnaceBlock.LIT) ? 13 : 0)));
        registry.accept(Fundamentals.id("arc_furnace_electrodes"), electrodes = new ArcElectrodesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                .requiresCorrectToolForDrops().strength(4.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
        shellEntity = BlockEntityType.Builder.of(ArcFurnaceBlockEntity::new, shell).build(null);
        registry.accept(Fundamentals.id("arc_furnace"), shellEntity);
        electrodesEntity = BlockEntityType.Builder.of(ArcElectrodesBlockEntity::new, electrodes).build(null);
        registry.accept(Fundamentals.id("arc_furnace_electrodes"), electrodesEntity);
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        registry.accept(Fundamentals.id("arc_furnace"), shellItem = new BlockItem(shell, new Item.Properties()));
        registry.accept(Fundamentals.id("arc_furnace_electrodes"), electrodesItem = new BlockItem(electrodes, new Item.Properties()));
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, shellEntity, ArcFurnaceBlockEntity::items);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, shellEntity, ArcFurnaceBlockEntity::fluids);
    }
}
