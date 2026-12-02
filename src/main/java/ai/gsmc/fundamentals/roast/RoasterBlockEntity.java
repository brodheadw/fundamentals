package ai.gsmc.fundamentals.roast;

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
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;

/**
 * A fluid-bed roaster: a refractory-lined shaft with air blown up through a grate in its floor, so the concentrate in it boils
 * like a liquid. The bottom block is the bed and takes the air; the blocks above are the freeboard, where the fines finish burning,
 * and the gas leaves from the top. A burner under the bed lights it; once sulfide is burning, its own heat holds the bed, as a real
 * zinc roaster runs on its feed's sulfur with no fuel. Starve it and it cools until nothing in it will roast.
 */
public class RoasterBlockEntity extends ColumnBlockEntity {

    /** Ticks between items roasted: two a second. */
    public static final int PERIOD = 10;
    /**
     * Degrees one item's burning sulfur adds to the bed. At full feed the bed settles near 1,000 °C, where real zinc roasters run.
     * shortcut: every sulfide gives the same heat, where pyrite gives most and chalcopyrite least; give recipes their own if it matters.
     */
    public static final double EXOTHERM = 4;
    /** A bed needs a freeboard above it: the bed block and at least one more. */
    public static final int SHORTEST = 2;

    final ItemStackHandler feed = new ItemStackHandler(4) {
        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return recipe(stack).isPresent();
        }
    };
    final ItemStackHandler calcine = new ItemStackHandler(4) {
        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    final FluidTank air = tank(2000, stack -> stack.getFluid().isSame(Roast.air()));
    final FluidTank gas = tank(4000, stack -> stack.getFluid().isSame(Roast.sulfurDioxide()));

    public RoasterBlockEntity(BlockPos pos, BlockState state) {
        super(Roast.roasterEntity(), pos, state);
    }

    private RoasterBlockEntity root() {
        return (RoasterBlockEntity) bottom();
    }

    Optional<RecipeHolder<RoasterRecipe>> recipe(ItemStack stack) {
        return level == null ? Optional.empty() : level.getRecipeManager().getRecipeFor(RoasterRecipe.TYPE, new SingleRecipeInput(stack), level);
    }

    @Override
    void run() {
        double released = 0;
        if (++cooldown >= PERIOD) {
            cooldown = 0;
            if (height() >= SHORTEST && roastOne()) released = EXOTHERM;
        }
        heat(released);
    }

    private boolean roastOne() {
        for (int slot = 0; slot < feed.getSlots(); slot++) {
            ItemStack stack = feed.getStackInSlot(slot);
            RoasterRecipe recipe = stack.isEmpty() ? null : recipe(stack).map(RecipeHolder::value).orElse(null);
            if (recipe == null || celsius < recipe.celsius()) continue;
            // the air is what holds the bed up; without it the bed slumps and nothing roasts
            if (air.getFluidAmount() < recipe.air() || gas.getSpace() < recipe.sulfurDioxide()) return false;
            ItemStack result = recipe.result().copy();
            if (!ItemHandlerHelper.insertItem(calcine, result, true).isEmpty()) return false;
            feed.extractItem(slot, 1, false);
            air.drain(recipe.air(), IFluidHandler.FluidAction.EXECUTE);
            gas.fill(new FluidStack(Roast.sulfurDioxide(), recipe.sulfurDioxide()), IFluidHandler.FluidAction.EXECUTE);
            ItemHandlerHelper.insertItem(calcine, result, false);
            if (!recipe.byproduct().isEmpty() && level.random.nextFloat() < recipe.chance()) {
                ItemHandlerHelper.insertItem(calcine, recipe.byproduct().copy(), false);
            }
            return true;
        }
        return false;
    }

    @Override
    ItemStack accept(ItemStack stack, boolean simulate) {
        return ItemHandlerHelper.insertItem(root().feed, stack, simulate);
    }

    /** Concentrate goes in anywhere; calcine comes out of the bed. */
    @Nullable
    public static IItemHandler items(RoasterBlockEntity roaster, @Nullable Direction side) {
        RoasterBlockEntity root = roaster.root();
        return new IItemHandler() {
            @Override public int getSlots() { return root.feed.getSlots() + root.calcine.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) {
                return slot < root.feed.getSlots() ? root.feed.getStackInSlot(slot) : root.calcine.getStackInSlot(slot - root.feed.getSlots());
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return slot < root.feed.getSlots() ? root.feed.insertItem(slot, stack, simulate) : stack;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot < root.feed.getSlots() || roaster != root ? ItemStack.EMPTY : root.calcine.extractItem(slot - root.feed.getSlots(), amount, simulate);
            }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return slot < root.feed.getSlots() && root.feed.isItemValid(slot, stack); }
        };
    }

    /** Air is piped into the bed; the gas is drawn off the top. */
    @Nullable
    public static IFluidHandler fluids(RoasterBlockEntity roaster, @Nullable Direction side) {
        RoasterBlockEntity root = roaster.root();
        boolean bed = roaster == root, top = roaster.isTop();
        if (bed && top) return new FluidPort(List.of(root.air), root.gas, 0);
        return bed ? FluidPort.in(root.air) : top ? FluidPort.out(root.gas) : null;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        RoasterBlockEntity root = root();
        tooltip.add(indent(Component.translatable("goggles.fundamentals.roaster.bed", (int) root.celsius)).withStyle(ChatFormatting.GOLD));
        if (height() < SHORTEST) tooltip.add(indent(Component.translatable("goggles.fundamentals.roaster.freeboard")).withStyle(ChatFormatting.RED));
        tooltip.add(indent(held(root.air)).withStyle(ChatFormatting.GRAY));
        tooltip.add(indent(held(root.gas)).withStyle(ChatFormatting.GRAY));
        for (ItemStackHandler items : List.of(root.feed, root.calcine)) {
            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack stack = items.getStackInSlot(slot);
                if (!stack.isEmpty()) tooltip.add(indent(Component.translatable("kiln.fundamentals.holds", stack.getCount(), stack.getHoverName())).withStyle(ChatFormatting.GRAY));
            }
        }
        return true;
    }

    /** What the bed held spills when it is broken. */
    void spill() {
        for (ItemStackHandler items : List.of(feed, calcine)) {
            for (int slot = 0; slot < items.getSlots(); slot++) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(slot));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("feed", feed.serializeNBT(registries));
        tag.put("calcine", calcine.serializeNBT(registries));
        saveTank(tag, "air", air, registries);
        saveTank(tag, "gas", gas, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        feed.deserializeNBT(registries, tag.getCompound("feed"));
        calcine.deserializeNBT(registries, tag.getCompound("calcine"));
        loadTank(tag, "air", air, registries);
        loadTank(tag, "gas", gas, registries);
    }
}
