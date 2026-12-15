package ai.gsmc.fundamentals.kiln;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The firing hood at a kiln's hot end: a steel housing round the open drum with the burner pipe through its back. What leaves
 * the drum falls through it to whatever stands below, as clinker drops from a hood into its cooler.
 */
public class KilnHoodBlock extends Block {
    /** The side the kiln's drum enters from. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public KilnHoodBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    // placed against a drum the hood opens toward it; otherwise toward the placer
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState next = context.getLevel().getBlockState(context.getClickedPos().relative(side));
            if (next.getBlock() instanceof KilnDrumBlock && next.getValue(KilnDrumBlock.HORIZONTAL_AXIS) == side.getAxis()) {
                return defaultBlockState().setValue(FACING, side);
            }
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // a lit kiln's flame shows in the hood's mouth
        BlockPos drum = pos.relative(state.getValue(FACING));
        if (!(level.getBlockState(drum).getBlock() instanceof KilnDrumBlock) || KilnDrumBlockEntity.burnerCelsius(level.getBlockState(drum.below())) <= 0) return;
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.45, z = pos.getZ() + 0.5 + facing.getStepZ() * 0.45;
        level.addParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5) * 0.3, pos.getY() + 0.4 + random.nextDouble() * 0.2,
                z + (random.nextDouble() - 0.5) * 0.3, -facing.getStepX() * 0.01, 0.01, -facing.getStepZ() * 0.01);
    }

    /** Whatever is put in falls through: into the inventory below, or out onto the ground under the hood. */
    public static IItemHandler handler(Level level, BlockPos pos) {
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return true; }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (stack.isEmpty() || simulate) return ItemStack.EMPTY;
                IItemHandler below = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(), Direction.UP);
                ItemStack left = below == null ? stack : ItemHandlerHelper.insertItem(below, stack, false);
                if (!left.isEmpty()) {
                    ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() - 0.2, pos.getZ() + 0.5, left.copy());
                    item.setDeltaMovement(0, -0.1, 0);
                    level.addFreshEntity(item);
                }
                return ItemStack.EMPTY;
            }
        };
    }
}
