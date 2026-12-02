package ai.gsmc.fundamentals.roast;

import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.function.Predicate;

/**
 * One block of an upright vessel. Blocks of a kind stacked on one another, up to {@link #TALLEST}, are one vessel; the bottom one
 * holds what the vessel holds and runs it. A vessel that reacts keeps its own heat: a burner under the bottom brings it up, the
 * reaction's heat keeps it there, and it loses toward the air with a time constant of {@link #HOLD} ticks.
 */
public abstract class ColumnBlockEntity extends BlockEntity implements IHaveGoggleInformation {

    public static final int TALLEST = 6;
    public static final double AMBIENT = 20;
    /** Ticks for a bed's excess heat over the air to fall by a factor of e: a refractory-lined vessel holds its heat for minutes. */
    public static final double HOLD = 2400;
    /** Ticks for a burner to bring a bed most of the way to its own heat. */
    public static final double PREHEAT = 100;

    double celsius = AMBIENT;
    int cooldown;
    boolean dirty;

    protected ColumnBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The bottom block of this vessel, which holds its contents and runs it. */
    public ColumnBlockEntity bottom() {
        ColumnBlockEntity bottom = this;
        for (int i = 1; i < TALLEST && level != null; i++) {
            if (!(level.getBlockEntity(worldPosition.below(i)) instanceof ColumnBlockEntity below) || below.getType() != getType()) break;
            bottom = below;
        }
        return bottom;
    }

    /** Blocks in the vessel, counted up from its bottom. */
    public int height() {
        ColumnBlockEntity bottom = bottom();
        int height = 1;
        while (height < TALLEST && level.getBlockEntity(bottom.worldPosition.above(height)) instanceof ColumnBlockEntity above && above.getType() == getType()) height++;
        return height;
    }

    public boolean isTop() {
        ColumnBlockEntity bottom = bottom();
        return worldPosition.getY() - bottom.worldPosition.getY() == height() - 1;
    }

    public double celsius() {
        return bottom().celsius;
    }

    /** One tick of the vessel, run on its bottom block. */
    abstract void run();

    /** What a hand, funnel or chute puts in at this block; the rest comes back. */
    ItemStack accept(ItemStack stack, boolean simulate) {
        return stack;
    }

    /** A bed's heat after one tick: drawn up by a hotter burner below, raised by what reacted, and losing toward the air. */
    void heat(double released) {
        int burner = KilnDrumBlockEntity.burnerCelsius(level.getBlockState(worldPosition.below()));
        double before = celsius;
        if (burner > celsius) celsius += (burner - celsius) / PREHEAT;
        celsius += released - (celsius - AMBIENT) / HOLD;
        if (Math.abs(celsius - before) > 1e-6) setChanged();
        if ((int) celsius != (int) before) dirty = true;
    }

    void changed() {
        setChanged();
        dirty = true;
    }

    FluidTank tank(int capacity, Predicate<FluidStack> valid) {
        return new FluidTank(capacity, valid) {
            @Override
            protected void onContentsChanged() {
                changed();
            }
        };
    }

    public static <T extends ColumnBlockEntity> void serverTick(Level level, BlockPos pos, BlockState state, T column) {
        if (column.bottom() == column) column.run();
        if (column.dirty && level.getGameTime() % 10 == 0) {
            column.dirty = false;
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    static MutableComponent indent(Component text) {
        return Component.literal("    ").append(text);
    }

    static Component held(FluidTank tank) {
        return Component.translatable("goggles.fundamentals.roast.tank", tank.getFluidAmount(), tank.getCapacity(),
                tank.isEmpty() ? Component.translatable("goggles.fundamentals.roast.empty") : tank.getFluid().getHoverName());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble("celsius", celsius);
        tag.putInt("cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        celsius = tag.contains("celsius") ? tag.getDouble("celsius") : AMBIENT;
        cooldown = tag.getInt("cooldown");
    }

    static void saveTank(CompoundTag tag, String key, FluidTank tank, HolderLookup.Provider registries) {
        tag.put(key, tank.getFluid().saveOptional(registries));
    }

    static void loadTank(CompoundTag tag, String key, FluidTank tank, HolderLookup.Provider registries) {
        tank.setFluid(FluidStack.parseOptional(registries, tag.getCompound(key)));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
