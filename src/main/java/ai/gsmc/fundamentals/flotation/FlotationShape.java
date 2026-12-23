package ai.gsmc.fundamentals.flotation;

import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A bank of flotation cells built from tank blocks: a box {@code width} across (2 to 4), {@code depth} high (2 to 4, as deep as a real cell is wide) and
 * a whole number of widths long, split into square cells along its length. {@code min} is its lowest corner; {@code along}
 * runs the length of the bank.
 */
public record FlotationShape(BlockPos min, Direction.Axis along, int width, int depth, int cells) {
    public static final int NARROWEST = 2, WIDEST = 4, SHALLOWEST = 2, DEEPEST = 4;

    private static final Map<Level, Map<BlockPos, FlotationShape>> CACHE = new WeakHashMap<>();
    private static final Map<Level, Long> CACHED_AT = new WeakHashMap<>();
    /** What a block outside any whole bank reads: a cell of one, which floats nothing. */
    private static final int NONE = 0;

    public boolean formed() {
        return cells > NONE;
    }

    public Direction.Axis across() {
        return along == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    private int coord(BlockPos pos, Direction.Axis axis) {
        return axis.choose(pos.getX(), pos.getY(), pos.getZ()) - axis.choose(min.getX(), min.getY(), min.getZ());
    }

    /** The long side the froth launder hangs on: north, or west for a bank running north and south. */
    public Direction launder() {
        return Direction.get(Direction.AxisDirection.NEGATIVE, across());
    }

    /** Whether a block of the bank stands along its launder side. */
    public boolean onLaunder(BlockPos pos) {
        return contains(pos) && coord(pos, across()) == 0;
    }

    /** Which cell of the bank a block stands in, counting from the bank's low end. */
    public int cell(BlockPos pos) {
        return coord(pos, along) / width;
    }

    /** The bank's first block, which holds its feed, reagents and concentrate. */
    public BlockPos root() {
        return min;
    }

    public boolean contains(BlockPos pos) {
        int a = coord(pos, along), s = coord(pos, across()), y = pos.getY() - min.getY();
        return a >= 0 && a < width * cells && s >= 0 && s < width && y >= 0 && y < depth;
    }

    /** Whether two blocks of the bank stand in the same cell, so no wall stands between them. */
    public boolean sameCell(BlockPos a, BlockPos b) {
        return contains(a) && contains(b) && cell(a) == cell(b);
    }

    /** The speeds of the mixers standing on each cell's top, as impellers; zero for a cell with none turning. */
    public float[] impellers(Level level) {
        float[] speeds = new float[Math.max(cells, 0)];
        for (int c = 0; c < cells; c++) {
            for (int a = 0; a < width; a++) {
                for (int s = 0; s < width; s++) {
                    BlockPos above = min.relative(along, c * width + a).relative(across(), s).above(depth);
                    if (level.getBlockEntity(above) instanceof MechanicalMixerBlockEntity mixer && !mixer.isOverStressed()) {
                        speeds[c] = Math.max(speeds[c], Math.abs(mixer.getSpeed()));
                    }
                }
            }
        }
        return speeds;
    }

    public static FlotationShape of(Level level, BlockPos pos) {
        Map<BlockPos, FlotationShape> cache = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        // a bank is worked out once a tick, then read by every block in it
        if (!Long.valueOf(level.getGameTime()).equals(CACHED_AT.get(level))) {
            cache.clear();
            CACHED_AT.put(level, level.getGameTime());
        }
        FlotationShape known = cache.get(pos);
        if (known != null) return known;
        List<BlockPos> found = new ArrayList<>();
        FlotationShape shape = box(level, pos, found);
        for (BlockPos member : found) cache.put(member, shape);
        cache.put(pos, shape);
        return shape;
    }

    private static FlotationShape box(Level level, BlockPos start, List<BlockPos> found) {
        int limit = WIDEST * WIDEST * DEEPEST * FlotationCellBlockEntity.LONGEST;
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(start));
        Set<BlockPos> seen = new HashSet<>(List.of(start));
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            found.add(at);
            if (found.size() > limit) return new FlotationShape(start, Direction.Axis.X, 1, 1, NONE);
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (seen.add(next) && level.getBlockState(next).getBlock() instanceof FlotationCellBlock) open.add(next);
            }
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : found) {
            minX = Math.min(minX, p.getX()); minY = Math.min(minY, p.getY()); minZ = Math.min(minZ, p.getZ());
            maxX = Math.max(maxX, p.getX()); maxY = Math.max(maxY, p.getY()); maxZ = Math.max(maxZ, p.getZ());
        }
        int dx = maxX - minX + 1, dz = maxZ - minZ + 1, depth = maxY - minY + 1;
        BlockPos min = new BlockPos(minX, minY, minZ);
        // the shorter side is a cell's width; the longer must hold whole cells
        Direction.Axis along = dx >= dz ? Direction.Axis.X : Direction.Axis.Z;
        int width = Math.min(dx, dz), length = Math.max(dx, dz);
        boolean whole = found.size() == dx * dz * depth && width >= NARROWEST && width <= WIDEST && depth >= SHALLOWEST && depth <= DEEPEST
                && length % width == 0 && length / width <= FlotationCellBlockEntity.LONGEST;
        return whole ? new FlotationShape(min, along, width, depth, length / width) : new FlotationShape(min, along, width, depth, NONE);
    }
}
