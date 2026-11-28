package ai.gsmc.fundamentals.fission;

import ai.gsmc.fundamentals.content.nuclear.WasteCanisterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Corium: the core melted with its cladding and the vessel's steel into a black glassy rock that keeps itself hot with its own decay
 * heat for years. It burns what stands on it and irradiates what stands near it, as a waste canister does, until it is entombed.
 */
public class CoriumBlock extends WasteCanisterBlock {

    public CoriumBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully()) entity.hurt(level.damageSources().hotFloor(), 2.0F);
        super.stepOn(level, pos, state, entity);
    }
}
