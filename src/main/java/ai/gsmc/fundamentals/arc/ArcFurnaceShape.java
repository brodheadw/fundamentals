package ai.gsmc.fundamentals.arc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A furnace is shell blocks filling a box {@link #WIDE} across and {@link #HIGH} high, and nothing more; {@code min} is its lowest corner. */
public record ArcFurnaceShape(BlockPos min, boolean formed) {
    public static final int WIDE = 3, HIGH = 2;

    /** The middle of the hearth, which holds the charge and draws the whole furnace. */
    public BlockPos core() {
        return min.offset(1, 0, 1);
    }

    /** Where the electrode mast stands: on the middle of the roof. */
    public BlockPos mast() {
        return min.offset(1, HIGH, 1);
    }

    public static ArcFurnaceShape of(Level level, BlockPos start) {
        int limit = WIDE * WIDE * HIGH;
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(start));
        Set<BlockPos> seen = new HashSet<>(List.of(start));
        int minX = start.getX(), minY = start.getY(), minZ = start.getZ(), maxX = minX, maxY = minY, maxZ = minZ, count = 0;
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            if (++count > limit) return new ArcFurnaceShape(start, false);
            minX = Math.min(minX, at.getX()); minY = Math.min(minY, at.getY()); minZ = Math.min(minZ, at.getZ());
            maxX = Math.max(maxX, at.getX()); maxY = Math.max(maxY, at.getY()); maxZ = Math.max(maxZ, at.getZ());
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                BlockPos next = at.relative(side);
                if (seen.add(next) && level.getBlockState(next).getBlock() instanceof ArcFurnaceBlock) open.add(next);
            }
        }
        boolean whole = count == limit && maxX - minX + 1 == WIDE && maxZ - minZ + 1 == WIDE && maxY - minY + 1 == HIGH;
        return new ArcFurnaceShape(new BlockPos(minX, minY, minZ), whole);
    }
}
