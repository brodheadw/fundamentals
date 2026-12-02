package ai.gsmc.fundamentals.flotation;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A flotation cell: a tank with an impeller on a shaft along the bank, which passes the turn on to the next cell. */
public class FlotationCellBlock extends HorizontalAxisKineticBlock implements IBE<FlotationCellBlockEntity> {

    public FlotationCellBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(HORIZONTAL_AXIS);
    }

    // ground ore can be tipped in by hand, as well as by funnel or chute
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return onBlockEntityUseItemOn(level, pos, cell -> {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            ItemStack left = cell.insert(stack, false);
            if (left.getCount() == stack.getCount()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!player.getAbilities().instabuild) player.setItemInHand(hand, left);
            return ItemInteractionResult.SUCCESS;
        });
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<FlotationCellBlockEntity> getBlockEntityClass() {
        return FlotationCellBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FlotationCellBlockEntity> getBlockEntityType() {
        return Flotation.cellEntity();
    }
}
