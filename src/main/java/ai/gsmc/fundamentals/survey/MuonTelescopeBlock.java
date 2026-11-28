package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.heat.ThermometerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The muon telescope looks up when set on a floor or hung under a ceiling, and into the wall it is set against. Paper prints its picture. */
public class MuonTelescopeBlock extends SurveyBlock {

    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 14, 16);

    public MuonTelescopeBlock(Properties properties) {
        super(properties, Survey::muonTelescopeEntity, MuonTelescopeBlockEntity::new, false);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(ThermometerBlock.FACING, face.getAxis().isVertical() ? Direction.UP : face.getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof MuonTelescopeBlockEntity telescope ? SurveyRecordItem.print(telescope.record(), stack, level, player)
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
