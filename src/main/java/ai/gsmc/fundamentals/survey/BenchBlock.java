package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.heat.ThermometerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/** An instrument set down on a floor or bench, its front toward whoever placed it. */
public class BenchBlock extends SurveyBlock {

    private final VoxelShape shape;

    public BenchBlock(Properties properties, Supplier<BlockEntityType<? extends SurveyBlockEntity>> type,
                      BiFunction<BlockPos, BlockState, SurveyBlockEntity> factory, VoxelShape shape) {
        super(properties, type, factory, false);
        this.shape = shape;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(ThermometerBlock.FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}
