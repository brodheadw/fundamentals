package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.heat.ThermometerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The oscilloscope sits on a bench with its tube toward whoever set it down, its probe out of the back. */
public class OscilloscopeBlock extends SurveyBlock {

    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 13, 15);

    public OscilloscopeBlock(Properties properties) {
        super(properties, Survey::oscilloscopeEntity, OscilloscopeBlockEntity::new, false);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(ThermometerBlock.FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
