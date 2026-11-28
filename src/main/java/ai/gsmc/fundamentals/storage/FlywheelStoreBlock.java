package ai.gsmc.fundamentals.storage;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A steel flywheel on a clutch, its shaft through the frame along one horizontal axis. */
public class FlywheelStoreBlock extends HorizontalAxisKineticBlock implements IBE<FlywheelStoreBlockEntity> {

    private static final VoxelShape X = Shapes.or(Block.box(4, 1, 1, 12, 15, 15), Block.box(0.5, 0, 3, 3.75, 11, 13), Block.box(12.25, 0, 3, 15.5, 11, 13));
    private static final VoxelShape Z = Shapes.or(Block.box(1, 1, 4, 15, 15, 12), Block.box(3, 0, 0.5, 13, 11, 3.75), Block.box(3, 0, 12.25, 13, 11, 15.5));

    public FlywheelStoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HORIZONTAL_AXIS) == Direction.Axis.X ? X : Z;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FlywheelStoreBlockEntity wheel ? wheel.signal() : 0;
    }

    @Override
    public Class<FlywheelStoreBlockEntity> getBlockEntityClass() {
        return FlywheelStoreBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FlywheelStoreBlockEntity> getBlockEntityType() {
        return Storage.flywheelEntity();
    }
}
