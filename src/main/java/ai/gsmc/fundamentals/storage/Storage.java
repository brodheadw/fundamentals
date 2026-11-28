package ai.gsmc.fundamentals.storage;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Energy storage at grid scale: cell banks of lithium-ion (NMC and LFP), lead-acid and supercapacitors, racked a cubic metre to the
 * block and joined as Create's tanks join; the vanadium redox flow battery, its energy in two tanks of electrolyte and its power in
 * the cell stacks between them; and a steel flywheel on a clutch, storing rotation as rotation.
 */
public final class Storage {

    private static final Map<Chemistry, Block> BANKS = new EnumMap<>(Chemistry.class);
    private static final Map<Chemistry, BlockEntityType<CellBankBlockEntity>> BANK_ENTITIES = new EnumMap<>(Chemistry.class);
    private static Block flowStack, flywheel;
    private static BlockEntityType<FlowStackBlockEntity> flowStackEntity;
    private static BlockEntityType<FlywheelStoreBlockEntity> flywheelEntity;
    private static final List<Item> ITEMS = new ArrayList<>();
    private static final String[] PARTS = {"lfp_cell", "activated_carbon", "tetraethylammonium_tetrafluoroborate", "supercapacitor_cell"};

    private Storage() {}

    public static Block bank(Chemistry chemistry) { return BANKS.get(chemistry); }
    public static BlockEntityType<CellBankBlockEntity> bankEntity(Chemistry chemistry) { return BANK_ENTITIES.get(chemistry); }
    public static Map<Chemistry, BlockEntityType<CellBankBlockEntity>> bankEntities() { return BANK_ENTITIES; }
    public static Block flowStack() { return flowStack; }
    public static Block flywheel() { return flywheel; }
    public static BlockEntityType<FlowStackBlockEntity> flowStackEntity() { return flowStackEntity; }
    public static BlockEntityType<FlywheelStoreBlockEntity> flywheelEntity() { return flywheelEntity; }
    public static List<Item> items() { return ITEMS; }

    public static String bankId(Chemistry chemistry) {
        return chemistry.id + "_cell_bank";
    }

    private static BlockBehaviour.Properties rack() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.0F, 6.0F).sound(SoundType.NETHERITE_BLOCK);
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        for (Chemistry chemistry : Chemistry.values()) {
            Block bank = new CellBankBlock(rack().noOcclusion(), chemistry, () -> BANK_ENTITIES.get(chemistry));
            BANKS.put(chemistry, bank);
            registry.accept(Fundamentals.id(bankId(chemistry)), bank);
        }
        registry.accept(Fundamentals.id("vanadium_flow_stack"), flowStack = new FlowStackBlock(rack()));
        registry.accept(Fundamentals.id("flywheel_store"), flywheel = new FlywheelStoreBlock(rack().noOcclusion()));
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
        for (Chemistry chemistry : Chemistry.values()) {
            BlockEntityType<CellBankBlockEntity> type = BlockEntityType.Builder.of(CellBankBlockEntity::new, BANKS.get(chemistry)).build(null);
            BANK_ENTITIES.put(chemistry, type);
            registry.accept(Fundamentals.id(bankId(chemistry)), type);
        }
        flowStackEntity = BlockEntityType.Builder.of(FlowStackBlockEntity::new, flowStack).build(null);
        flywheelEntity = BlockEntityType.Builder.of(FlywheelStoreBlockEntity::new, flywheel).build(null);
        registry.accept(Fundamentals.id("vanadium_flow_stack"), flowStackEntity);
        registry.accept(Fundamentals.id("flywheel_store"), flywheelEntity);
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        ITEMS.clear();
        for (String part : PARTS) {
            Item item = new Item(new Item.Properties());
            registry.accept(Fundamentals.id(part), item);
            ITEMS.add(item);
        }
        for (Chemistry chemistry : Chemistry.values()) {
            Item item = new BlockItem(BANKS.get(chemistry), new Item.Properties());
            registry.accept(Fundamentals.id(bankId(chemistry)), item);
            ITEMS.add(item);
        }
        Item stack = new BlockItem(flowStack, new Item.Properties()), wheel = new BlockItem(flywheel, new Item.Properties());
        registry.accept(Fundamentals.id("vanadium_flow_stack"), stack);
        registry.accept(Fundamentals.id("flywheel_store"), wheel);
        ITEMS.add(stack);
        ITEMS.add(wheel);
    }
}
