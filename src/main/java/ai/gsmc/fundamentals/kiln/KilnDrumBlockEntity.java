package ai.gsmc.fundamentals.kiln;

import com.drmangotea.tfmg.content.machinery.misc.firebox.FireboxBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * A length of kiln drum. Lengths in a row along one axis are one kiln, and rows side by side that fill a square cross-section
 * of up to three are one wide kiln ({@link KilnShape}); the end with a burner under it is the hot end, and
 * the turning drum walks its charge from the far end down to it, as a real kiln's tilt does. The burner heats the end it stands
 * under and the gas cools as it runs up the tube, so each length is {@link #DROP} degrees cooler than the one below it. A charge
 * roasts while it lies in lengths hot enough for its recipe, and the turn sets how long it lies there: a slow kiln roasts more.
 */
public class KilnDrumBlockEntity extends KineticBlockEntity {

    /** Items one length holds: a kiln runs a tenth full. */
    public static final int CAPACITY = 8;
    /** Degrees the gas loses for each length it climbs from the burner. */
    public static final int DROP = 150;
    /** Lengths in one kiln, at most. */
    public static final int LONGEST = 16;
    /** A lit firebox burns gas or oil, as real kilns do, and their flame clinkers cement at the hot end. */
    public static final int FIREBOX = 1500;
    /** A charge passes one length in TRANSIT / rpm ticks: 80 at 32 RPM. */
    public static final float TRANSIT = 2560;

    private final List<Charge> charges = new ArrayList<>();
    /** Read from a save made before girth gears were fitted by hand. */
    private boolean oldSave;

    private static final class Charge {
        ItemStack stack;
        float travel;
        int heat;

        Charge(ItemStack stack) {
            this.stack = stack;
        }
    }

    /** The kiln this length is in: the hot end, which way the charge walks toward it, and how far this length lies from it. */
    record Line(BlockPos hot, Direction flow, int distance, BlockPos feed, int celsius) {}

    public KilnDrumBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    Line line() {
        if (level == null) return null;
        KilnShape shape = KilnShape.of(level, worldPosition);
        int lowHeat = endHeat(shape, false), highHeat = endHeat(shape, true);
        if (lowHeat <= 0 && highHeat <= 0) return null;
        boolean towardLow = lowHeat >= highHeat;
        BlockPos hot = shape.end(worldPosition, !towardLow);
        Direction flow = Direction.fromAxisAndDirection(shape.axis(), towardLow ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
        int distance = Math.abs(shape.along(hot) - shape.along(worldPosition));
        return new Line(hot, flow, distance, shape.end(worldPosition, towardLow), Math.max(0, (towardLow ? lowHeat : highHeat) - DROP * distance));
    }

    /** A wide kiln is fired from under its bottom layer: the hottest fire under either end heats the whole tube. */
    private int endHeat(KilnShape shape, boolean high) {
        int best = 0;
        for (int side = 0; side < shape.size(); side++) {
            best = Math.max(best, burner(shape.at(high ? shape.length() - 1 : 0, side, 0)));
        }
        return best;
    }

    private int burner(BlockPos end) {
        return burnerCelsius(level.getBlockState(end.below()));
    }

    /** How hot a fire standing below makes what it heats: a lit firebox or a blaze burner by its level; anything else, nothing. */
    public static int burnerCelsius(BlockState below) {
        // a firebox only ever reads fading once lit; the fire it holds is a real gas or oil flame
        if (below.getBlock() instanceof FireboxBlock) return below.getValue(FireboxBlock.HEAT_LEVEL) == BlazeBurnerBlock.HeatLevel.NONE ? 0 : FIREBOX;
        if (!(below.getBlock() instanceof BlazeBurnerBlock)) return 0;
        return switch (BlazeBurnerBlock.getHeatLevelOf(below)) {
            case NONE -> 0;
            case SMOULDERING -> 250;
            case FADING -> 500;
            case KINDLED -> 1000;
            case SEETHING -> 1600;
        };
    }

    private int load() {
        return charges.stream().mapToInt(c -> c.stack.getCount()).sum();
    }

    /** Takes what fits at the feed end; anywhere else the drum is closed. */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        Line line = line();
        if (stack.isEmpty() || line == null || !line.feed().equals(worldPosition)) return stack;
        int room = Math.min(CAPACITY - load(), stack.getCount());
        if (room <= 0) return stack;
        if (!simulate) {
            charges.add(new Charge(stack.copyWithCount(room)));
            sendData();
        }
        return stack.copyWithCount(stack.getCount() - room);
    }

    @Override
    public void tick() {
        super.tick();
        if (oldSave && level != null && !level.isClientSide) {
            oldSave = false;
            fitOldGear();
        }
        if (level == null || level.isClientSide || charges.isEmpty()) return;
        Line line = line();
        float rpm = isOverStressed() ? 0 : Math.abs(getSpeed());
        if (line == null || rpm == 0) return;
        boolean changed = false;
        for (int i = 0; i < charges.size(); i++) {
            Charge charge = charges.get(i);
            RecipeHolder<KilnRecipe> recipe = level.getRecipeManager()
                    .getRecipeFor(KilnRecipe.TYPE, new SingleRecipeInput(charge.stack), level).orElse(null);
            if (recipe != null && line.celsius() >= recipe.value().celsius() && ++charge.heat >= recipe.value().ticks()) {
                List<ItemStack> results = recipe.value().results();
                int count = charge.stack.getCount();
                charge.stack = results.getFirst().copyWithCount(results.getFirst().getCount() * count);
                charge.heat = 0;
                for (ItemStack more : results.subList(1, results.size())) {
                    Charge made = new Charge(more.copyWithCount(more.getCount() * count));
                    made.travel = charge.travel;
                    charges.add(made);
                }
                changed = true;
            }
            charge.travel = Math.min(1, charge.travel + rpm / TRANSIT);
        }
        for (var it = charges.iterator(); it.hasNext(); ) {
            Charge charge = it.next();
            if (charge.travel < 1) continue;
            if (line.distance() == 0) {
                discharge(charge.stack, line.flow());
                it.remove();
                changed = true;
            } else if (level.getBlockEntity(worldPosition.relative(line.flow())) instanceof KilnDrumBlockEntity next
                    && next.load() + charge.stack.getCount() <= CAPACITY) {
                charge.travel = 0;
                next.charges.add(charge);
                next.sendData();
                it.remove();
                changed = true;
            }
        }
        if (changed) sendData();
    }

    /** Out of the hot end: into whatever stands against it, or onto the ground. */
    private void discharge(ItemStack stack, Direction flow) {
        BlockPos out = worldPosition.relative(flow);
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, out, flow.getOpposite());
        ItemStack left = handler == null ? stack : ItemHandlerHelper.insertItem(handler, stack, false);
        if (left.isEmpty()) return;
        Vec3 at = Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(flow.getNormal()).scale(0.75));
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, left);
        item.setDeltaMovement(Vec3.atLowerCornerOf(flow.getNormal()).scale(0.1));
        level.addFreshEntity(item);
    }

    /** Funnels, chutes and hoppers feed the kiln at its feed end; nothing is taken out but by the turn. */
    public static IItemHandler handler(KilnDrumBlockEntity drum, Direction side) {
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return drum.insert(stack, simulate); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return CAPACITY; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return true; }
        };
    }

    public List<ItemStack> contents() {
        return charges.stream().map(c -> c.stack).toList();
    }

    /** Every length across a wide kiln turns as one drum; a length with a girth gear round it meshes with its pinions. */
    @Override
    public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
        if (level == null) return neighbours;
        KilnShape shape = KilnShape.of(level, worldPosition);
        Direction.Axis axis = shape.axis();
        for (Direction side : Direction.values()) {
            if (side.getAxis() == axis) continue;
            BlockPos next = worldPosition.relative(side);
            if (shape.size() > 1 && shape.contains(next)) neighbours.add(next);
        }
        if (meshes()) neighbours.addAll(shape.pinions(worldPosition));
        return neighbours;
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo, BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
        if (level == null) return 0;
        KilnShape shape = KilnShape.of(level, worldPosition);
        if (target instanceof KilnDrumBlockEntity && shape.size() > 1 && shape.contains(target.getBlockPos())
                && shape.axis().choose(diff.getX(), diff.getY(), diff.getZ()) == 0) return 1;
        // as a large gear drives a small one: faster by the ratio of their teeth, the other way
        if (meshes() && meshesWith(target.getBlockPos(), stateTo)) return -ratio();
        return 0;
    }

    /** Whether a girth gear is fitted round this length's cross-section. */
    public boolean meshes() {
        return level != null && KilnShape.of(level, worldPosition).geared(level, worldPosition);
    }

    /** Turns of a pinion to one of the girth gear's. */
    public int ratio() {
        return level == null ? 1 : KilnShape.of(level, worldPosition).ratio();
    }

    /** A small cogwheel on the kiln's axis, at one of this length's pinion places, meets the girth gear's teeth. */
    public boolean meshesWith(BlockPos cog, BlockState cogState) {
        if (!ICogWheel.isSmallCog(cogState) || ((IRotate) cogState.getBlock()).getRotationAxis(cogState) != getBlockState().getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS)) return false;
        return KilnShape.of(level, worldPosition).pinions(worldPosition).contains(cog);
    }

    /**
     * Before girth gears were fitted by hand, one length in four of a narrow kiln, by world position, carried one: a kiln saved
     * then and driven through it by a small cogwheel on a diagonal gets the gear fitted, once, when it first ticks.
     */
    private void fitOldGear() {
        KilnShape shape = KilnShape.of(level, worldPosition);
        if (shape.size() != 1 || Math.floorMod(shape.axis().choose(worldPosition.getX(), 0, worldPosition.getZ()), 4) != 1) return;
        BlockState state = getBlockState();
        if (state.getValue(KilnDrumBlock.GEARED)) return;
        for (BlockPos cog : shape.pinions(worldPosition)) {
            if (meshesWith(cog, level.getBlockState(cog))) {
                level.setBlock(worldPosition, state.setValue(KilnDrumBlock.GEARED, true), 3);
                return;
            }
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        for (Charge charge : charges) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), charge.stack);
        charges.clear();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        ListTag list = new ListTag();
        for (Charge charge : charges) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", charge.stack.save(registries));
            entry.putFloat("Travel", charge.travel);
            entry.putInt("Heat", charge.heat);
            list.add(entry);
        }
        tag.put("Charges", list);
        if (!clientPacket) tag.putBoolean("FittedGears", true);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket) oldSave = !tag.contains("FittedGears");
        charges.clear();
        for (Tag entry : tag.getList("Charges", Tag.TAG_COMPOUND)) {
            CompoundTag charge = (CompoundTag) entry;
            ItemStack stack = ItemStack.parseOptional(registries, charge.getCompound("Item"));
            if (stack.isEmpty()) continue;
            Charge loaded = new Charge(stack);
            loaded.travel = charge.getFloat("Travel");
            loaded.heat = charge.getInt("Heat");
            charges.add(loaded);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        Line line = line();
        tooltip.add(Component.literal("    ").append(line == null
                ? Component.translatable("kiln.fundamentals.unfired").withStyle(ChatFormatting.GRAY)
                : Component.translatable("kiln.fundamentals.celsius", line.celsius()).withStyle(ChatFormatting.GOLD)));
        for (ItemStack stack : contents()) {
            tooltip.add(Component.literal("    ").append(Component.translatable("kiln.fundamentals.holds", stack.getCount(), stack.getHoverName()))
                    .withStyle(ChatFormatting.GRAY));
        }
        return true;
    }
}
