package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.heat.ThermometerBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The spectrometer's bench: a sample in hand goes onto the stand; an empty hand takes back a sparked block, or reads out the last
 * assay. It faces whoever sets it down, its arc stand at their left.
 */
public class SpectrometerBlock extends SurveyBlock {

    public SpectrometerBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 10 : 0),
                Survey::spectrometerEntity, SpectrometerBlockEntity::new, false);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(ThermometerBlock.FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpectrometerBlockEntity spectrometer)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (Assay.of(stack) == null) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.fundamentals.spectrometer.unknown", stack.getHoverName())
                    .withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!spectrometer.insert(stack, player)) {
            player.displayClientMessage(Component.translatable("message.fundamentals.spectrometer.busy").withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.FAIL;
        }
        if (!SpectrometerBlockEntity.sparked(stack)) stack.consume(1, player);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof SpectrometerBlockEntity spectrometer && !spectrometer.burning() && !spectrometer.sample().isEmpty()) {
            if (!level.isClientSide) player.getInventory().placeItemBackInInventory(spectrometer.takeSample());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SpectrometerBlockEntity spectrometer) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), spectrometer.sample());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == Survey.spectrometerEntity() ? (BlockEntityTicker<T>) (BlockEntityTicker<SpectrometerBlockEntity>) SpectrometerBlockEntity::tick : null;
    }
}
