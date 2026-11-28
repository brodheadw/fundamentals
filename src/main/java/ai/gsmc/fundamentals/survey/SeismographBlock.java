package ai.gsmc.fundamentals.survey;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The field seismograph on the ground, its screen toward whoever set it down; paper prints its last section. */
public class SeismographBlock extends BenchBlock {

    public SeismographBlock(Properties properties) {
        super(properties, Survey::seismographEntity, SeismographBlockEntity::new, box(1, 0, 2, 15, 10, 14));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof SeismographBlockEntity recorder ? SurveyRecordItem.print(recorder.record(), stack, level, player)
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
