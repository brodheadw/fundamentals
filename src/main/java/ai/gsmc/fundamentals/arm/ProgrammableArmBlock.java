package ai.gsmc.fundamentals.arm;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Create's arm block on our block entity, giving a comparator the program it is running. */
public class ProgrammableArmBlock extends ArmBlock {

    public ProgrammableArmBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntityType<? extends ArmBlockEntity> getBlockEntityType() {
        return ProgrammableArm.entity();
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ProgrammableArmBlockEntity arm ? arm.activeProgram() : 0;
    }
}
