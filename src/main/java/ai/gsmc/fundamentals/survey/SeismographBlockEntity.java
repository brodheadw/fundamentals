package ai.gsmc.fundamentals.survey;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * An exploration seismograph, a field recorder of the kind Geometrics and ABEM build: up to {@link #CHANNELS} geophones planted
 * within {@link #SPREAD} blocks of it in a line or a grid are its channels, and a shot fired near the spread, a charge in a shot
 * hole, sends a pulse down that reflects wherever the acoustic impedance changes: off a cave's roof, a water or lava pocket, an
 * oil sand's bright spot, a dense ore body, a buried wall. Stacked under each geophone, the echoes make a section of the ground.
 * The geophone interval is the resolution, a cell to each; the depth is the lesser of what the charge's energy reaches, forty
 * blocks for a kilogram growing as its cube root, and twice the spread's length, past which the echoes cannot be told from the
 * direct wave. Confidence falls with depth, and in the shadow under a strong reflector, so deep cells blur and some go unseen.
 */
public class SeismographBlockEntity extends SurveyBlockEntity {

    public static final int CHANNELS = 48, SPREAD = 24, SHOT_RANGE = 16, SAMPLES = 64;
    /** Blocks of depth a kilogram of explosive images. */
    public static final double DEPTH_PER_KG = 40;

    private SurveyRecord record;
    private long lastShot = -1;
    /** One trace a channel, a byte a sample from the surface down, for the screen. */
    private byte[][] traces = new byte[0][];
    private double depth, kilograms;

    public SeismographBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.seismographEntity(), pos, state);
    }

    public SurveyRecord record() { return record; }
    public byte[][] traces() { return traces; }
    public double depth() { return depth; }

    @Override
    protected void read(ServerLevel level) {
        for (Disturbances.Event quake : Disturbances.since(level, Disturbances.Kind.QUAKE, SAMPLE)) {
            if (quake.time() <= lastShot || quake.pos().distSqr(worldPosition) > (double) (SPREAD + SHOT_RANGE) * (SPREAD + SHOT_RANGE)) continue;
            lastShot = quake.time();
            shoot(level, quake.pos(), Disturbances.tonnes(quake.size()) * 1000);
        }
    }

    public List<BlockPos> geophones(ServerLevel level) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-SPREAD, -6, -SPREAD), worldPosition.offset(SPREAD, 6, SPREAD))) {
            if (level.getBlockState(pos).is(Survey.geophone())) found.add(pos.immutable());
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(worldPosition)));
        return found.size() > CHANNELS ? found.subList(0, CHANNELS) : found;
    }

    /** A shot of {@code kg} of explosive at {@code source}: records the section under the spread, if the spread hears it. */
    public boolean shoot(ServerLevel level, BlockPos source, double kg) {
        List<BlockPos> phones = geophones(level);
        if (phones.size() < 4) return false;
        if (phones.stream().mapToDouble(p -> p.distSqr(source)).min().orElse(1e9) > SHOT_RANGE * SHOT_RANGE) return false;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE, top = Integer.MAX_VALUE;
        for (BlockPos p : phones) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
            top = Math.min(top, p.getY() - 1);
        }
        // the geophone interval: each phone's distance to its nearest neighbour, the median of them
        double[] nearest = phones.stream().mapToDouble(p -> phones.stream().filter(q -> q != p)
                .mapToDouble(q -> Math.hypot(p.getX() - q.getX(), p.getZ() - q.getZ())).min().orElse(1)).sorted().toArray();
        int cell = (int) Math.clamp(Math.round(nearest[nearest.length / 2]), 1, 8);
        double length = Math.hypot(maxX - minX, maxZ - minZ);
        depth = Math.min(DEPTH_PER_KG * Math.cbrt(Math.max(kg, 0)), 2 * length);
        depth = Math.min(depth, top - level.getMinBuildHeight() + 1);
        kilograms = kg;
        int sx = (maxX - minX) / cell + 1, sz = (maxZ - minZ) / cell + 1, sy = (int) Math.max(1, Math.floor(depth / cell));
        while ((long) sx * sy * sz > SurveyRecord.MAX_CELLS) sy--;
        BlockPos origin = new BlockPos(minX - cell / 2, top - sy * cell + 1, minZ - cell / 2);
        byte[] cells = new byte[sx * sy * sz];
        SurveyRecord made = new SurveyRecord(level.dimension(), origin, sx, sy, sz, cell, SurveyRecord.SEISMIC, cells);
        for (int z = 0; z < sz; z++) {
            for (int x = 0; x < sx; x++) {
                double shadow = 1;
                for (int y = sy - 1; y >= 0; y--) {
                    BlockPos corner = origin.offset(x * cell, y * cell, z * cell);
                    double below = (sy - 1 - y + 0.5) * cell;
                    double confidence = (1 - below / Math.max(depth, 1)) * shadow;
                    int[] tally = tally(level, corner, cell);
                    byte kind = majority(tally, cell * cell * cell);
                    cells[made.index(x, y, z)] = noisy(kind, tally[8], confidence, corner);
                    if (kind == Ground.VOID || kind == Ground.OIL || kind == Ground.LAVA || kind == Ground.WATER) shadow *= 0.85;
                }
            }
        }
        record = made;
        traces = traces(made, phones);
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        return true;
    }

    /** How many blocks of each class a cell holds, and in [8] the commonest ore band. */
    static int[] tally(ServerLevel level, BlockPos corner, int cell) {
        int[] tally = new int[9];
        int[] bands = new int[Ground.BANDS.length];
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(cell - 1, cell - 1, cell - 1))) {
            BlockState state = level.getBlockState(pos);
            byte kind = Ground.kind(state);
            tally[kind]++;
            if (kind == Ground.ORE) bands[Ground.band(state)]++;
        }
        for (int b = 1; b < bands.length; b++) if (bands[b] > bands[tally[8]]) tally[8] = b;
        return tally;
    }

    /** A reflector shows if it fills a third of the cell, the strongest first; otherwise the cell is the ground it mostly is. */
    static byte majority(int[] tally, int volume) {
        byte best = Ground.UNKNOWN;
        for (byte kind : new byte[]{Ground.OIL, Ground.LAVA, Ground.WATER, Ground.VOID, Ground.STRUCTURE, Ground.ORE}) {
            if (tally[kind] * 3 >= volume && (best == Ground.UNKNOWN || tally[kind] > tally[best])) best = kind;
        }
        if (best != Ground.UNKNOWN) return best;
        return tally[Ground.VOID] * 2 > volume ? Ground.VOID : Ground.ROCK;
    }

    /** Deep and shadowed cells are less sure, and the least sure lose a faint reflector to the rock about it or go unseen. */
    static byte noisy(byte kind, int band, double confidence, BlockPos at) {
        if (confidence <= 0.05) return Ground.UNKNOWN;
        double roll = (at.hashCode() * 0x9E3779B9L >>> 8 & 0xFFFF) / 65536.0;
        if (kind == Ground.ORE && band == 0 && roll > confidence + 0.3) kind = Ground.ROCK;
        int level = confidence > 0.75 ? 3 : confidence > 0.5 ? 2 : confidence > 0.25 ? 1 : 0;
        return SurveyRecord.pack(kind, level, kind == Ground.ORE ? band : 0);
    }

    /**
     * Each channel's trace: the reflectivity down the column under its geophone, (Z2 - Z1)/(Z2 + Z1) at each change, convolved
     * with a Ricker wavelet and gained back up with depth as a processed section is, scaled to a byte.
     */
    static byte[][] traces(SurveyRecord record, List<BlockPos> phones) {
        byte[][] out = new byte[phones.size()][];
        List<BlockPos> ordered = new ArrayList<>(phones);
        ordered.sort(Comparator.comparingInt((BlockPos p) -> p.getX()).thenComparingInt(BlockPos::getZ));
        for (int c = 0; c < ordered.size(); c++) {
            BlockPos phone = ordered.get(c);
            int x = Math.clamp((phone.getX() - record.origin().getX()) / record.cell(), 0, record.sizeX() - 1),
                    z = Math.clamp((phone.getZ() - record.origin().getZ()) / record.cell(), 0, record.sizeZ() - 1);
            int n = record.sizeY();
            double[] reflectivity = new double[n];
            double above = Ground.impedance(Ground.ROCK, 0);
            for (int k = 0; k < n; k++) {
                int y = n - 1 - k;
                byte kind = record.kind(x, y, z);
                double here = kind == Ground.UNKNOWN ? above : Ground.impedance(kind, record.band(x, y, z));
                reflectivity[k] = (here - above) / (here + above);
                above = here;
            }
            reflectivity[0] = 0;
            double[] trace = new double[SAMPLES];
            for (int s = 0; s < SAMPLES; s++) {
                double t = (double) s / SAMPLES * n, sum = 0;
                for (int k = 0; k < n; k++) {
                    double a = Math.PI * (t - k) / 1.2;
                    sum += reflectivity[k] * (1 - 2 * a * a) * Math.exp(-a * a);
                }
                trace[s] = sum;
            }
            byte[] bytes = new byte[SAMPLES];
            for (int s = 0; s < SAMPLES; s++) bytes[s] = (byte) Math.clamp(Math.round(trace[s] * 127), -127, 127);
            out[c] = bytes;
        }
        return out;
    }

    @Override
    public double fraction() {
        return record == null ? 0 : 1;
    }

    @Override
    protected void describe(List<Component> lines) {
        String key = "goggles.fundamentals.seismograph.";
        if (level instanceof ServerLevel server) {
            lines.add(Component.translatable(key + "spread", geophones(server).size(), CHANNELS).withStyle(ChatFormatting.GRAY));
        }
        if (record == null) {
            lines.add(Component.translatable(key + "waiting").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        lines.add(Component.translatable(key + "shot", String.format(Locale.ROOT, "%.1f", kilograms), String.format(Locale.ROOT, "%.0f", depth),
                record.cell()).withStyle(ChatFormatting.YELLOW));
        int oil = record.count(Ground.OIL), voids = record.count(Ground.VOID), ore = record.count(Ground.ORE);
        lines.add(Component.translatable(key + "found", voids, record.count(Ground.WATER) + record.count(Ground.LAVA), oil, ore, record.count(Ground.STRUCTURE))
                .withStyle(oil > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
    }

    @Override
    protected void save(CompoundTag tag) {
        tag.putLong("shot", lastShot);
        tag.putDouble("depth", depth);
        tag.putDouble("kg", kilograms);
        if (record != null) SurveyRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).result().ifPresent(t -> tag.put("record", t));
        CompoundTag channels = new CompoundTag();
        for (int c = 0; c < traces.length; c++) channels.putByteArray(Integer.toString(c), traces[c]);
        tag.put("traces", channels);
    }

    @Override
    protected void load(CompoundTag tag) {
        lastShot = tag.getLong("shot");
        depth = tag.getDouble("depth");
        kilograms = tag.getDouble("kg");
        record = tag.contains("record") ? SurveyRecord.CODEC.parse(NbtOps.INSTANCE, tag.get("record")).result().orElse(null) : null;
        CompoundTag channels = tag.getCompound("traces");
        traces = new byte[channels.size()][];
        for (int c = 0; c < traces.length; c++) traces[c] = channels.getByteArray(Integer.toString(c));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.remove("record");
        return tag;
    }
}
