package ai.gsmc.fundamentals.fission;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.function.Predicate;

/** A tank behind a pipe port that pipes may only fill, or only drain; the plant itself moves fluid either way through {@link #put} and {@link #take}. */
public class PortTank extends FluidTank {

    private final boolean in;
    private final Runnable changed;

    public PortTank(int capacity, Predicate<FluidStack> valid, boolean in, Runnable changed) {
        super(capacity, valid);
        this.in = in;
        this.changed = changed;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return in ? super.fill(resource, action) : 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return in ? FluidStack.EMPTY : super.drain(resource, action);
    }

    @Override
    public FluidStack drain(int max, FluidAction action) {
        return in ? FluidStack.EMPTY : super.drain(max, action);
    }

    public int put(FluidStack stack) {
        return super.fill(stack, FluidAction.EXECUTE);
    }

    public FluidStack take(int amount) {
        return super.drain(amount, FluidAction.EXECUTE);
    }

    @Override
    protected void onContentsChanged() {
        changed.run();
    }
}
