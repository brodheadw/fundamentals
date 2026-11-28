package ai.gsmc.fundamentals.fission;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a plant's blocks go: the cells each fills, drawn up by tools/paint_fission.py with its mesh, in the frame of a plant facing
 * north with its controller at the origin, and the cells its pipe ports are in. A plant is placed whole from its kit and taken down
 * whole: breaking any part of it gives the kit back.
 */
public final class Structure {

    public record Plan(String name, List<BlockPos> cells, Map<String, BlockPos> ports, int shellFromY, int lift) {
        public boolean shell(BlockPos cell) {
            return cell.getY() >= shellFromY;
        }
    }

    private static Map<String, Plan> plans;

    private Structure() {}

    public static Plan plan(String name) {
        if (plans == null) plans = load();
        return plans.get(name);
    }

    private static Map<String, Plan> load() {
        Map<String, Plan> out = new HashMap<>();
        try (Reader in = new InputStreamReader(Structure.class.getResourceAsStream("/data/fundamentals/fission/structures.json"), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
            for (var entry : root.entrySet()) {
                JsonObject plan = entry.getValue().getAsJsonObject();
                List<BlockPos> cells = new ArrayList<>();
                int lowest = 0;
                for (JsonElement cell : plan.getAsJsonArray("cells")) {
                    BlockPos pos = pos(cell);
                    cells.add(pos);
                    lowest = Math.min(lowest, pos.getY());
                }
                Map<String, BlockPos> ports = new LinkedHashMap<>();
                for (var port : plan.getAsJsonObject("ports").entrySet()) ports.put(port.getKey(), pos(port.getValue()));
                out.put(entry.getKey(), new Plan(entry.getKey(), List.copyOf(cells), ports, plan.get("shell_from_y").getAsInt(), -lowest));
            }
        } catch (Exception e) {
            throw new IllegalStateException("can't read the fission plants' structures", e);
        }
        return out;
    }

    private static BlockPos pos(JsonElement json) {
        var a = json.getAsJsonArray();
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }

    /** A cell of a plant facing north, turned to face {@code facing} and set at {@code origin}. */
    public static BlockPos place(BlockPos origin, Direction facing, BlockPos cell) {
        int x = cell.getX(), z = cell.getZ();
        return origin.offset(switch (facing) {
            case EAST -> -z;
            case SOUTH -> -x;
            case WEST -> z;
            default -> x;
        }, cell.getY(), switch (facing) {
            case EAST -> x;
            case SOUTH -> -z;
            case WEST -> -x;
            default -> z;
        });
    }

    /** The inverse: which cell of the north-facing plan a world position is. */
    public static BlockPos local(BlockPos origin, Direction facing, BlockPos pos) {
        int dx = pos.getX() - origin.getX(), dy = pos.getY() - origin.getY(), dz = pos.getZ() - origin.getZ();
        return switch (facing) {
            case EAST -> new BlockPos(dz, dy, -dx);
            case SOUTH -> new BlockPos(-dx, dy, -dz);
            case WEST -> new BlockPos(-dz, dy, dx);
            default -> new BlockPos(dx, dy, dz);
        };
    }

    /** The first cell that is in the way, or null if the plant fits. */
    public static BlockPos blocked(Level level, BlockPos origin, Direction facing, Plan plan) {
        if (!level.getBlockState(origin).canBeReplaced()) return origin;
        for (BlockPos cell : plan.cells()) {
            BlockPos pos = place(origin, facing, cell);
            if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) return pos;
        }
        return null;
    }

    /** Fills a plant's cells, its controller already set at {@code origin}. */
    public static void build(Level level, BlockPos origin, Direction facing, Plan plan) {
        BlockState part = Fission.part().defaultBlockState(), shell = Fission.shell().defaultBlockState();
        for (BlockPos cell : plan.cells()) {
            BlockPos pos = place(origin, facing, cell);
            level.setBlock(pos, plan.shell(cell) ? shell : part, Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(pos) instanceof PartBlockEntity be) be.bind(origin);
        }
    }

    /** Clears a plant's cells, leaving the controller to its caller. */
    public static void clear(Level level, BlockPos origin, Direction facing, Plan plan) {
        for (BlockPos cell : plan.cells()) {
            BlockPos pos = place(origin, facing, cell);
            BlockState state = level.getBlockState(pos);
            if (state.is(Fission.part()) || state.is(Fission.shell())) level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Whether every shell cell still stands; parts report their own removal. */
    public static boolean whole(Level level, BlockPos origin, Direction facing, Plan plan) {
        for (BlockPos cell : plan.cells()) {
            if (plan.shell(cell) && !level.getBlockState(place(origin, facing, cell)).is(Fission.shell())) return false;
        }
        return true;
    }

    /** The port a world position is, if it is one. */
    public static String port(BlockPos origin, Direction facing, Plan plan, BlockPos pos) {
        BlockPos cell = local(origin, facing, pos);
        for (var entry : plan.ports().entrySet()) if (entry.getValue().equals(cell)) return entry.getKey();
        return null;
    }
}
