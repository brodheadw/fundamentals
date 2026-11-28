package ai.gsmc.fundamentals.glass;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An electron tube hung from the ceiling that blinks red while a blast door within {@link #REACH} blocks unseals or runs. */
public class AlarmTubeBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int REACH = 16, BLINK = 8;
    private static final VoxelShape SHAPE = Block.box(5, 3, 5, 11, 16, 11);

    public AlarmTubeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        level.scheduleTick(pos, this, 1);
    }

    /** Blinks while a door near it is alarmed, and goes dark and stops ticking once none is. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean alarmed = BlastDoorBlockEntity.alarmed(level, pos, REACH);
        boolean lit = alarmed && !state.getValue(LIT);
        if (lit != state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
        if (alarmed) level.scheduleTick(pos, this, BLINK);
    }

    /** Wakes every tube within reach of {@code door}: called as a door starts to unseal. */
    public static void wake(Level level, BlockPos door) {
        for (BlockPos pos : BlockPos.betweenClosed(door.offset(-REACH, -REACH, -REACH), door.offset(REACH, REACH, REACH))) {
            if (level.getBlockState(pos).getBlock() instanceof AlarmTubeBlock tube && !level.getBlockTicks().hasScheduledTick(pos, tube)) {
                level.scheduleTick(pos.immutable(), tube, 1);
            }
        }
    }
}
