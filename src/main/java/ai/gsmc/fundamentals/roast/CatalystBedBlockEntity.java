package ai.gsmc.fundamentals.roast;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import javax.annotation.Nullable;

/**
 * One catalyst bed of a contact-process converter: a layer of vanadium pentoxide on a grid. Beds stacked are one converter; the
 * sulfur dioxide and air go in at the top and the trioxide comes out of the bottom. A bed cannot take the dioxide all the way, for
 * the reaction gives off heat and the hotter gas holds less trioxide at equilibrium, so a real converter cools the gas between beds
 * and each bed takes it further: about 63, 88, 95 and 97.5 per cent after one, two, three and four (King, Davenport and Moats,
 * Sulfuric Acid Manufacture). What is left goes up the stack. Below about 400 °C the catalyst does not strike at all: a burner
 * under the bottom bed lights it, and the reaction's own heat keeps it lit.
 */
public class CatalystBedBlockEntity extends ColumnBlockEntity {

    public static final double[] CONVERTED = {0.63, 0.88, 0.95, 0.975};
    public static final int STRIKE = 400;
    public static final int PERIOD = 10;
    /** mB of sulfur dioxide, and as much air, through the converter each period. */
    public static final int BATCH = 100;
    /** Degrees each batch's reaction adds to the beds: at full rate the converter settles near 550 °C. */
    public static final double EXOTHERM = 2;
    /** mB of gas a bed's charge of pentoxide converts before it is spent: one in fifty to a 500 mB run, as before. */
    public static final int LIFE = 25000;

    ItemStack catalyst = ItemStack.EMPTY;
    int wear;
    final FluidTank dioxide = tank(2000, stack -> stack.getFluid().isSame(Roast.sulfurDioxide()));
    final FluidTank air = tank(2000, stack -> stack.getFluid().isSame(Roast.air()));
    final FluidTank trioxide = tank(4000, stack -> stack.getFluid().isSame(Roast.sulfurTrioxide()));

    public CatalystBedBlockEntity(BlockPos pos, BlockState state) {
        super(Roast.catalystBedEntity(), pos, state);
    }

    private CatalystBedBlockEntity root() {
        return (CatalystBedBlockEntity) bottom();
    }

    /** The loaded beds the gas passes through, at most four. */
    int loaded() {
        CatalystBedBlockEntity root = root();
        int loaded = 0;
        for (int i = 0; i < height(); i++) {
            if (level.getBlockEntity(root.worldPosition.above(i)) instanceof CatalystBedBlockEntity bed && !bed.catalyst.isEmpty()) loaded++;
        }
        return Math.min(loaded, CONVERTED.length);
    }

    public double converted() {
        int loaded = loaded();
        return loaded == 0 ? 0 : CONVERTED[loaded - 1];
    }

    @Override
    void run() {
        double released = 0;
        if (++cooldown >= PERIOD) {
            cooldown = 0;
            double converted = converted();
            int made = (int) Math.round(BATCH * converted);
            if (celsius >= STRIKE && converted > 0 && dioxide.getFluidAmount() >= BATCH && air.getFluidAmount() >= BATCH && trioxide.getSpace() >= made) {
                dioxide.drain(BATCH, IFluidHandler.FluidAction.EXECUTE);
                air.drain(BATCH, IFluidHandler.FluidAction.EXECUTE);
                trioxide.fill(new FluidStack(Roast.sulfurTrioxide(), made), IFluidHandler.FluidAction.EXECUTE);
                wearBeds();
                released = EXOTHERM;
            }
        }
        heat(released);
    }

    private void wearBeds() {
        for (int i = 0; i < height(); i++) {
            if (!(level.getBlockEntity(worldPosition.above(i)) instanceof CatalystBedBlockEntity bed) || bed.catalyst.isEmpty()) continue;
            if ((bed.wear += BATCH) >= LIFE) {
                bed.wear = 0;
                bed.catalyst.shrink(1);
            }
            bed.changed();
        }
    }

    /** Each bed holds one charge of vanadium pentoxide. */
    @Override
    ItemStack accept(ItemStack stack, boolean simulate) {
        if (!catalyst.isEmpty() || !stack.is(Roast.vanadiumPentoxide())) return stack;
        if (!simulate) {
            catalyst = stack.copyWithCount(1);
            wear = 0;
            changed();
        }
        return stack.copyWithCount(stack.getCount() - 1);
    }

    public static IItemHandler items(CatalystBedBlockEntity bed, @Nullable Direction side) {
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) { return bed.catalyst; }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return bed.accept(stack, simulate); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return 1; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.is(Roast.vanadiumPentoxide()); }
        };
    }

    /** Dioxide and air in at the top; trioxide out of the bottom. */
    @Nullable
    public static IFluidHandler fluids(CatalystBedBlockEntity bed, @Nullable Direction side) {
        CatalystBedBlockEntity root = bed.root();
        boolean bottom = bed == root, top = bed.isTop();
        if (bottom && top) return new FluidPort(List.of(root.dioxide, root.air), root.trioxide, 0);
        return top ? FluidPort.in(root.dioxide, root.air) : bottom ? FluidPort.out(root.trioxide) : null;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CatalystBedBlockEntity root = root();
        tooltip.add(indent(Component.translatable(root.celsius >= STRIKE ? "goggles.fundamentals.converter.lit" : "goggles.fundamentals.converter.cold",
                (int) root.celsius, STRIKE)).withStyle(root.celsius >= STRIKE ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        tooltip.add(indent(Component.translatable("goggles.fundamentals.converter.beds", loaded(), String.format("%.1f", 100 * converted())))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(indent(Component.translatable(catalyst.isEmpty() ? "goggles.fundamentals.converter.bare" : "goggles.fundamentals.converter.charge",
                100 - 100 * wear / LIFE)).withStyle(catalyst.isEmpty() ? ChatFormatting.RED : ChatFormatting.GRAY));
        for (FluidTank tank : List.of(root.dioxide, root.air, root.trioxide)) tooltip.add(indent(held(tank)).withStyle(ChatFormatting.GRAY));
        return true;
    }

    void spill() {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), catalyst);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!catalyst.isEmpty()) tag.put("catalyst", catalyst.save(registries));
        tag.putInt("wear", wear);
        saveTank(tag, "dioxide", dioxide, registries);
        saveTank(tag, "air", air, registries);
        saveTank(tag, "trioxide", trioxide, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        catalyst = ItemStack.parseOptional(registries, tag.getCompound("catalyst"));
        wear = tag.getInt("wear");
        loadTank(tag, "dioxide", dioxide, registries);
        loadTank(tag, "air", air, registries);
        loadTank(tag, "trioxide", trioxide, registries);
    }
}
