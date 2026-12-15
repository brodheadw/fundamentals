package ai.gsmc.fundamentals.arc;

import com.drmangotea.tfmg.content.electricity.base.IElectric;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The electrode mast: three graphite electrodes in their clamps, fed from The Factory's grid, standing on the middle of a furnace's roof. */
public class ArcElectrodesBlock extends Block implements IBE<ArcElectrodesBlockEntity> {
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

    public ArcElectrodesBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!oldState.is(this)) withBlockEntityDo(level, pos, IElectric::onPlaced);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockState(pos.below()).getBlock() instanceof ArcFurnaceBlock) || !level.getBlockState(pos.below(2)).getValue(ArcFurnaceBlock.LIT)) return;
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.05, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.05, 0);
        }
        if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.04, 0);
    }

    @Override
    public Class<ArcElectrodesBlockEntity> getBlockEntityClass() {
        return ArcElectrodesBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ArcElectrodesBlockEntity> getBlockEntityType() {
        return ArcFurnace.electrodesEntity();
    }
}
