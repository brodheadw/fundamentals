package ai.gsmc.fundamentals.fission;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A cell of a plant: solid, unseen (the controller draws the whole plant), and standing in for its controller. Broken, it takes the
 * plant down and gives back the kit; a pipe at a port reaches the plant's tanks; a signal into it reaches the controller.
 */
public class PartBlock extends Block implements EntityBlock {

    public PartBlock(Properties properties) {
        super(properties);
    }

    static PlantController controller(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof PartBlockEntity part ? part.controller() : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PartBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            PlantController c = controller(level, pos);
            if (c != null && !c.dismantling()) c.dismantle(true);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        PlantController c = controller(level, pos);
        return c == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : c.use(player, hand, stack);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        PlantController c = controller(level, pos);
        if (c == null) return InteractionResult.PASS;
        ItemInteractionResult result = c.use(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return result.consumesAction() ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        PlantController c = controller(level, pos);
        if (c != null && !level.isClientSide) c.partSignal(pos, level.hasNeighborSignal(pos));
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        PlantController c = controller(level, pos);
        return c == null ? 0 : c.signal();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        PlantController c = controller(level, pos);
        return c == null ? ItemStack.EMPTY : new ItemStack(Fission.kit(c.plan().name()));
    }
}
