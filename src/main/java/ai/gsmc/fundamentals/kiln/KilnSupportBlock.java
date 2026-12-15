package ai.gsmc.fundamentals.kiln;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A concrete pier under a riding ring, with two steel rollers along the kiln's axis that the ring rides on. */
public class KilnSupportBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape ALONG_X = Shapes.or(Block.box(0, 0, 2, 16, 13, 14), Block.box(0, 13, 2, 16, 16, 6), Block.box(0, 13, 10, 16, 16, 14));
    private static final VoxelShape ALONG_Z = Shapes.or(Block.box(2, 0, 0, 14, 13, 16), Block.box(2, 13, 0, 6, 16, 16), Block.box(10, 13, 0, 14, 16, 16));

    public KilnSupportBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    // set under a kiln, the rollers lie along the drum above; otherwise along the way the placer faces
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState above = context.getLevel().getBlockState(context.getClickedPos().above());
        Direction.Axis axis = above.getBlock() instanceof KilnDrumBlock ? above.getValue(KilnDrumBlock.HORIZONTAL_AXIS)
                : context.getHorizontalDirection().getAxis();
        return defaultBlockState().setValue(AXIS, axis);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }
}
