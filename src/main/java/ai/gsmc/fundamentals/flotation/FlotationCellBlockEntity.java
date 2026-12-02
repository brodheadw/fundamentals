package ai.gsmc.fundamentals.flotation;

import ai.gsmc.fundamentals.roast.FluidPort;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;

/**
 * One cell of a flotation bank: a tank of ground ore and water stirred by an impeller that draws air down its shaft and shears it
 * into bubbles, as Denver's and Wemco's self-aerating cells do, so no blower is needed. The collector oil coats the one mineral
 * wanted and makes it shun water; it rides the bubbles up into the froth and over the lip, and the rest of the rock sinks and
 * passes on. Cells in a row on one shaft are one bank. Each floats about half of what reaches it, so a longer bank recovers more,
 * up to what that mineral ever floats. The cell at the bank's west or north end holds the bank's feed, reagents and concentrate.
 */
public class FlotationCellBlockEntity extends KineticBlockEntity {

    /** Cells in one bank, at most. */
    public static final int LONGEST = 8;
    /** An item floats once the impellers have turned this many RPM-ticks: every 80 ticks at 32 RPM, 10 at 256. */
    public static final float WORK = 2560;

    final ItemStackHandler feed = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return recipe(stack).isPresent();
        }
    };
    final ItemStackHandler froth = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    final FluidTank water = tank(2000, true);
    final FluidTank reagent = tank(1000, false);
    float work;
    int floated, sunk;

    public FlotationCellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private FluidTank tank(int capacity, boolean isWater) {
        return new FluidTank(capacity, stack -> stack.getFluid().isSame(Fluids.WATER) == isWater) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
    }

    private Direction.Axis axis() {
        return getBlockState().getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS);
    }

    /** The cell at the bank's negative end. */
    FlotationCellBlockEntity root() {
        Direction back = Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.NEGATIVE);
        FlotationCellBlockEntity root = this;
        for (int i = 1; i < LONGEST && level != null; i++) {
            if (!(level.getBlockEntity(worldPosition.relative(back, i)) instanceof FlotationCellBlockEntity cell) || cell.axis() != axis()) break;
            root = cell;
        }
        return root;
    }

    public int length() {
        FlotationCellBlockEntity root = root();
        Direction ahead = Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.POSITIVE);
        int length = 1;
        while (length < LONGEST && level.getBlockEntity(root.worldPosition.relative(ahead, length)) instanceof FlotationCellBlockEntity cell && cell.axis() == axis()) length++;
        return length;
    }

    /** The share of a mineral a bank of {@code cells} floats: each cell takes half of what reaches it, up to the mineral's best. */
    public static double recovered(FlotationRecipe recipe, int cells) {
        return recipe.recovery() * (1 - Math.pow(0.5, cells));
    }

    Optional<RecipeHolder<FlotationRecipe>> recipe(ItemStack stack) {
        return level == null ? Optional.empty() : level.getRecipeManager().getRecipeFor(FlotationRecipe.TYPE, new SingleRecipeInput(stack), level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || root() != this) return;
        float rpm = isOverStressed() ? 0 : Math.abs(getSpeed());
        if (rpm == 0) return;
        work += rpm;
        if (work < WORK) return;
        work -= WORK;
        floatOne();
    }

    private void floatOne() {
        for (int slot = 0; slot < feed.getSlots(); slot++) {
            ItemStack stack = feed.getStackInSlot(slot);
            FlotationRecipe recipe = stack.isEmpty() ? null : recipe(stack).map(RecipeHolder::value).orElse(null);
            if (recipe == null) continue;
            if (water.getFluidAmount() < recipe.water() || !reagent.getFluid().getFluid().isSame(recipe.collector()) || reagent.getFluidAmount() < recipe.reagent()) return;
            boolean rises = level.random.nextDouble() < recovered(recipe, length());
            if (rises && !ItemHandlerHelper.insertItem(froth, recipe.result().copy(), true).isEmpty()) return;
            feed.extractItem(slot, 1, false);
            water.drain(recipe.water(), IFluidHandler.FluidAction.EXECUTE);
            reagent.drain(recipe.reagent(), IFluidHandler.FluidAction.EXECUTE);
            // what does not rise goes out with the tailings
            if (rises) {
                ItemHandlerHelper.insertItem(froth, recipe.result().copy(), false);
                floated++;
            } else {
                sunk++;
            }
            sendData();
            return;
        }
    }

    public ItemStack insert(ItemStack stack, boolean simulate) {
        return ItemHandlerHelper.insertItem(root().feed, stack, simulate);
    }

    /** Ground ore in at any cell; concentrate off any cell's lip. */
    public static IItemHandler items(FlotationCellBlockEntity cell, @Nullable Direction side) {
        FlotationCellBlockEntity root = cell.root();
        return new IItemHandler() {
            @Override public int getSlots() { return 4; }
            @Override public ItemStack getStackInSlot(int slot) { return slot < 2 ? root.feed.getStackInSlot(slot) : root.froth.getStackInSlot(slot - 2); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return slot < 2 ? root.feed.insertItem(slot, stack, simulate) : stack; }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return slot < 2 ? ItemStack.EMPTY : root.froth.extractItem(slot - 2, amount, simulate); }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return slot < 2 && root.feed.isItemValid(slot, stack); }
        };
    }

    /** Water and the collector oil in at any cell; a wrong oil can be drawn back out. */
    public static IFluidHandler fluids(FlotationCellBlockEntity cell, @Nullable Direction side) {
        FlotationCellBlockEntity root = cell.root();
        return new FluidPort(List.of(root.water, root.reagent), root.reagent, 0);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        FlotationCellBlockEntity root = root();
        int length = length();
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.fundamentals.flotation.bank", length,
                Math.round(100 * (1 - Math.pow(0.5, length))))).withStyle(ChatFormatting.GOLD));
        for (FluidTank tank : List.of(root.water, root.reagent)) {
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.fundamentals.roast.tank", tank.getFluidAmount(), tank.getCapacity(),
                    tank.isEmpty() ? Component.translatable("goggles.fundamentals.roast.empty") : tank.getFluid().getHoverName())).withStyle(ChatFormatting.GRAY));
        }
        if (root.floated + root.sunk > 0) {
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.fundamentals.flotation.record", root.floated, root.sunk)).withStyle(ChatFormatting.GRAY));
        }
        for (ItemStackHandler items : List.of(root.feed, root.froth)) {
            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack stack = items.getStackInSlot(slot);
                if (!stack.isEmpty()) tooltip.add(Component.literal("    ").append(Component.translatable("kiln.fundamentals.holds", stack.getCount(), stack.getHoverName())).withStyle(ChatFormatting.GRAY));
            }
        }
        return true;
    }

    @Override
    public void destroy() {
        super.destroy();
        for (ItemStackHandler items : List.of(feed, froth)) {
            for (int slot = 0; slot < items.getSlots(); slot++) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(slot));
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("feed", feed.serializeNBT(registries));
        tag.put("froth", froth.serializeNBT(registries));
        tag.put("water", water.getFluid().saveOptional(registries));
        tag.put("reagent", reagent.getFluid().saveOptional(registries));
        tag.putFloat("work", work);
        tag.putInt("floated", floated);
        tag.putInt("sunk", sunk);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        feed.deserializeNBT(registries, tag.getCompound("feed"));
        froth.deserializeNBT(registries, tag.getCompound("froth"));
        water.setFluid(net.neoforged.neoforge.fluids.FluidStack.parseOptional(registries, tag.getCompound("water")));
        reagent.setFluid(net.neoforged.neoforge.fluids.FluidStack.parseOptional(registries, tag.getCompound("reagent")));
        work = tag.getFloat("work");
        floated = tag.getInt("floated");
        sunk = tag.getInt("sunk");
    }
}
