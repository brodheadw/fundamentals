package ai.gsmc.fundamentals.arc;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/**
 * An electric arc furnace. Three graphite electrodes come down through the roof and strike arcs into the charge, which melts
 * at well over 1,600 °C without any fuel burnt for it: ferroalloys reduced with coke, steels made to grade, superalloys and magnet
 * alloys melted under argon. It runs the superheated mixer's metal recipes (any that make an ingot, a metal block or slag) from
 * the charge in its hearth, a heat at a time, while the electrode mast on its roof draws from the grid.
 */
public class ArcFurnaceBlockEntity extends BlockEntity implements IHaveGoggleInformation {
    /** Ticks for one heat, tap to tap. */
    public static final int HEAT_TICKS = 100;
    private static final TagKey<Item> INGOTS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "ingots"));
    private static final TagKey<Item> METAL_BLOCKS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "storage_blocks"));
    private static final ResourceLocation SLAG = ResourceLocation.fromNamespaceAndPath("tfmg", "slag");

    final ItemStackHandler charge = handler(9);
    final ItemStackHandler tapped = handler(4);
    final FluidTank[] gases = {tank(), tank()};
    final FluidTank offgas = tank();
    int progress;
    @Nullable ResourceLocation melting;

    public ArcFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ArcFurnace.shellEntity(), pos, state);
    }

    private ItemStackHandler handler(int slots) {
        return new ItemStackHandler(slots) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
    }

    private FluidTank tank() {
        return new FluidTank(4000) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
    }

    /** Whether the furnace melts this recipe: a superheated mix that makes a metal, or slag off one. */
    public static boolean melts(ProcessingRecipe<?, ?> recipe) {
        if (recipe.getRequiredHeat() != HeatCondition.SUPERHEATED) return false;
        for (ItemStack out : recipe.getRollableResultsAsItemStacks()) {
            if (out.is(INGOTS) || out.is(METAL_BLOCKS) || BuiltInRegistries.ITEM.getKey(out.getItem()).equals(SLAG)) return true;
        }
        return false;
    }

    private static net.minecraft.world.item.crafting.RecipeManager cachedFor;
    private static List<RecipeHolder<? extends ProcessingRecipe<?, ?>>> cached = List.of();

    public static List<RecipeHolder<? extends ProcessingRecipe<?, ?>>> recipes(Level level) {
        // read once per recipe reload
        if (cachedFor == level.getRecipeManager()) return cached;
        List<RecipeHolder<? extends ProcessingRecipe<?, ?>>> found = new ArrayList<>();
        for (RecipeHolder<?> holder : level.getRecipeManager().getAllRecipesFor(AllRecipeTypes.MIXING.getType())) {
            if (holder.value() instanceof ProcessingRecipe<?, ?> recipe && melts(recipe)) {
                @SuppressWarnings("unchecked") RecipeHolder<? extends ProcessingRecipe<?, ?>> typed = (RecipeHolder<? extends ProcessingRecipe<?, ?>>) holder;
                found.add(typed);
            }
        }
        cachedFor = level.getRecipeManager();
        return cached = found;
    }

    /** The furnace this block belongs to, at its core; this block while the furnace is not whole. */
    ArcFurnaceBlockEntity core() {
        if (level == null) return this;
        ArcFurnaceShape shape = ArcFurnaceShape.of(level, worldPosition);
        return shape.formed() && level.getBlockEntity(shape.core()) instanceof ArcFurnaceBlockEntity core ? core : this;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcFurnaceBlockEntity furnace) {
        ArcFurnaceShape shape = ArcFurnaceShape.of(level, pos);
        ArcFurnaceBlock.Part part = ArcFurnaceBlock.part(shape, pos);
        boolean core = part == ArcFurnaceBlock.Part.CORE;
        ArcElectrodesBlockEntity mast = core && level.getBlockEntity(shape.mast()) instanceof ArcElectrodesBlockEntity m ? m : null;
        boolean lit = mast != null && mast.live() && furnace.melt(level);
        if (mast != null) mast.arcing(lit);
        BlockState now = state.setValue(ArcFurnaceBlock.PART, part).setValue(ArcFurnaceBlock.LIT, lit);
        if (now != state) level.setBlock(pos, now, Block.UPDATE_CLIENTS);
    }

    /** One tick of arcing on whatever the charge makes; false when it makes nothing. */
    private boolean melt(Level level) {
        ProcessingRecipe<?, ?> recipe = null;
        // an idle furnace looks over its charge twice a second
        if (melting == null && level.getGameTime() % 10 != 0) return false;
        for (RecipeHolder<? extends ProcessingRecipe<?, ?>> holder : recipes(level)) {
            if (fits(holder.value(), true)) {
                recipe = holder.value();
                if (!holder.id().equals(melting)) {
                    melting = holder.id();
                    progress = 0;
                }
                break;
            }
        }
        if (recipe == null) {
            if (melting != null || progress != 0) {
                melting = null;
                progress = 0;
                sendData();
            }
            return false;
        }
        if (++progress < HEAT_TICKS) return true;
        progress = 0;
        fits(recipe, false);
        level.playSound(null, worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 1.0F, 0.6F);
        sendData();
        return true;
    }

    /** Whether the charge, gases and room to tap hold one heat of the recipe; taken and tapped too unless {@code simulate}. */
    boolean fits(ProcessingRecipe<?, ?> recipe, boolean simulate) {
        int[] used = new int[charge.getSlots()];
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            int slot = 0;
            while (slot < used.length && !(charge.getStackInSlot(slot).getCount() > used[slot] && ingredient.test(charge.getStackInSlot(slot)))) slot++;
            if (slot == used.length) return false;
            used[slot]++;
        }
        int[] drawn = new int[gases.length];
        for (SizedFluidIngredient fluid : recipe.getFluidIngredients()) {
            int tank = 0;
            while (tank < gases.length && !(fluid.ingredient().test(gases[tank].getFluid()) && gases[tank].getFluidAmount() - drawn[tank] >= fluid.amount())) tank++;
            if (tank == gases.length) return false;
            drawn[tank] += fluid.amount();
        }
        List<ItemStack> outputs = simulate ? recipe.getRollableResultsAsItemStacks() : recipe.rollResults(level.random);
        ItemStackHandler room = simulate ? copy(tapped) : tapped;
        for (ItemStack out : outputs) {
            if (!ItemHandlerHelper.insertItem(room, out.copy(), false).isEmpty() && simulate) return false;
        }
        for (FluidStack out : recipe.getFluidResults()) {
            if (offgas.fill(out.copy(), simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE) < out.getAmount() && simulate) return false;
        }
        if (simulate) return true;
        for (int slot = 0; slot < used.length; slot++) charge.extractItem(slot, used[slot], false);
        for (int tank = 0; tank < gases.length; tank++) gases[tank].drain(drawn[tank], IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    private static ItemStackHandler copy(ItemStackHandler from) {
        ItemStackHandler to = new ItemStackHandler(from.getSlots());
        for (int slot = 0; slot < from.getSlots(); slot++) to.setStackInSlot(slot, from.getStackInSlot(slot).copy());
        return to;
    }

    public ItemStack insert(ItemStack stack, boolean simulate) {
        return ItemHandlerHelper.insertItem(core().charge, stack, simulate);
    }

    /** The charge in at any block; what is tapped out of any. */
    public static IItemHandler items(ArcFurnaceBlockEntity block, @Nullable Direction side) {
        ArcFurnaceBlockEntity core = block.core();
        int in = core.charge.getSlots();
        return new IItemHandler() {
            @Override public int getSlots() { return in + core.tapped.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return slot < in ? core.charge.getStackInSlot(slot) : core.tapped.getStackInSlot(slot - in); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return slot < in ? core.charge.insertItem(slot, stack, simulate) : stack; }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return slot < in ? ItemStack.EMPTY : core.tapped.extractItem(slot - in, amount, simulate); }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return slot < in; }
        };
    }

    /** Argon, air or chlorine in at any block, each gas to a tank of its own; the off-gas drawn out of any. */
    public static IFluidHandler fluids(ArcFurnaceBlockEntity block, @Nullable Direction side) {
        ArcFurnaceBlockEntity core = block.core();
        return new IFluidHandler() {
            private FluidTank at(int index) { return index < core.gases.length ? core.gases[index] : core.offgas; }
            @Override public int getTanks() { return core.gases.length + 1; }
            @Override public FluidStack getFluidInTank(int index) { return at(index).getFluid(); }
            @Override public int getTankCapacity(int index) { return at(index).getCapacity(); }
            @Override public boolean isFluidValid(int index, FluidStack stack) { return index < core.gases.length; }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                for (FluidTank tank : core.gases) {
                    if (FluidStack.isSameFluidSameComponents(tank.getFluid(), resource)) return tank.fill(resource, action);
                }
                for (FluidTank tank : core.gases) {
                    if (tank.isEmpty()) return tank.fill(resource, action);
                }
                return 0;
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return FluidStack.isSameFluidSameComponents(resource, core.offgas.getFluid()) ? core.offgas.drain(resource.getAmount(), action) : FluidStack.EMPTY;
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return core.offgas.drain(maxDrain, action);
            }
        };
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        ArcFurnaceBlockEntity core = core();
        boolean whole = level != null && ArcFurnaceShape.of(level, worldPosition).formed();
        boolean lit = core.getBlockState().getValue(ArcFurnaceBlock.LIT);
        ai.gsmc.fundamentals.goggles.Readout.status(tooltip, getBlockState().getBlock().getName(), !whole ? "unbuilt" : lit ? "arcing" : "idle");
        if (!whole) {
            ai.gsmc.fundamentals.goggles.Readout.needs(tooltip, "arc_furnace");
            return true;
        }
        if (lit) ai.gsmc.fundamentals.goggles.Readout.bar(tooltip, "heat", core.progress, HEAT_TICKS, true, 100 * core.progress / HEAT_TICKS + "%");
        for (FluidTank tank : List.of(core.gases[0], core.gases[1], core.offgas)) {
            if (!tank.isEmpty()) tooltip.add(ai.gsmc.fundamentals.goggles.Readout.indent(Component.translatable("goggles.fundamentals.roast.tank",
                    tank.getFluidAmount(), tank.getCapacity(), tank.getFluid().getHoverName()).withStyle(net.minecraft.ChatFormatting.GRAY)));
        }
        for (ItemStackHandler items : List.of(core.charge, core.tapped)) {
            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack stack = items.getStackInSlot(slot);
                if (!stack.isEmpty()) tooltip.add(ai.gsmc.fundamentals.goggles.Readout.indent(Component.translatable("kiln.fundamentals.holds",
                        stack.getCount(), stack.getHoverName()).withStyle(net.minecraft.ChatFormatting.GRAY)));
            }
        }
        if (!lit && level != null && !(level.getBlockEntity(ArcFurnaceShape.of(level, worldPosition).mast()) instanceof ArcElectrodesBlockEntity)) {
            ai.gsmc.fundamentals.goggles.Readout.needs(tooltip, "electrodes");
        }
        return true;
    }

    void spill() {
        for (ItemStackHandler items : List.of(charge, tapped)) {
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
        tag.put("charge", charge.serializeNBT(registries));
        tag.put("tapped", tapped.serializeNBT(registries));
        for (int i = 0; i < gases.length; i++) tag.put("gas" + i, gases[i].getFluid().saveOptional(registries));
        tag.put("offgas", offgas.getFluid().saveOptional(registries));
        tag.putInt("progress", progress);
        if (melting != null) tag.putString("melting", melting.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge.deserializeNBT(registries, tag.getCompound("charge"));
        tapped.deserializeNBT(registries, tag.getCompound("tapped"));
        for (int i = 0; i < gases.length; i++) gases[i].setFluid(FluidStack.parseOptional(registries, tag.getCompound("gas" + i)));
        offgas.setFluid(FluidStack.parseOptional(registries, tag.getCompound("offgas")));
        progress = tag.getInt("progress");
        melting = tag.contains("melting") ? ResourceLocation.tryParse(tag.getString("melting")) : null;
    }
}
