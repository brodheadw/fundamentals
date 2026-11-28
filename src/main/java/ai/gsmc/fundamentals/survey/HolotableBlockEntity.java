package ai.gsmc.fundamentals.survey;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * A holotable tile. Tiles set side by side at one height make one table if together they fill a rectangle, up to {@link #MAX}
 * a side; a Survey Record set on any of them is held by the tile at its north-west corner, and its hologram floats over the
 * whole table, as large as the table allows. The cut steps a vertical plane in through the volume; the turn is in eighths.
 */
public class HolotableBlockEntity extends BlockEntity {

    public static final int MAX = 9, CUTS = 8;

    /** The table a tile is part of: its north-west tile and its extent east (w) and south (d), or none if it is not a rectangle. */
    public record Footprint(BlockPos corner, int w, int d) {}

    private ItemStack record = ItemStack.EMPTY;
    private int cut, turn;
    /** Client only: the mesh built from the record, and what it was built for. */
    public Object mesh;
    public int meshKey;
    public float shownTurn = Float.NaN;

    public HolotableBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.holotableEntity(), pos, state);
    }

    public ItemStack stack() { return record; }
    public SurveyRecord record() { return record.get(SurveyRecord.COMPONENT); }
    public int cut() { return cut; }
    public int turn() { return turn; }

    public static Footprint footprint(BlockGetter level, BlockPos pos) {
        Block table = level.getBlockState(pos).getBlock();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(pos.immutable());
        seen.add(pos.immutable());
        int minX = pos.getX(), maxX = pos.getX(), minZ = pos.getZ(), maxZ = pos.getZ();
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            minX = Math.min(minX, at.getX());
            maxX = Math.max(maxX, at.getX());
            minZ = Math.min(minZ, at.getZ());
            maxZ = Math.max(maxZ, at.getZ());
            if (seen.size() > MAX * MAX || maxX - minX >= MAX || maxZ - minZ >= MAX) return null;
            for (BlockPos next : new BlockPos[]{at.north(), at.south(), at.east(), at.west()}) {
                if (!seen.contains(next) && level.getBlockState(next).is(table)) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        int w = maxX - minX + 1, d = maxZ - minZ + 1;
        return seen.size() == w * d ? new Footprint(new BlockPos(minX, pos.getY(), minZ), w, d) : null;
    }

    /**
     * Blocks of hologram to a block of ground: the record fits the table's shorter side across its diagonal, so it clears the
     * edges as it turns, and stands no taller than one and a half times the table's longer side.
     */
    public static double scale(SurveyRecord record, int w, int d) {
        double sx = record.sizeX() * record.cell(), sy = record.sizeY() * record.cell(), sz = record.sizeZ() * record.cell();
        return Math.min(Math.min(w, d) * 0.9 / Math.hypot(sx, sz), 1.5 * Math.max(w, d) / sy);
    }

    /** Takes a record, handing back whatever it held. */
    public ItemStack insert(ItemStack stack) {
        ItemStack old = record;
        record = stack.copyWithCount(1);
        cut = 0;
        changed();
        return old;
    }

    public ItemStack take() {
        ItemStack old = record;
        record = ItemStack.EMPTY;
        changed();
        return old;
    }

    public void stepCut() {
        cut = (cut + 1) % CUTS;
        changed();
    }

    public void stepTurn() {
        turn = (turn + 1) % 8;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!record.isEmpty()) tag.put("record", record.save(registries));
        tag.putInt("cut", cut);
        tag.putInt("turn", turn);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        record = tag.contains("record") ? ItemStack.parseOptional(registries, tag.getCompound("record")) : ItemStack.EMPTY;
        cut = tag.getInt("cut");
        turn = tag.getInt("turn");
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
