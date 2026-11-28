package ai.gsmc.fundamentals.air;

import ai.gsmc.fundamentals.heat.ThermometerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Fortin's barometer of 1800, Torricelli's tube made portable: a glass tube of mercury, its top sealed and empty, its foot in a
 * leather-bottomed cistern, in a brass case slotted to show the head of the column against the scale. It hangs on a wall, or
 * stands on a foot on the floor, facing whoever set it up.
 */
public class FortinBarometerBlock extends BarometerBlock {

    public static final BooleanProperty STANDING = BooleanProperty.create("standing");
    private static final Map<Direction, VoxelShape> WALL = new EnumMap<>(Direction.class), FLOOR = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            WALL.put(facing, rotated(facing, 5, 0, 12, 11, 16, 16));
            FLOOR.put(facing, rotated(facing, 3, 0, 5, 13, 16, 13));
        }
    }

    /** A box given facing north, turned to face another way. */
    private static VoxelShape rotated(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    public FortinBarometerBlock(Properties properties) {
        super(Barometer.FORTIN, properties);
        registerDefaultState(defaultBlockState().setValue(STANDING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STANDING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face == Direction.DOWN) return null;
        return face.getAxis().isHorizontal() ? defaultBlockState().setValue(ThermometerBlock.FACING, face)
                : defaultBlockState().setValue(ThermometerBlock.FACING, context.getHorizontalDirection().getOpposite()).setValue(STANDING, true);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(ThermometerBlock.FACING);
        return (state.getValue(STANDING) ? FLOOR : WALL).get(facing.getAxis().isHorizontal() ? facing : Direction.NORTH);
    }
}
