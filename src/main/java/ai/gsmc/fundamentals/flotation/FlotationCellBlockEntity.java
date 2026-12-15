package ai.gsmc.fundamentals.flotation;

import ai.gsmc.fundamentals.roast.FluidPort;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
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
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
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
 * passes on. Each cell is a tank of blocks with a mechanical mixer on top for its impeller drive ({@link FlotationShape}), and
 * cells in a row are one bank. Each turning cell floats about half of what reaches it, so a longer bank recovers more, up to
 * what that mineral ever floats. The bank's first block holds its feed, reagents and concentrate.
 */
public class FlotationCellBlockEntity extends BlockEntity implements IHaveGoggleInformation {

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
    final FluidTank water = tank(8000, true);
    final FluidTank reagent = tank(2000, false);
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

    /** The block that holds the bank's stock: the bank's first block once it is whole, else this one. */
    FlotationCellBlockEntity root() {
        if (level == null) return this;
        FlotationShape shape = FlotationShape.of(level, worldPosition);
        return shape.formed() && level.getBlockEntity(shape.root()) instanceof FlotationCellBlockEntity root ? root : this;
    }

    /** Cells in this block's bank, turning or not. */
    public int length() {
        return level == null ? 0 : Math.max(0, FlotationShape.of(level, worldPosition).cells());
    }

    /** The share of a mineral a bank of {@code cells} floats: each cell takes half of what reaches it, up to the mineral's best. */
    public static double recovered(FlotationRecipe recipe, int cells) {
        return recipe.recovery() * (1 - Math.pow(0.5, cells));
    }

    Optional<RecipeHolder<FlotationRecipe>> recipe(ItemStack stack) {
        return level == null ? Optional.empty() : level.getRecipeManager().getRecipeFor(FlotationRecipe.TYPE, new SingleRecipeInput(stack), level);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FlotationCellBlockEntity cell) {
        // walls follow the bank as it is built; looked at once a second
        if (level.getGameTime() % 20 == Math.floorMod(pos.asLong(), 20)) {
            BlockState joined = ((FlotationCellBlock) state.getBlock()).joined(level, pos, state);
            if (joined != state) level.setBlock(pos, joined, Block.UPDATE_CLIENTS);
        }
        FlotationShape shape = FlotationShape.of(level, pos);
        if (!shape.formed() || !shape.root().equals(pos)) return;
        float total = 0;
        int turning = 0;
        for (float speed : shape.impellers(level)) {
            if (speed <= 0) continue;
            total += speed;
            turning++;
        }
        if (turning == 0) return;
        cell.work += total / turning;
        if (cell.work < WORK) return;
        cell.work -= WORK;
        cell.floatOne(turning);
    }

    private void floatOne(int cells) {
        for (int slot = 0; slot < feed.getSlots(); slot++) {
            ItemStack stack = feed.getStackInSlot(slot);
            FlotationRecipe recipe = stack.isEmpty() ? null : recipe(stack).map(RecipeHolder::value).orElse(null);
            if (recipe == null) continue;
            if (water.getFluidAmount() < recipe.water() || !reagent.getFluid().getFluid().isSame(recipe.collector()) || reagent.getFluidAmount() < recipe.reagent()) return;
            boolean rises = level.random.nextDouble() < recovered(recipe, cells);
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
        FlotationCellBlockEntity root = root();
        tooltip.add(Component.literal("    ").append(Component.translatable("block.fundamentals.flotation_cell")));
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

    void spill() {
        for (ItemStackHandler items : List.of(feed, froth)) {
            for (int slot = 0; slot < items.getSlots(); slot++) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(slot));
        }
    }

    void sendData() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("feed", feed.serializeNBT(registries));
        tag.put("froth", froth.serializeNBT(registries));
        tag.put("water", water.getFluid().saveOptional(registries));
        tag.put("reagent", reagent.getFluid().saveOptional(registries));
        tag.putFloat("work", work);
        tag.putInt("floated", floated);
        tag.putInt("sunk", sunk);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        feed.deserializeNBT(registries, tag.getCompound("feed"));
        froth.deserializeNBT(registries, tag.getCompound("froth"));
        water.setFluid(net.neoforged.neoforge.fluids.FluidStack.parseOptional(registries, tag.getCompound("water")));
        reagent.setFluid(net.neoforged.neoforge.fluids.FluidStack.parseOptional(registries, tag.getCompound("reagent")));
        work = tag.getFloat("work");
        floated = tag.getInt("floated");
        sunk = tag.getInt("sunk");
    }
}
