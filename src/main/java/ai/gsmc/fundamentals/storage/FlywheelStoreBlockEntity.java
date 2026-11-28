package ai.gsmc.fundamentals.storage;

import ai.gsmc.fundamentals.goggles.Readout;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * A steel flywheel on a slipping clutch. While its shaft is turned faster than the wheel, the clutch drags the wheel up to speed at
 * the torque it passes, the shaft paying for the slip as heat; once the wheel has caught up the clutch locks and the shaft carries
 * only the bearings. When the shaft is left to it, the locked wheel drives the shaft at its own speed, slowing as the load takes its
 * energy, E = ½Iω². Create's stress impact is read as newton-metres of torque, so a stress unit is a newton-metre at one RPM, π/30 W.
 */
public class FlywheelStoreBlockEntity extends GeneratingKineticBlockEntity {

    /**
     * The wheel as it is drawn, in steel at 7,850 kg/m³: a rim 0.875 m across, 0.625 m inside and 0.375 m wide, a web 0.125 m thick and
     * a hub 0.25 m across and 0.5 m long. 1,360 kg, nine tenths of its inertia in the rim.
     */
    private static final double RHO = 7850, RIM_OUT = 0.4375, RIM_IN = 0.3125, RIM_WIDTH = 0.375, WEB = 0.125, HUB = 0.125, HUB_LENGTH = 0.5;
    private static final double RIM_MASS = RHO * Math.PI * (RIM_OUT * RIM_OUT - RIM_IN * RIM_IN) * RIM_WIDTH,
            WEB_MASS = RHO * Math.PI * RIM_IN * RIM_IN * WEB, HUB_MASS = RHO * Math.PI * HUB * HUB * HUB_LENGTH;
    public static final double MASS = RIM_MASS + WEB_MASS + HUB_MASS;
    /** 142 kg m², so 51 kJ (14 Wh) at Create's top speed of 256 RPM. */
    public static final double INERTIA = RIM_MASS * (RIM_OUT * RIM_OUT + RIM_IN * RIM_IN) / 2 + WEB_MASS * RIM_IN * RIM_IN / 2 + HUB_MASS * HUB * HUB / 2;
    /** The torque the clutch passes slipping, and the most the wheel gives back, N·m. */
    public static final double CLUTCH = 32;
    /** The bearings' drag: rolling friction 0.0015 on the wheel's weight at a 40 mm journal, 0.8 N·m. */
    public static final double BEARING = 0.0015 * MASS * 9.81 * 0.04;
    public static final double WATTS_PER_SU = Math.PI / 30;
    /** Seconds between steps of the speed it drives at: Create breaks a source that changes speed too often. */
    private static final int STEP = 20;

    private double rpm;
    private int generated, sinceStep, signal = -1;
    private float impact;
    /** Client only: the wheel's angle, degrees. */
    private float angle, lastAngle;
    /** Joules taken from the shaft and given to it, for the goggles and the tests. */
    private double taken, given;

    public FlywheelStoreBlockEntity(BlockPos pos, BlockState state) {
        super(Storage.flywheelEntity(), pos, state);
    }

    public double rpm() {
        return rpm;
    }

    public double energy() {
        double w = rpm * Math.PI / 30;
        return 0.5 * INERTIA * w * w;
    }

    /** A comparator reads the wheel's share of the energy it holds at 256 RPM. */
    public int signal() {
        return (int) Math.round(Math.min(1, energy() / (0.5 * INERTIA * Math.pow(256 * Math.PI / 30, 2))) * 15);
    }

    public double taken() {
        return taken;
    }

    public double given() {
        return given;
    }

    /** The wheel's angle for rendering, degrees. */
    public float angle(float partialTick) {
        return lastAngle + (angle - lastAngle) * partialTick;
    }

    private boolean slipping() {
        float shaft = getSpeed();
        return hasSource() && shaft != 0 && (Math.signum(rpm) != Math.signum(shaft) || Math.abs(rpm) < Math.abs(shaft) - 0.5);
    }

    @Override
    public float getGeneratedSpeed() {
        return Math.abs(rpm) < 1 ? 0 : Math.round(rpm);
    }

    @Override
    public float calculateStressApplied() {
        float applied = hasSource() ? (float) (slipping() ? CLUTCH : BEARING) : 0;
        lastStressApplied = applied;
        return applied;
    }

    @Override
    public float calculateAddedStressCapacity() {
        float added = hasSource() ? 0 : (float) CLUTCH;
        lastCapacityProvided = added;
        return added;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (level.isClientSide) {
            lastAngle = angle;
            angle += (float) (rpm * 0.3);
            if (Math.abs(angle) > 3600) {
                angle %= 360;
                lastAngle = angle - (float) (rpm * 0.3);
            }
            return;
        }
        double dt = 1 / 20.0, w = rpm * Math.PI / 30;
        double torque = -Math.signum(rpm) * Math.min(BEARING, Math.abs(w) * INERTIA / dt);
        float shaft = getSpeed();
        if (hasSource() && shaft != 0) {
            double ws = shaft * Math.PI / 30;
            if (slipping()) {
                torque += Math.signum(shaft) * CLUTCH;
                taken += CLUTCH * Math.abs(ws) * dt;
            } else {
                // locked: the shaft carries the bearings and the wheel turns with it
                torque = 0;
                taken += BEARING * Math.abs(ws) * dt;
                rpm = shaft;
            }
        } else if (!hasSource() && generated != 0 && !isOverStressed()) {
            double load = Math.min(stress, capacity) / Math.abs(generated);
            torque -= Math.signum(rpm) * load;
            given += Math.min(stress, capacity) * WATTS_PER_SU * dt;
        }
        if (!(hasSource() && !slipping())) {
            double before = rpm;
            rpm += torque / INERTIA * dt * 30 / Math.PI;
            if (Math.signum(rpm) != Math.signum(before) && before != 0 && !hasSource()) rpm = 0;
        }
        float applied = calculateStressApplied();
        if (applied != impact && hasNetwork()) {
            impact = applied;
            getOrCreateNetwork().updateStressFor(this, applied);
            getOrCreateNetwork().updateStress();
        }
        sinceStep++;
        int speed = (int) getGeneratedSpeed();
        if (!hasSource() && speed != generated && (sinceStep >= STEP || speed == 0 || generated == 0)) {
            generated = speed;
            sinceStep = 0;
            updateGeneratedRotation();
        } else if (hasSource()) {
            generated = speed;
        }
        if (sinceStep % 10 == 0) sendData();
        int now = signal();
        if (now != signal) {
            signal = now;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putDouble("Rpm", rpm);
        tag.putInt("Generated", generated);
        tag.putDouble("Taken", taken);
        tag.putDouble("Given", given);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        rpm = tag.getDouble("Rpm");
        generated = tag.getInt("Generated");
        taken = tag.getDouble("Taken");
        given = tag.getDouble("Given");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        double full = 0.5 * INERTIA * Math.pow(256 * Math.PI / 30, 2);
        boolean driven = hasSource() && getSpeed() != 0;
        Readout.status(tooltip, getBlockState().getBlock().getName(), driven ? slipping() ? "flywheel_spinning_up" : "flywheel_locked"
                : Math.abs(rpm) >= 1 ? "flywheel_driving" : "flywheel_still");
        Readout.bar(tooltip, "flywheel_speed", Math.abs(rpm), 256, true, Math.round(Math.abs(rpm)) + " RPM");
        Readout.bar(tooltip, "store_charge", energy(), full, energy() > 0.2 * full,
                Component.translatable("goggles.fundamentals.store.charge", Math.round(energy() / full * 1000) / 10.0, Units.energy(energy()), Units.energy(full)));
        double watts = driven ? (slipping() ? CLUTCH : BEARING) * Math.abs(getSpeed()) * WATTS_PER_SU
                : !hasSource() && generated != 0 ? Math.min(stress, capacity) * WATTS_PER_SU : 0;
        tooltip.add(Readout.indent(Component.translatable(driven ? "goggles.fundamentals.flywheel.taking" : "goggles.fundamentals.flywheel.giving",
                Units.power(watts), Math.round(CLUTCH)).withStyle(ChatFormatting.GRAY)));
        return true;
    }
}
