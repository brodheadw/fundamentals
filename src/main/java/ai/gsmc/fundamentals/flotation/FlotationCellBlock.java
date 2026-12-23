package ai.gsmc.fundamentals.flotation;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Map;

/**
 * A block of a flotation tank. Blocks fill a box: a square of two to four across is one cell, a row of them along the box's
 * length is a bank, and a mechanical mixer standing on a cell's top turns its impeller. Each block records which of its sides
 * join its own cell, so walls are drawn round each cell and nowhere inside one, and which side is the partition to the next
 * cell, where no stiffener is hung. A whole bank's froth launder runs along one long side, and a block with a mixer on it
 * carries the impeller's standpipe down into the pulp.
 */
public class FlotationCellBlock extends BaseEntityBlock {
    public static final Map<Direction, BooleanProperty> JOINED = PipeBlock.PROPERTY_BY_DIRECTION;
    public static final EnumProperty<Partition> PARTITION = EnumProperty.create("partition", Partition.class);
    public static final EnumProperty<Partition> LAUNDER = EnumProperty.create("launder", Partition.class);
    public static final BooleanProperty IMPELLER = BooleanProperty.create("impeller");
    private static final MapCodec<FlotationCellBlock> CODEC = simpleCodec(FlotationCellBlock::new);

    public FlotationCellBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState();
        for (BooleanProperty joined : JOINED.values()) state = state.setValue(joined, false);
        registerDefaultState(state.setValue(PARTITION, Partition.NONE).setValue(LAUNDER, Partition.NONE).setValue(IMPELLER, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        JOINED.values().forEach(builder::add);
        builder.add(PARTITION, LAUNDER, IMPELLER);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** This block's sides as they join its cell: within a whole bank only to its own cell, otherwise to any tank block. */
    BlockState joined(Level level, BlockPos pos, BlockState state) {
        FlotationShape shape = FlotationShape.of(level, pos);
        Partition partition = Partition.NONE;
        for (Map.Entry<Direction, BooleanProperty> side : JOINED.entrySet()) {
            BlockPos next = pos.relative(side.getKey());
            boolean tank = level.getBlockState(next).getBlock() instanceof FlotationCellBlock;
            boolean joined = tank && (!shape.formed() || shape.sameCell(pos, next));
            state = state.setValue(side.getValue(), joined);
            if (tank && !joined && side.getKey().getAxis().isHorizontal()) partition = Partition.valueOf(side.getKey().name());
        }
        Partition launder = shape.formed() && shape.onLaunder(pos) ? Partition.valueOf(shape.launder().name()) : Partition.NONE;
        return state.setValue(PARTITION, partition).setValue(LAUNDER, launder).setValue(IMPELLER, level.getBlockState(pos.above()).getBlock() instanceof MechanicalMixerBlock);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Map.Entry<Direction, BooleanProperty> side : JOINED.entrySet()) {
            state = state.setValue(side.getValue(), context.getLevel().getBlockState(context.getClickedPos().relative(side.getKey())).getBlock() instanceof FlotationCellBlock);
        }
        return state.setValue(IMPELLER, context.getLevel().getBlockState(context.getClickedPos().above()).getBlock() instanceof MechanicalMixerBlock);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        // a whole bank's inner walls and launder are worked out on the block's next tick; here only whether a tank block is there
        if (side == Direction.UP) state = state.setValue(IMPELLER, neighbour.getBlock() instanceof MechanicalMixerBlock);
        if (neighbour.getBlock() instanceof FlotationCellBlock) return state;
        if (state.getValue(PARTITION).name().equals(side.name())) state = state.setValue(PARTITION, Partition.NONE);
        return state.setValue(JOINED.get(side), false);
    }

    // ground ore can be tipped in by hand, as well as by funnel or chute
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof FlotationCellBlockEntity cell)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        ItemStack left = cell.insert(stack, false);
        if (left.getCount() == stack.getCount()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.getAbilities().instabuild) player.setItemInHand(hand, left);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FlotationCellBlockEntity cell) cell.spill();
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlotationCellBlockEntity(Flotation.cellEntity(), pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Flotation.cellEntity(), FlotationCellBlockEntity::serverTick);
    }

    /** The side of a block that stands against the next cell of its bank: a cell is at least two across, so a block has one at most. */
    public enum Partition implements StringRepresentable {
        NONE, NORTH, SOUTH, EAST, WEST;

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }
}
