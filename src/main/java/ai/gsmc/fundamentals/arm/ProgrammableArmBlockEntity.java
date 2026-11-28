package ai.gsmc.fundamentals.arm;

import ai.gsmc.fundamentals.goggles.Readout;
import ai.gsmc.fundamentals.mixin.ArmBlockEntityAccessor;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Create's mechanical arm holding sixteen programs, each its own set of points and selection mode. The redstone signal it
 * receives picks the program; an empty program leaves the arm idle. A change waits until the hand is empty, so an item in the
 * claw is always delivered by the program that picked it up.
 */
public class ProgrammableArmBlockEntity extends ArmBlockEntity {

    public static final int PROGRAMS = 16;

    private ListTag[] programs = programs(new ListTag());
    private final int[] modes = new int[PROGRAMS];
    private int active, signal;

    public ProgrammableArmBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int activeProgram() {
        return active;
    }

    public ListTag program(int index) {
        return programs[index];
    }

    private ArmBlockEntityAccessor arm() {
        return (ArmBlockEntityAccessor) this;
    }

    @Override
    public void tick() {
        if (level != null && !level.isClientSide && signal != active && arm().fundamentals$held().isEmpty()) switchTo(signal);
        super.tick();
    }

    private void switchTo(int program) {
        modes[active] = selectionMode.getValue();
        active = program;
        selectionMode.setValue(modes[active]);
        load();
        lastInputIndex = lastOutputIndex = -1;
        // an empty hand on its way to a source simply turns back
        arm().fundamentals$setPhase(Phase.SEARCH_INPUTS);
        arm().fundamentals$setTarget(-1);
        arm().fundamentals$setProgress(0);
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        setChanged();
        sendData();
    }

    private void load() {
        arm().fundamentals$setPoints(programs[active].copy());
        arm().fundamentals$setUpdatePoints(true);
    }

    // the signal picks the program; unlike Create's arm, it never locks the arm
    @Override
    public void redstoneUpdate() {
        if (level.isClientSide) return;
        int strength = level.getBestNeighborSignal(worldPosition);
        if (strength == signal) return;
        signal = strength;
        setChanged();
        sendData();
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        writePrograms(tag);
        tag.putInt("ActiveProgram", active);
        tag.putInt("Signal", signal);
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        writePrograms(tag);
    }

    private void writePrograms(CompoundTag tag) {
        tag.put("Programs", list(programs));
        tag.putIntArray("SelectionModes", modes);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        int before = active;
        super.read(tag, registries, clientPacket);
        programs = programs(tag.getList("Programs", Tag.TAG_LIST));
        int[] saved = tag.getIntArray("SelectionModes");
        System.arraycopy(saved, 0, modes, 0, Math.min(saved.length, PROGRAMS));
        active = Mth.clamp(tag.getInt("ActiveProgram"), 0, PROGRAMS - 1);
        signal = Mth.clamp(tag.getInt("Signal"), 0, PROGRAMS - 1);
        if (clientPacket && before != active) arm().fundamentals$setUpdatePoints(true);
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        for (ListTag program : programs) {
            for (Tag point : program) ArmInteractionPoint.transformPos((CompoundTag) point, transform);
        }
        load();
        notifyUpdate();
    }

    // the programs ride on the item with their points' positions in the world, so a broken arm set down again keeps them
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        ListTag[] absolute = new ListTag[PROGRAMS];
        for (int i = 0; i < PROGRAMS; i++) absolute[i] = shifted(programs[i], worldPosition);
        CompoundTag data = new CompoundTag();
        data.put("Programs", list(absolute));
        data.putInt("Editing", active);
        components.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        CustomData data = components.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;
        ListTag[] absolute = programs(data.copyTag().getList("Programs", Tag.TAG_LIST));
        for (int i = 0; i < PROGRAMS; i++) {
            programs[i] = shifted(absolute[i], BlockPos.ZERO.subtract(worldPosition));
            programs[i].removeIf(point -> !inRange(point, BlockPos.ZERO));
        }
        load();
    }

    static boolean inRange(Tag point, BlockPos arm) {
        return NBTHelper.readBlockPos((CompoundTag) point, "Pos").closerThan(arm, getRange());
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        Readout.status(tooltip, getBlockState().getBlock().getName(), signal == active ? "arm_program" : "arm_program_pending", active, signal);
        for (int i = 0; i < PROGRAMS; i++) {
            if (programs[i].isEmpty()) continue;
            tooltip.add(Readout.indent(Component.translatable("goggles.fundamentals.arm_program", i,
                    count(programs[i], ArmInteractionPoint.Mode.TAKE), count(programs[i], ArmInteractionPoint.Mode.DEPOSIT))
                    .withStyle(i == active ? ChatFormatting.WHITE : ChatFormatting.GRAY)));
        }
        return true;
    }

    /** Sixteen point lists from a list of lists, missing ones empty. */
    static ListTag[] programs(ListTag saved) {
        ListTag[] programs = new ListTag[PROGRAMS];
        for (int i = 0; i < PROGRAMS; i++) programs[i] = i < saved.size() ? saved.getList(i).copy() : new ListTag();
        return programs;
    }

    static ListTag list(ListTag[] programs) {
        ListTag list = new ListTag();
        for (ListTag program : programs) list.add(program.copy());
        return list;
    }

    static ListTag shifted(ListTag points, BlockPos by) {
        ListTag moved = new ListTag();
        for (Tag point : points) {
            CompoundTag copy = ((CompoundTag) point).copy();
            copy.put("Pos", NbtUtils.writeBlockPos(NBTHelper.readBlockPos(copy, "Pos").offset(by)));
            moved.add(copy);
        }
        return moved;
    }

    static int count(ListTag points, ArmInteractionPoint.Mode mode) {
        int n = 0;
        for (Tag point : points) {
            if (NBTHelper.readEnum((CompoundTag) point, "Mode", ArmInteractionPoint.Mode.class) == mode) n++;
        }
        return n;
    }
}
