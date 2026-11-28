package ai.gsmc.fundamentals.arm;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.api.stress.BlockStressValues;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.BiConsumer;

/** The programmable mechanical arm: Create's arm with sixteen programs, picked by the redstone signal it receives. */
public final class ProgrammableArm {

    private static Block block;
    private static BlockEntityType<ProgrammableArmBlockEntity> entity;
    private static Item item;

    private ProgrammableArm() {}

    public static Block block() { return block; }
    public static BlockEntityType<ProgrammableArmBlockEntity> entity() { return entity; }
    public static Item item() { return item; }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        block = new ProgrammableArmBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops()
                .strength(3.0F, 6.0F).sound(SoundType.NETHERITE_BLOCK).noOcclusion());
        registry.accept(Fundamentals.id("programmable_arm"), block);
    }

    public static void registerBlockEntities(BiConsumer<ResourceLocation, BlockEntityType<?>> registry) {
        entity = BlockEntityType.Builder.of((pos, state) -> new ProgrammableArmBlockEntity(entity, pos, state), block).build(null);
        registry.accept(Fundamentals.id("programmable_arm"), entity);
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        registry.accept(Fundamentals.id("programmable_arm"), item = new ProgrammableArmItem(block, new Item.Properties()));
    }

    public static void commonSetup() {
        // Create's arm default
        BlockStressValues.IMPACTS.register(block, () -> 2.0);
    }

    /** Sneak-scrolling with the arm in hand steps the program being edited. */
    public record SelectProgram(int step) implements CustomPacketPayload {
        public static final Type<SelectProgram> TYPE = new Type<>(Fundamentals.id("select_arm_program"));
        public static final StreamCodec<ByteBuf, SelectProgram> CODEC = ByteBufCodecs.VAR_INT.map(SelectProgram::new, SelectProgram::step);

        @Override
        public Type<SelectProgram> type() {
            return TYPE;
        }
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(SelectProgram.TYPE, SelectProgram.CODEC,
                (payload, context) -> ProgrammableArmItem.select(context.player(), Integer.signum(payload.step())));
    }
}
