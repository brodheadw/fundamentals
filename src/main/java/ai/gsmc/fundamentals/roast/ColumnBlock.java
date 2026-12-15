package ai.gsmc.fundamentals.roast;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/** A block of an upright vessel: a roaster's shaft, a converter's bed or an absorption tower. Stack them to make the vessel. */
public class ColumnBlock<T extends ColumnBlockEntity> extends BaseEntityBlock {
    /** Where in its stack a block stands, so each draws its part of one vessel: base, shell or head. */
    public enum Part implements StringRepresentable {
        SINGLE, BOTTOM, MIDDLE, TOP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    private final BiFunction<BlockPos, BlockState, T> factory;
    private final Supplier<BlockEntityType<T>> type;
    private final MapCodec<ColumnBlock<T>> codec;

    public ColumnBlock(Properties properties, BiFunction<BlockPos, BlockState, T> factory, Supplier<BlockEntityType<T>> type) {
        super(properties);
        this.factory = factory;
        this.type = type;
        this.codec = simpleCodec(p -> new ColumnBlock<>(p, factory, type));
        registerDefaultState(defaultBlockState().setValue(PART, Part.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    private Part part(LevelAccessor level, BlockPos pos) {
        boolean below = level.getBlockState(pos.below()).is(this), above = level.getBlockState(pos.above()).is(this);
        return below ? above ? Part.MIDDLE : Part.TOP : above ? Part.BOTTOM : Part.SINGLE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PART, part(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side.getAxis() == Direction.Axis.Y ? state.setValue(PART, part(level, pos)) : state;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // a charge can be shovelled in by hand, as well as by funnel or chute
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ColumnBlockEntity column)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        ItemStack left = column.accept(stack, false);
        if (left.getCount() == stack.getCount()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.getAbilities().instabuild) player.setItemInHand(hand, left);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof RoasterBlockEntity roaster) roaster.spill();
            if (level.getBlockEntity(pos) instanceof CatalystBedBlockEntity bed) bed.spill();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, neighbor, from, moved);
        // a block added to or taken from the stack moves the vessel's bed, inlet and outlet
        level.invalidateCapabilities(pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Override
    public <E extends BlockEntity> BlockEntityTicker<E> getTicker(Level level, BlockState state, BlockEntityType<E> type) {
        return level.isClientSide ? null : createTickerHelper(type, this.type.get(), (l, pos, st, be) -> {
            // columns built before blocks knew their part take it up on their next tick
            if (l.getGameTime() % 20 == 0 && st.getValue(PART) != part(l, pos)) l.setBlock(pos, st.setValue(PART, part(l, pos)), Block.UPDATE_CLIENTS);
            ColumnBlockEntity.serverTick(l, pos, st, be);
        });
    }
}
