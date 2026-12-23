package ai.gsmc.fundamentals.kiln;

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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** One length of a rotary kiln's drum: a steel tube lined with firebrick, turning on its long axis and passing the turn along. */
public class KilnDrumBlock extends HorizontalAxisKineticBlock implements IBE<KilnDrumBlockEntity> {
    /** A girth gear is fitted round this length's cross-section. */
    public static final BooleanProperty GEARED = BooleanProperty.create("geared");

    public KilnDrumBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(GEARED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(GEARED));
    }

    // a gear fitted or taken off changes what the length meshes with, so its network is worked out again
    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState) && oldState.getValue(GEARED) == newState.getValue(GEARED);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    // a charge can be shovelled in by hand at the feed end, as well as by funnel or chute
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (stack.is(Kiln.girthGear())) return fitGear(stack, level, pos, player);
        return onBlockEntityUseItemOn(level, pos, drum -> {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            ItemStack left = drum.insert(stack, false);
            if (left.getCount() == stack.getCount()) return ItemInteractionResult.FAIL;
            if (!player.getAbilities().instabuild) player.setItemInHand(hand, left);
            return ItemInteractionResult.SUCCESS;
        });
    }

    /** A girth gear goes round the whole cross-section of the kiln, one to a cross-section. */
    private static ItemInteractionResult fitGear(ItemStack stack, Level level, BlockPos pos, Player player) {
        KilnShape shape = KilnShape.of(level, pos);
        if (shape.geared(level, pos)) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        for (BlockPos at : shape.crossSection(pos)) level.setBlock(at, level.getBlockState(at).setValue(GEARED, true), 3);
        level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5F, 1.2F);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        // the gear comes off with the length (its loot drops it): the lengths it was round lose it too
        if (state.getValue(GEARED) && !newState.is(this)) ungear(level, pos, state.getValue(HORIZONTAL_AXIS));
        IBE.onRemove(state, level, pos, newState);
    }

    /** Takes the gear off every geared length joined to {@code pos} across the kiln. */
    private static void ungear(Level level, BlockPos pos, Direction.Axis axis) {
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(pos));
        Set<BlockPos> seen = new HashSet<>(open);
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                BlockState state = level.getBlockState(next);
                if (side.getAxis() == axis || !seen.add(next) || !(state.getBlock() instanceof KilnDrumBlock)
                        || state.getValue(HORIZONTAL_AXIS) != axis || !state.getValue(GEARED)) continue;
                level.setBlock(next, state.setValue(GEARED, false), 3);
                open.add(next);
            }
        }
    }

    @Override
    public Class<KilnDrumBlockEntity> getBlockEntityClass() {
        return KilnDrumBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends KilnDrumBlockEntity> getBlockEntityType() {
        return Kiln.drumEntity();
    }
}
