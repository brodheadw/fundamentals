package ai.gsmc.fundamentals.fission;

import com.drmangotea.tfmg.content.electricity.base.IElectric;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.function.Supplier;

/** A plant's controller block: it holds the plant's state and its renderer draws the whole plant. Placed only by its kit. */
public class PlantBlock<T extends SmartBlockEntity & PlantController> extends Block implements IBE<T> {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private final Class<T> type;
    private final Supplier<BlockEntityType<? extends T>> entity;

    public PlantBlock(Properties properties, Class<T> type, Supplier<BlockEntityType<? extends T>> entity) {
        super(properties);
        this.type = type;
        this.entity = entity;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        withBlockEntityDo(level, pos, be -> {
            if (be instanceof IElectric electric) electric.onPlaced();
        });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof PlantController c && !c.dismantling()) {
            c.dismantle(true);
        }
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof PlantController c ? c.use(player, hand, stack) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlantController c)) return InteractionResult.PASS;
        return c.use(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY).consumesAction() ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof PlantController c ? c.signal() : 0;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(Fission.kit(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath()));
    }

    @Override
    public Class<T> getBlockEntityClass() {
        return type;
    }

    @Override
    public BlockEntityType<? extends T> getBlockEntityType() {
        return entity.get();
    }
}
