package ai.gsmc.fundamentals.roast;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;
import javax.annotation.Nullable;

/** A pipe connection on a vessel: fills whichever inlet takes the fluid, and drains its outlet down to {@code keep}, never below. */
public record FluidPort(List<FluidTank> inlets, @Nullable FluidTank outlet, int keep) implements IFluidHandler {

    public static FluidPort in(FluidTank... inlets) {
        return new FluidPort(List.of(inlets), null, 0);
    }

    public static FluidPort out(FluidTank outlet) {
        return new FluidPort(List.of(), outlet, 0);
    }

    private FluidTank at(int index) {
        return index < inlets.size() ? inlets.get(index) : outlet;
    }

    @Override
    public int getTanks() {
        return inlets.size() + (outlet == null ? 0 : 1);
    }

    @Override
    public FluidStack getFluidInTank(int index) {
        return at(index).getFluid();
    }

    @Override
    public int getTankCapacity(int index) {
        return at(index).getCapacity();
    }

    @Override
    public boolean isFluidValid(int index, FluidStack stack) {
        return index < inlets.size() && inlets.get(index).isFluidValid(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        for (FluidTank tank : inlets) {
            if (tank.isFluidValid(resource)) return tank.fill(resource, action);
        }
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (outlet == null || !FluidStack.isSameFluidSameComponents(resource, outlet.getFluid())) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (outlet == null) return FluidStack.EMPTY;
        return outlet.drain(Math.min(maxDrain, Math.max(0, outlet.getFluidAmount() - keep)), action);
    }
}
