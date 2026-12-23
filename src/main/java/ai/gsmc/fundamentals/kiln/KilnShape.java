package ai.gsmc.fundamentals.kiln;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The kiln a drum length belongs to. Lengths of one axis that fill a box whose cross-section is a square of one to three are
 * one wide kiln, as Create's tanks and vaults join; anything else is a row of single lengths. {@code min} is the box's lowest
 * corner, {@code size} its width and height, {@code length} its run along the axis.
 */
public record KilnShape(Direction.Axis axis, BlockPos min, int size, int length) {
    public static final int WIDEST = 3;

    private static final Map<Level, Map<BlockPos, KilnShape>> CACHE = new WeakHashMap<>();
    private static final Map<Level, Long> CACHED_AT = new WeakHashMap<>();

    /** The horizontal axis across the kiln. */
    public Direction.Axis across() {
        return axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    public int along(BlockPos pos) {
        return axis.choose(pos.getX(), pos.getY(), pos.getZ()) - axis.choose(min.getX(), min.getY(), min.getZ());
    }

    public BlockPos max() {
        return at(length - 1, size - 1, size - 1);
    }

    /** The length at {@code along} from the low end, {@code side} across and {@code up} above the bottom. */
    public BlockPos at(int along, int side, int up) {
        return min.relative(axis, along).relative(across(), side).above(up);
    }

    /** The same place across the kiln as {@code pos}, at the low ({@code high} false) or high end. */
    public BlockPos end(BlockPos pos, boolean high) {
        return pos.relative(axis, (high ? length - 1 : 0) - along(pos));
    }

    /** The length that draws its cross-section: the corner for a two-wide kiln, whose drum turns about a seam, else the middle. */
    public boolean draws(BlockPos pos) {
        int side = across().choose(pos.getX(), pos.getY(), pos.getZ()) - across().choose(min.getX(), min.getY(), min.getZ());
        int up = pos.getY() - min.getY();
        int at = size == 2 ? 0 : size / 2;
        return side == at && up == at;
    }

    public boolean contains(BlockPos pos) {
        BlockPos max = max();
        return pos.getX() >= min.getX() && pos.getX() <= max.getX() && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }

    /** Riding rings sit on every other length of a narrow kiln, by world position so the pattern stays put as a kiln grows. */
    public static boolean tyred(Direction.Axis axis, BlockPos pos) {
        return Math.floorMod(axis.choose(pos.getX(), 0, pos.getZ()), 2) == 0;
    }

    /** The lengths of the cross-section {@code pos} lies in: the ring a girth gear is fitted round. */
    public List<BlockPos> crossSection(BlockPos pos) {
        List<BlockPos> out = new ArrayList<>();
        for (int s = 0; s < size; s++) {
            for (int u = 0; u < size; u++) out.add(at(along(pos), s, u));
        }
        return out;
    }

    /** Whether a girth gear is fitted round the cross-section {@code pos} lies in. */
    public boolean geared(Level level, BlockPos pos) {
        for (BlockPos at : crossSection(pos)) {
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof KilnDrumBlock && state.getValue(KilnDrumBlock.GEARED)) return true;
        }
        return false;
    }

    /**
     * How many turns a small cogwheel makes to one of the girth gear's: its pitch circle over a small cogwheel's, rounded, which
     * tools/build_kiln_gears.py draws the gear's teeth to. A narrow kiln's gear is Create's large cogwheel.
     */
    public int ratio() {
        return size == 1 ? 2 : size == 2 ? 5 : 7;
    }

    /**
     * Where small cogwheels mesh with a girth gear round this length's cross-section, outside its ring. A narrow kiln's gear meets
     * them on the four diagonals, as a large cogwheel does; a wider ring is met from each outer corner length, two blocks out to the
     * side and one up or down, or one out and two up or down, which puts a cogwheel's teeth on the ring's.
     */
    public List<BlockPos> pinions(BlockPos pos) {
        List<BlockPos> out = new ArrayList<>();
        Direction.Axis across = across();
        if (size == 1) {
            for (int up : new int[] {-1, 1}) {
                for (int side : new int[] {-1, 1}) out.add(pos.above(up).relative(across, side));
            }
            return out;
        }
        int side = across.choose(pos.getX(), pos.getY(), pos.getZ()) - across.choose(min.getX(), min.getY(), min.getZ());
        int up = pos.getY() - min.getY();
        if ((side != 0 && side != size - 1) || (up != 0 && up != size - 1)) return out;
        int s = side == 0 ? -1 : 1, u = up == 0 ? -1 : 1;
        out.add(pos.relative(across, 2 * s).above(u));
        out.add(pos.relative(across, s).above(2 * u));
        return out;
    }

    private static boolean drum(Level level, BlockPos pos, Direction.Axis axis) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof KilnDrumBlock && state.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS) == axis;
    }

    public static KilnShape of(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof KilnDrumBlock)) return new KilnShape(Direction.Axis.X, pos, 1, 1);
        Map<BlockPos, KilnShape> cache = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        // a kiln is worked out once a tick, then read by every length in it
        if (!Long.valueOf(level.getGameTime()).equals(CACHED_AT.get(level))) {
            cache.clear();
            CACHED_AT.put(level, level.getGameTime());
        }
        KilnShape known = cache.get(pos);
        if (known != null) return known;
        Direction.Axis axis = state.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS);
        KilnShape shape = box(level, pos, axis);
        if (shape == null) shape = row(level, pos, axis);
        for (int a = 0; a < shape.length; a++) {
            for (int s = 0; s < shape.size; s++) {
                for (int u = 0; u < shape.size; u++) cache.put(shape.at(a, s, u), shape);
            }
        }
        return shape;
    }

    /** The full box this length's joined lengths fill, if they fill one with a square cross-section no wider than three. */
    private static KilnShape box(Level level, BlockPos start, Direction.Axis axis) {
        Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        int limit = WIDEST * WIDEST * KilnDrumBlockEntity.LONGEST;
        List<BlockPos> found = new ArrayList<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(start));
        java.util.Set<BlockPos> seen = new java.util.HashSet<>(List.of(start));
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            found.add(at);
            if (found.size() > limit) return null;
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (seen.add(next) && drum(level, next, axis)) open.add(next);
            }
        }
        int minA = Integer.MAX_VALUE, maxA = Integer.MIN_VALUE, minS = Integer.MAX_VALUE, maxS = Integer.MIN_VALUE, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (BlockPos p : found) {
            int a = axis.choose(p.getX(), p.getY(), p.getZ()), s = across.choose(p.getX(), p.getY(), p.getZ());
            minA = Math.min(minA, a); maxA = Math.max(maxA, a); minS = Math.min(minS, s); maxS = Math.max(maxS, s);
            minY = Math.min(minY, p.getY()); maxY = Math.max(maxY, p.getY());
        }
        int size = maxS - minS + 1, length = maxA - minA + 1;
        if (size != maxY - minY + 1 || size > WIDEST || length > KilnDrumBlockEntity.LONGEST || found.size() != size * size * length) return null;
        BlockPos min = axis == Direction.Axis.X ? new BlockPos(minA, minY, minS) : new BlockPos(minS, minY, minA);
        return new KilnShape(axis, min, size, length);
    }

    /** A plain row: the lengths of this axis in line with this one. */
    private static KilnShape row(Level level, BlockPos pos, Direction.Axis axis) {
        Direction down = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
        BlockPos low = pos;
        for (int i = 1; i < KilnDrumBlockEntity.LONGEST && drum(level, low.relative(down), axis); i++) low = low.relative(down);
        int length = 1;
        while (length < KilnDrumBlockEntity.LONGEST && drum(level, low.relative(axis, length), axis)) length++;
        return new KilnShape(axis, low, 1, length);
    }
}
