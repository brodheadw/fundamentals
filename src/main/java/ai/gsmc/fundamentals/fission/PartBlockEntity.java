package ai.gsmc.fundamentals.fission;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** A cell of a plant, knowing which controller it belongs to. */
public class PartBlockEntity extends BlockEntity implements IHaveGoggleInformation {

    private BlockPos controller;

    public PartBlockEntity(BlockPos pos, BlockState state) {
        super(Fission.partEntity(), pos, state);
    }

    public void bind(BlockPos controller) {
        this.controller = controller.immutable();
        setChanged();
    }

    public PlantController controller() {
        return controller != null && level != null && level.getBlockEntity(controller) instanceof PlantController c ? c : null;
    }

    public String port() {
        PlantController c = controller();
        return c == null ? null : c.portAt(worldPosition);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        PlantController c = controller();
        return c != null && c.addToGoggleTooltip(tooltip, isPlayerSneaking);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (controller != null) tag.put("Controller", NbtUtils.writeBlockPos(controller));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controller = NbtUtils.readBlockPos(tag, "Controller").orElse(null);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
