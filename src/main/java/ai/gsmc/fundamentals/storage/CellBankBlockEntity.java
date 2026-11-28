package ai.gsmc.fundamentals.storage;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * One block of a cell bank: a cubic metre of racked modules. Blocks of one chemistry join as Create's tanks do, up to three by three
 * and eight high, into one bank whose controller, the lowest north-west block, speaks for it on the grid. Each block keeps its own
 * charge, as each module does; the bank's management system holds them level, so a block set into a charged bank shares its charge.
 */
public class CellBankBlockEntity extends StoreBlockEntity implements IMultiBlockEntityContainer {

    public static final int MAX_WIDTH = 3, MAX_HEIGHT = 8;

    protected BlockPos controller, lastKnownPos;
    protected boolean updateConnectivity = true;
    protected int width = 1, height = 1;
    /** This block's own charge, joules. */
    private double stored;
    /** The controller's sum of its blocks' charges, kept so as not to walk the bank every time; -1 until counted. On a client, the last sent. */
    private double total = -1;
    private boolean held;

    public CellBankBlockEntity(BlockPos pos, BlockState state) {
        super(((CellBankBlock) state.getBlock()).entityType(), pos, state);
    }

    public Chemistry chemistry() {
        return ((CellBankBlock) getBlockState().getBlock()).chemistry;
    }

    @Override
    public void tick() {
        if (lastKnownPos == null) {
            lastKnownPos = getBlockPos();
        } else if (!lastKnownPos.equals(worldPosition)) {
            removeController(true);
            lastKnownPos = worldPosition;
            return;
        }
        if (updateConnectivity) {
            updateConnectivity = false;
            if (level != null && !level.isClientSide && isController()) ConnectivityHandler.formMulti(this);
        }
        super.tick();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level != null && !level.isClientSide && isController()) {
            held = parts().stream().anyMatch(part -> level.hasNeighborSignal(part.getBlockPos()));
        }
    }

    public void queueConnectivity() {
        updateConnectivity = true;
    }

    // ---- the store ----------------------------------------------------------------------------------------------------------------

    @Override
    public StoreBlockEntity head() {
        return getControllerBE();
    }

    @Override
    protected List<CellBankBlockEntity> parts() {
        List<CellBankBlockEntity> parts = new ArrayList<>();
        if (level == null) return parts;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int z = 0; z < width; z++) {
                    if (ConnectivityHandler.partAt(getType(), level, worldPosition.offset(x, y, z)) instanceof CellBankBlockEntity part) parts.add(part);
                }
            }
        }
        return parts;
    }

    @Override
    public double energy() {
        if (!isController()) return 0;
        if (total < 0) total = parts().stream().mapToDouble(part -> part.stored).sum();
        return total;
    }

    @Override
    protected void setEnergy(double joules) {
        List<CellBankBlockEntity> parts = parts();
        for (CellBankBlockEntity part : parts) {
            part.stored = joules / parts.size();
            part.setChanged();
        }
        total = joules;
    }

    @Override
    public double capacity() {
        return chemistry().joules * width * width * height;
    }

    @Override
    public double volts() {
        return chemistry().layerVolts(capacity() <= 0 ? 0 : energy() / capacity()) * height;
    }

    @Override
    public double maxChargeWatts() {
        return chemistry().chargeC * capacity() / 3600;
    }

    @Override
    public double maxDischargeWatts() {
        return chemistry().dischargeC * capacity() / 3600;
    }

    @Override
    public double efficiency() {
        return chemistry().efficiency();
    }

    @Override
    protected double keptPerTick() {
        return chemistry().keptPerTick();
    }

    @Override
    protected boolean held() {
        return held;
    }

    // ---- the multiblock, as Create's item vault keeps it ------------------------------------------------------------------------

    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controller;
    }

    @Override
    @SuppressWarnings("unchecked")
    public CellBankBlockEntity getControllerBE() {
        if (isController()) return this;
        BlockEntity be = level == null ? null : level.getBlockEntity(controller);
        return be instanceof CellBankBlockEntity bank ? bank : null;
    }

    @Override
    public boolean isController() {
        return controller == null || worldPosition.equals(controller);
    }

    @Override
    public void setController(BlockPos controller) {
        if (level != null && level.isClientSide && !isVirtual()) return;
        if (controller.equals(this.controller)) return;
        this.controller = controller;
        total = -1;
        setChanged();
        sendData();
    }

    @Override
    public void removeController(boolean keepContents) {
        if (level == null || level.isClientSide) return;
        updateConnectivity = true;
        controller = null;
        width = height = 1;
        total = -1;
        updateNextTick();
        setChanged();
        sendData();
    }

    @Override
    public BlockPos getLastKnownPos() {
        return lastKnownPos;
    }

    @Override
    public void preventConnectivityUpdate() {
        updateConnectivity = false;
    }

    @Override
    public void notifyMultiUpdated() {
        total = -1;
        updateNextTick();
        setChanged();
        sendData();
    }

    @Override
    public Direction.Axis getMainConnectionAxis() {
        return Direction.Axis.Y;
    }

    @Override
    public int getMaxLength(Direction.Axis axis, int width) {
        return MAX_HEIGHT;
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void setHeight(int height) {
        this.height = height;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public void setWidth(int width) {
        this.width = width;
    }

    /** How far up the bank this block stands, from 0 at the bottom. */
    public int layer() {
        return worldPosition.getY() - getController().getY();
    }

    // ---- saving, and a block keeping its charge as an item ----------------------------------------------------------------------

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (updateConnectivity) tag.putBoolean("Uninitialized", true);
        if (lastKnownPos != null) tag.put("LastKnownPos", NbtUtils.writeBlockPos(lastKnownPos));
        if (!isController()) tag.put("Controller", NbtUtils.writeBlockPos(controller));
        if (isController()) {
            tag.putInt("Width", width);
            tag.putInt("Height", height);
        }
        tag.putDouble("Stored", stored);
        if (clientPacket && isController()) tag.putDouble("Total", energy());
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        BlockPos before = controller;
        int widthBefore = width, heightBefore = height;
        updateConnectivity = tag.contains("Uninitialized");
        lastKnownPos = tag.contains("LastKnownPos") ? NBTHelper.readBlockPos(tag, "LastKnownPos") : null;
        controller = tag.contains("Controller") ? NBTHelper.readBlockPos(tag, "Controller") : null;
        if (isController()) {
            width = Math.max(1, tag.getInt("Width"));
            height = Math.max(1, tag.getInt("Height"));
        }
        stored = tag.getDouble("Stored");
        total = clientPacket ? tag.getDouble("Total") : -1;
        boolean moved = before == null ? controller != null : !before.equals(controller);
        if (clientPacket && hasLevel() && (moved || widthBefore != width || heightBefore != height)) {
            level.setBlocksDirty(getBlockPos(), Blocks.AIR.defaultBlockState(), getBlockState());
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        CompoundTag tag = new CompoundTag();
        tag.putDouble("Stored", stored);
        components.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        CustomData data = components.get(DataComponents.CUSTOM_DATA);
        if (data != null) stored = Math.clamp(data.copyTag().getDouble("Stored"), 0, chemistry().joules);
        total = -1;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CellBankBlockEntity head = getControllerBE();
        if (head == null) return false;
        readout(tooltip, getBlockState().getBlock().getName());
        tooltip.add(ai.gsmc.fundamentals.goggles.Readout.indent(Component.translatable("goggles.fundamentals.cell_bank.size", head.width, head.width, head.height,
                Math.round(head.capacity() / 3600 / (head.chemistry().layerVolts() * head.height))).withStyle(net.minecraft.ChatFormatting.GRAY)));
        return true;
    }
}
