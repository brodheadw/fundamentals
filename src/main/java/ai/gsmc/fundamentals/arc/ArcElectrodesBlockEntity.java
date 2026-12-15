package ai.gsmc.fundamentals.arc;

import com.drmangotea.tfmg.content.electricity.base.ElectricBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The furnace's load on the grid: a heavy one while the arcs burn, next to nothing while it stands idle. */
public class ArcElectrodesBlockEntity extends ElectricBlockEntity implements com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation {
    public static final int MIN_VOLTS = 100;
    /** Ohms: arcing (about 3.6 kilowatts at 120 V), and standing idle. */
    public static final float ARCING = 4, IDLE = 5000;

    private boolean arcing;

    public ArcElectrodesBlockEntity(BlockPos pos, BlockState state) {
        super(ArcFurnace.electrodesEntity(), pos, state);
    }

    public boolean live() {
        return canWork() && getData().getVoltage() >= MIN_VOLTS;
    }

    void arcing(boolean now) {
        if (arcing == now) return;
        arcing = now;
        updateNextTick();
        sendData();
    }

    @Override
    public float resistance() {
        return arcing ? ARCING : IDLE;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int volts = getData().getVoltage();
        ai.gsmc.fundamentals.goggles.Readout.status(tooltip, getBlockState().getBlock().getName(), !live() ? "unpowered" : arcing ? "arcing" : "idle");
        ai.gsmc.fundamentals.goggles.Readout.bar(tooltip, "voltage", volts, 2 * MIN_VOLTS, volts >= MIN_VOLTS, volts + " V");
        if (!live()) ai.gsmc.fundamentals.goggles.Readout.needs(tooltip, "volts", MIN_VOLTS);
        return true;
    }
}
