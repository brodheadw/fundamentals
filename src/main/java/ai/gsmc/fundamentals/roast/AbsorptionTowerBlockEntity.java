package ai.gsmc.fundamentals.roast;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;
import javax.annotation.Nullable;

/**
 * An absorption tower: a packed tower down which strong sulfuric acid trickles against the rising trioxide. Trioxide is never put
 * into water, which turns it to a fog of acid no scrubber catches; strong acid takes it up, and water is added to the circulating
 * acid to hold it near 98.5 per cent. So the tower makes acid only once it holds a heel of acid to circulate: prime it with
 * {@link #HEEL} mB, from the lead chamber's vat or anywhere else, and it keeps that much and gives up only what it makes.
 */
public class AbsorptionTowerBlockEntity extends ColumnBlockEntity {

    public static final int HEEL = 1000;
    public static final int PERIOD = 10;
    /** mB of trioxide, and as much water, taken up each period, for as much acid again. */
    public static final int BATCH = 100;

    final FluidTank trioxide = tank(1000, stack -> stack.getFluid().isSame(Roast.sulfurTrioxide()));
    final FluidTank water = tank(1000, stack -> stack.getFluid().isSame(net.minecraft.world.level.material.Fluids.WATER));
    final FluidTank acid = tank(4000, stack -> stack.getFluid().isSame(Roast.sulfuricAcid()));

    public AbsorptionTowerBlockEntity(BlockPos pos, BlockState state) {
        super(Roast.absorptionTowerEntity(), pos, state);
    }

    private AbsorptionTowerBlockEntity root() {
        return (AbsorptionTowerBlockEntity) bottom();
    }

    @Override
    void run() {
        if (++cooldown < PERIOD) return;
        cooldown = 0;
        if (acid.getFluidAmount() >= HEEL && trioxide.getFluidAmount() >= BATCH && water.getFluidAmount() >= BATCH && acid.getSpace() >= BATCH) {
            trioxide.drain(BATCH, IFluidHandler.FluidAction.EXECUTE);
            water.drain(BATCH, IFluidHandler.FluidAction.EXECUTE);
            acid.fill(new FluidStack(Roast.sulfuricAcid(), BATCH), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    /** Trioxide, water and priming acid go in on any side; acid comes out above the heel. */
    @Nullable
    public static IFluidHandler fluids(AbsorptionTowerBlockEntity tower, @Nullable Direction side) {
        AbsorptionTowerBlockEntity root = tower.root();
        return new FluidPort(List.of(root.trioxide, root.water, root.acid), root.acid, HEEL);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        AbsorptionTowerBlockEntity root = root();
        boolean primed = root.acid.getFluidAmount() >= HEEL;
        tooltip.add(indent(Component.translatable(primed ? "goggles.fundamentals.absorption_tower.primed" : "goggles.fundamentals.absorption_tower.dry", HEEL))
                .withStyle(primed ? ChatFormatting.GOLD : ChatFormatting.RED));
        for (FluidTank tank : List.of(root.trioxide, root.water, root.acid)) tooltip.add(indent(held(tank)).withStyle(ChatFormatting.GRAY));
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveTank(tag, "trioxide", trioxide, registries);
        saveTank(tag, "water", water, registries);
        saveTank(tag, "acid", acid, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadTank(tag, "trioxide", trioxide, registries);
        loadTank(tag, "water", water, registries);
        loadTank(tag, "acid", acid, registries);
    }
}
