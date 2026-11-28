package ai.gsmc.fundamentals.storage;

import ai.gsmc.fundamentals.goggles.Readout;
import com.drmangotea.tfmg.content.electricity.base.ElectricBlockEntity;
import com.drmangotea.tfmg.content.electricity.base.IElectric;
import com.drmangotea.tfmg.content.electricity.storage.AccumulatorBlockEntity;
import com.drmangotea.tfmg.content.electricity.utilities.converter.ConverterBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Electrical storage on The Factory's grid, as its accumulator behaves: a store charges while something on its network pushes a
 * higher voltage than its own, drawing as a load at no more than it can take, and gives power back at its own voltage when it is
 * the highest source and something draws. A redstone signal holds its output, as the accumulator's does. Only the head of a store
 * (a cell bank's controller, the first stack of a flow battery's line) does this; the rest are its wiring. Energy is in joules
 * and power in watts of real time, twenty ticks a second.
 */
public abstract class StoreBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation {

    public enum Mode { IDLE, CHARGING, DISCHARGING }

    /** What crossed its terminals last tick, watts. */
    protected double flow;
    protected Mode mode = Mode.IDLE;
    private int volts, sentSignal = -1, sinceUpdate;
    private double sentSoc = -1;

    protected StoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The block that holds the energy and speaks for the store on the grid. */
    public abstract StoreBlockEntity head();

    public boolean isHead() {
        return head() == this;
    }

    public abstract double energy();

    protected abstract void setEnergy(double joules);

    public abstract double capacity();

    /** Its terminal voltage now. */
    public abstract double volts();

    public abstract double maxChargeWatts();

    public abstract double maxDischargeWatts();

    /** One way: the square root of the round trip. */
    public abstract double efficiency();

    /** The share of its charge it keeps from one tick to the next. */
    protected double keptPerTick() {
        return 1;
    }

    /** A redstone signal on any of its blocks. */
    protected abstract boolean held();

    /** Every block of the store, for comparators; the head first. */
    protected abstract List<? extends StoreBlockEntity> parts();

    public double soc() {
        StoreBlockEntity head = head();
        double capacity = head == null ? 0 : head.capacity();
        return capacity <= 0 ? 0 : Math.clamp(head.energy() / capacity, 0, 1);
    }

    public int signal() {
        return (int) Math.round(soc() * 15);
    }

    public Mode mode() {
        StoreBlockEntity head = head();
        return head == null ? Mode.IDLE : head.mode;
    }

    public double flow() {
        StoreBlockEntity head = head();
        return head == null ? 0 : head.flow;
    }

    public boolean canPower() {
        return isHead() && getData().networkResistance > 0 && getData().getVoltage() <= Math.round(volts()) && energy() > 0 && !held()
                && maxDischargeWatts() > 0;
    }

    /** What it may take now: the surplus of its network's sources over everything else on it, as much as it can take, and no more than fills it. */
    public double chargeWatts() {
        if (!isHead() || getData().getVoltage() <= Math.round(volts()) || energy() >= capacity()) return 0;
        double others = 0;
        for (IElectric member : getOrCreateElectricNetwork().members) {
            if (!(member instanceof StoreBlockEntity || member instanceof AccumulatorBlockEntity || member instanceof ConverterBlockEntity)) {
                others += member.getPowerUsage();
            }
        }
        double room = (capacity() - energy()) * 20 / efficiency();
        return Math.max(0, Math.min(Math.min(getData().networkPowerGeneration - others, maxChargeWatts()), room));
    }

    @Override
    public float resistance() {
        if (!isHead() || canPower()) return 0;
        double watts = chargeWatts();
        return watts < 1 ? 0 : (float) (Math.pow(getData().getVoltage(), 2) / watts);
    }

    @Override
    public int voltageGeneration() {
        return canPower() ? (int) Math.round(volts()) : 0;
    }

    @Override
    public int powerGeneration() {
        return canPower() ? (int) Math.min(maxDischargeWatts(), Integer.MAX_VALUE) : 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || !isHead()) return;
        double energy = energy() * keptPerTick();
        Mode now;
        if (resistance() > 0 && canWork()) {
            flow = getPowerUsage();
            energy += flow / 20 * efficiency();
            now = Mode.CHARGING;
        } else if (canPower()) {
            int generation = getData().networkPowerGeneration;
            double usage = getNetworkPowerUsage();
            double out = generation <= 0 ? usage : Math.min(usage, powerGeneration() / (double) generation * usage);
            flow = -out;
            energy -= out / 20 / efficiency();
            now = out > 0 ? Mode.DISCHARGING : Mode.IDLE;
        } else {
            flow = 0;
            now = Mode.IDLE;
        }
        setEnergy(Math.clamp(energy, 0, capacity()));
        int v = (int) Math.round(volts());
        sinceUpdate++;
        // the grid recomputes its voltages and loads only when told to: on a change of mode at once, a drift in voltage or load each half second
        if (now != mode || (sinceUpdate >= 10 && (v != volts || now == Mode.CHARGING && Math.abs(chargeWatts() - flow) > 0.02 * flow + 1))) {
            mode = now;
            volts = v;
            sinceUpdate = 0;
            updateNextTick();
        }
        if (signal() != sentSignal) {
            sentSignal = signal();
            for (StoreBlockEntity part : parts()) {
                level.updateNeighbourForOutputSignal(part.getBlockPos(), part.getBlockState().getBlock());
            }
        }
        if (sinceUpdate % 10 == 0 && Math.abs(soc() - sentSoc) > 0.0025) {
            sentSoc = soc();
            sendData();
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket) {
            tag.putDouble("Flow", flow);
            tag.putInt("Mode", mode.ordinal());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket) {
            flow = tag.getDouble("Flow");
            mode = Mode.values()[Math.clamp(tag.getInt("Mode"), 0, Mode.values().length - 1)];
        }
    }

    /** The store's lines for the goggles: what it is doing, its charge, and what is flowing. */
    protected void readout(List<Component> tooltip, Component name) {
        StoreBlockEntity head = head();
        if (head == null) return;
        double soc = soc();
        Readout.status(tooltip, name, switch (head.mode) {
            case CHARGING -> "store_charging";
            case DISCHARGING -> "store_discharging";
            case IDLE -> head.capacity() <= 0 ? "store_dry" : soc >= 0.999 ? "store_full" : soc <= 0.001 ? "store_empty" : "store_idle";
        });
        Readout.bar(tooltip, "store_charge", soc, 1, soc > 0.2, Component.translatable("goggles.fundamentals.store.charge",
                Math.round(soc * 1000) / 10.0, Units.energy(head.energy()), Units.energy(head.capacity())));
        double limit = head.flow >= 0 ? head.maxChargeWatts() : head.maxDischargeWatts();
        Readout.bar(tooltip, "store_power", Math.abs(head.flow), limit, true, Component.translatable(
                head.flow > 0 ? "goggles.fundamentals.store.in" : head.flow < 0 ? "goggles.fundamentals.store.out" : "goggles.fundamentals.store.still",
                Units.power(Math.abs(head.flow)), Units.power(limit)));
        tooltip.add(Readout.indent(Component.translatable("goggles.fundamentals.store.terminals", Math.round(head.volts()),
                Units.power(head.maxChargeWatts()), Units.power(head.maxDischargeWatts()), Math.round(Math.pow(head.efficiency(), 2) * 100))
                .withStyle(net.minecraft.ChatFormatting.GRAY)));
        if (head.held()) Readout.needs(tooltip, "store_held");
    }
}
