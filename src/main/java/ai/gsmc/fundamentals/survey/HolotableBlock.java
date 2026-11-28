package ai.gsmc.fundamentals.survey;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A holotable tile. A Survey Record used on the table is shown over it; with an empty hand, the top steps the cut through the
 * hologram, a side turns it an eighth, and sneaking takes the record back.
 */
public class HolotableBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 12, 16);

    public HolotableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(HolotableBlock::new);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HolotableBlockEntity(pos, state);
    }

    /** The tile of this table that holds a record, if one does. */
    static HolotableBlockEntity holder(Level level, HolotableBlockEntity.Footprint table) {
        for (int x = 0; x < table.w(); x++) {
            for (int z = 0; z < table.d(); z++) {
                if (level.getBlockEntity(table.corner().offset(x, 0, z)) instanceof HolotableBlockEntity tile && !tile.stack().isEmpty()) return tile;
            }
        }
        return null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.get(SurveyRecord.COMPONENT) == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        HolotableBlockEntity.Footprint table = HolotableBlockEntity.footprint(level, pos);
        if (table == null) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.fundamentals.holotable.not_rectangle", HolotableBlockEntity.MAX)
                    .withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.FAIL;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        HolotableBlockEntity old = holder(level, table);
        if (old != null) player.getInventory().placeItemBackInInventory(old.take());
        if (level.getBlockEntity(table.corner()) instanceof HolotableBlockEntity corner) {
            corner.insert(stack);
            stack.consume(1, player);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        HolotableBlockEntity.Footprint table = HolotableBlockEntity.footprint(level, pos);
        HolotableBlockEntity holder = table == null ? null : holder(level, table);
        if (holder == null) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player.isSecondaryUseActive()) player.getInventory().placeItemBackInInventory(holder.take());
            else if (hit.getDirection() == Direction.UP) holder.stepCut();
            else holder.stepTurn();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HolotableBlockEntity tile) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), tile.stack());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
