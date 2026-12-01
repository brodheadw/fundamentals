package ai.gsmc.fundamentals.automaton;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

import java.util.List;
import java.util.function.BiConsumer;

/** Golems: the brass golem and its big bronze sibling, their cam-drum brain, the battery packs they are built round (which you can
 *  wear), the items you carry them about as, and the punched cards they read. */
public final class Automata {

    /** Gear a worn battery pack tops up: whatever runs on a lead-acid cell. */
    public static final TagKey<Item> CELL_CHARGED = TagKey.create(Registries.ITEM, Fundamentals.id("cell_charged"));

    private static EntityType<Automaton> entity;
    private static EntityType<BronzeGolem> bronze;
    private static Item item, bronzeItem, camDrum, carryCard, buildCard, batteryPackItem, largeBatteryPackItem;
    private static BatteryPackBlock batteryPack, largeBatteryPack;

    private Automata() {}

    public static EntityType<Automaton> entity() { return entity; }
    public static Item item() { return item; }
    public static EntityType<BronzeGolem> bronze() { return bronze; }
    public static Item bronzeItem() { return bronzeItem; }
    public static BatteryPackBlock batteryPack() { return batteryPack; }
    public static BatteryPackBlock largeBatteryPack() { return largeBatteryPack; }
    public static Item camDrum() { return camDrum; }
    public static Item carryCard() { return carryCard; }
    public static Item buildCard() { return buildCard; }

    public static List<Item> items() {
        return List.of(camDrum, batteryPackItem, largeBatteryPackItem, item, bronzeItem, carryCard, buildCard);
    }

    public static void registerEntities(BiConsumer<ResourceLocation, EntityType<?>> registry) {
        entity = EntityType.Builder.<Automaton>of(Automaton::new, MobCategory.MISC).sized(0.8F, 1.3F).eyeHeight(1.0F)
                .clientTrackingRange(10).build(Fundamentals.id("automaton").toString());
        registry.accept(Fundamentals.id("automaton"), entity);
        bronze = EntityType.Builder.<BronzeGolem>of(BronzeGolem::new, MobCategory.MISC).sized(1.3F, 3.0F).eyeHeight(2.6F)
                .clientTrackingRange(10).build(Fundamentals.id("bronze_golem").toString());
        registry.accept(Fundamentals.id("bronze_golem"), bronze);
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        batteryPack = new BatteryPackBlock(pack(), 4);
        registry.accept(Fundamentals.id("battery_pack"), batteryPack);
        largeBatteryPack = new BatteryPackBlock(pack(), 12);
        registry.accept(Fundamentals.id("large_battery_pack"), largeBatteryPack);
    }

    private static BlockBehaviour.Properties pack() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0F).sound(SoundType.COPPER).noOcclusion();
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        camDrum = new Item(new Item.Properties());
        registry.accept(Fundamentals.id("cam_drum"), camDrum);
        item = new AutomatonItem(new Item.Properties().stacksTo(1), () -> entity);
        registry.accept(Fundamentals.id("automaton"), item);
        bronzeItem = new AutomatonItem(new Item.Properties().stacksTo(1), () -> bronze);
        registry.accept(Fundamentals.id("bronze_golem"), bronzeItem);
        batteryPackItem = new BatteryPackItem(batteryPack, new Item.Properties().stacksTo(1));
        registry.accept(Fundamentals.id("battery_pack"), batteryPackItem);
        largeBatteryPackItem = new BatteryPackItem(largeBatteryPack, new Item.Properties().stacksTo(1));
        registry.accept(Fundamentals.id("large_battery_pack"), largeBatteryPackItem);
        carryCard = new ProgramCard(ProgramCard.Kind.CARRY, new Item.Properties().stacksTo(1));
        registry.accept(Fundamentals.id("carry_card"), carryCard);
        buildCard = new ProgramCard(ProgramCard.Kind.BUILD, new Item.Properties().stacksTo(1));
        registry.accept(Fundamentals.id("build_card"), buildCard);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityAttributeCreationEvent.class, event -> {
            event.put(entity, Automaton.attributes().build());
            event.put(bronze, BronzeGolem.attributes().build());
        });
    }
}
