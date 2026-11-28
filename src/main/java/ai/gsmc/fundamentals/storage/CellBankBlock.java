package ai.gsmc.fundamentals.storage;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** A cubic metre of racked cells of one chemistry; blocks of a kind join into a bank as Create's fluid tanks do. */
public class CellBankBlock extends Block implements IBE<CellBankBlockEntity> {

    public final Chemistry chemistry;
    private final Supplier<BlockEntityType<CellBankBlockEntity>> type;

    public CellBankBlock(Properties properties, Chemistry chemistry, Supplier<BlockEntityType<CellBankBlockEntity>> type) {
        super(properties);
        this.chemistry = chemistry;
        this.type = type;
    }

    BlockEntityType<CellBankBlockEntity> entityType() {
        return type.get();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (oldState.getBlock() == state.getBlock() || moved) return;
        withBlockEntityDo(level, pos, bank -> {
            bank.queueConnectivity();
            bank.onPlaced();
        });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (state.hasBlockEntity() && (state.getBlock() != newState.getBlock() || !newState.hasBlockEntity())
                && level.getBlockEntity(pos) instanceof CellBankBlockEntity bank) {
            level.removeBlockEntity(pos);
            ConnectivityHandler.splitMulti(bank);
            return;
        }
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CellBankBlockEntity bank ? bank.signal() : 0;
    }

    @Override
    public Class<CellBankBlockEntity> getBlockEntityClass() {
        return CellBankBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CellBankBlockEntity> getBlockEntityType() {
        return type.get();
    }
}
