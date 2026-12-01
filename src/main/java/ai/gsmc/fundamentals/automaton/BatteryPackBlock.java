package ai.gsmc.fundamentals.automaton;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A battery pack: lead-acid cells wired in series in a brass case, the large one in bronze. Set down, it takes a fresh cell from
 * your hand into each empty bay; it keeps its cells when you pick it up, and it is the heart of a golem.
 */
public class BatteryPackBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty CELLS = IntegerProperty.create("cells", 0, 12);
    private static final MapCodec<BatteryPackBlock> SMALL = simpleCodec(properties -> new BatteryPackBlock(properties, 4));
    private static final MapCodec<BatteryPackBlock> LARGE = simpleCodec(properties -> new BatteryPackBlock(properties, 12));

    private final int capacity;
    private final VoxelShape northSouth, eastWest;

    public BatteryPackBlock(Properties properties, int capacity) {
        super(properties);
        this.capacity = capacity;
        northSouth = capacity > 4 ? box(1, 0, 4, 15, 15, 12) : box(3, 0, 5, 13, 11, 11);
        eastWest = capacity > 4 ? box(4, 0, 1, 12, 15, 15) : box(5, 0, 3, 11, 11, 13);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CELLS, 0));
    }

    public int capacity() {
        return capacity;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return capacity > 4 ? LARGE : SMALL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELLS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? eastWest : northSouth;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int cells = state.getValue(CELLS);
        if (!BatteryPackItem.isCell(stack) || cells >= capacity) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(CELLS, cells + 1), Block.UPDATE_ALL);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1.0F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
