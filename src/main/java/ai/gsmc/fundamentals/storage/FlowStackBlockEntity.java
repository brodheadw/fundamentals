package ai.gsmc.fundamentals.storage;

import ai.gsmc.fundamentals.goggles.Readout;
import ai.gsmc.fundamentals.separation.Separation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * A vanadium redox flow battery's cell stack. Stacks end to end along their axis are one line, wired in series; the tank at the
 * line's positive end holds the positive electrolyte and the tank at its negative end the negative, the same vanadium sulfate in both,
 * so the energy is in the tanks and the power in the stacks. The charge rides in the electrolyte: tanks mixed through, piping
 * electrolyte away takes its share of the charge, and fresh, discharged electrolyte piped in dilutes what is there.
 */
public class FlowStackBlockEntity extends StoreBlockEntity {

    public static final int MAX_STACKS = 8;
    /** 80 cells of 1.40 V at half charge (V(V)/V(IV) against V(III)/V(II) in sulfuric acid), so 112 V a stack. */
    public static final int CELLS = 80;
    public static final double FORMAL_VOLTS = 1.40, NERNST_VOLTS = 0.0514;
    /** A 30 kW stack, as Rongke's and Sumitomo's grid stacks are built. */
    public static final double STACK_WATTS = 30_000;
    /** 1.6 M vanadium, one electron, 1.4 V, between 15 and 85 % charge: 42 Wh in each litre (mB) of one side. */
    public static final double JOULES_PER_MB = 42 * 3600;
    public static final double LOW = 0.15, HIGH = 0.85, ROUND_TRIP = 0.75;

    private double energy, capacity;
    private int stacks = 1, positive, negative;
    private boolean held;

    public FlowStackBlockEntity(BlockPos pos, BlockState state) {
        super(Storage.flowStackEntity(), pos, state);
    }

    private Direction.Axis axis() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_AXIS);
    }

    private boolean inLine(BlockPos pos) {
        return level != null && level.getBlockEntity(pos) instanceof FlowStackBlockEntity other && other.axis() == axis();
    }

    /** How far this stack is from the start of its run of stacks; a run longer than a line starts the next line. */
    private int index() {
        Direction back = Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.NEGATIVE);
        int i = 0;
        for (BlockPos at = worldPosition.relative(back); inLine(at) && i < 256; at = at.relative(back)) i++;
        return i;
    }

    @Override
    public FlowStackBlockEntity head() {
        int back = index() % MAX_STACKS;
        if (back == 0) return this;
        return level.getBlockEntity(worldPosition.relative(Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.NEGATIVE), back))
                instanceof FlowStackBlockEntity head ? head : null;
    }

    @Override
    protected List<FlowStackBlockEntity> parts() {
        List<FlowStackBlockEntity> line = new ArrayList<>();
        Direction ahead = Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.POSITIVE);
        BlockPos at = worldPosition;
        while (line.size() < MAX_STACKS && level.getBlockEntity(at) instanceof FlowStackBlockEntity stack && stack.axis() == axis()) {
            line.add(stack);
            at = at.relative(ahead);
        }
        return line;
    }

    /** The electrolyte in the tank against this face, mB. */
    private int electrolyte(BlockPos tank, Direction face) {
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, tank, face);
        if (handler == null) return 0;
        int amount = 0;
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack fluid = handler.getFluidInTank(i);
            if (fluid.getFluid().isSame(Separation.fluid("vanadium_electrolyte"))) amount += fluid.getAmount();
        }
        return amount;
    }

    @Override
    public void tick() {
        if (level != null && !level.isClientSide && isHead()) {
            List<FlowStackBlockEntity> line = parts();
            stacks = line.size();
            Direction ahead = Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.POSITIVE);
            negative = electrolyte(worldPosition.relative(ahead.getOpposite()), ahead);
            positive = electrolyte(line.getLast().getBlockPos().relative(ahead), ahead.getOpposite());
            double now = Math.min(positive, negative) * JOULES_PER_MB;
            // electrolyte taken away carries its charge with it; fresh electrolyte comes discharged and only dilutes
            if (now < capacity) energy = capacity <= 0 ? 0 : energy * now / capacity;
            capacity = now;
        }
        super.tick();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level != null && !level.isClientSide && isHead()) held = parts().stream().anyMatch(stack -> level.hasNeighborSignal(stack.getBlockPos()));
    }

    @Override
    public double energy() {
        return energy;
    }

    @Override
    protected void setEnergy(double joules) {
        energy = joules;
        setChanged();
    }

    @Override
    public double capacity() {
        return capacity;
    }

    /** Each cell's open-circuit voltage follows Nernst: E = E°' + (2RT/F)·ln(s/(1−s)), s the share of the vanadium charged. */
    @Override
    public double volts() {
        double s = LOW + (HIGH - LOW) * soc();
        return stacks * CELLS * (FORMAL_VOLTS + NERNST_VOLTS * Math.log(s / (1 - s)));
    }

    @Override
    public double maxChargeWatts() {
        return capacity > 0 ? stacks * STACK_WATTS : 0;
    }

    @Override
    public double maxDischargeWatts() {
        return maxChargeWatts();
    }

    @Override
    public double efficiency() {
        return Math.sqrt(ROUND_TRIP);
    }

    @Override
    protected boolean held() {
        return held;
    }

    public int stacks() {
        return stacks;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putDouble("Energy", energy);
        tag.putDouble("Capacity", capacity);
        if (clientPacket) {
            tag.putInt("Stacks", stacks);
            tag.putInt("Positive", positive);
            tag.putInt("Negative", negative);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        energy = tag.getDouble("Energy");
        capacity = tag.getDouble("Capacity");
        if (clientPacket) {
            stacks = Math.max(1, tag.getInt("Stacks"));
            positive = tag.getInt("Positive");
            negative = tag.getInt("Negative");
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        FlowStackBlockEntity head = head();
        if (head == null) return false;
        readout(tooltip, getBlockState().getBlock().getName());
        tooltip.add(Readout.indent(Component.translatable("goggles.fundamentals.flow_stack.line", head.stacks, head.positive, head.negative)
                .withStyle(ChatFormatting.GRAY)));
        if (head.capacity <= 0) Readout.needs(tooltip, "electrolyte");
        return true;
    }
}
