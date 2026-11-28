package ai.gsmc.fundamentals.survey;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * A muon telescope, as the ScanPyramids team set in the Great Pyramid's Queen's chamber in 2016 and Tanaka's group set under
 * Asama: two planes of plastic scintillator, a photomultiplier on each, counting the cosmic-ray muons that cross both and so
 * knowing where in the sky each came from. Muons rain down at about one a square centimetre a minute, most steeply overhead as
 * cos² of the zenith angle, and lose about 2 MeV for every g/cm² of matter they cross, so fewer come through more rock. Counted
 * long enough, the shortfall in each direction gives the mass along it: a void lets more through than the rock about it, ore
 * fewer. It sees {@link #PIXELS}² directions across {@link #HALF_ANGLE}° either side of where it looks, up or into a wall, out
 * to {@link #RANGE} blocks; it cannot tell how far along a direction the void is, and it only sees by counting, so its picture is
 * snow at first and sharpens as the square root of the time. Nothing comes up from below.
 */
public class MuonTelescopeBlockEntity extends SurveyBlockEntity {

    public static final int PIXELS = 16, RANGE = 128, REMODEL = 30;
    public static final double HALF_ANGLE = 40, TILT = 30;
    /** Vertical intensity at sea level, per m², s and sr, giving about 1 /cm²/min through a level square metre. */
    static final double VERTICAL = 106, AREA = 1.0, EFFICIENCY = 0.9;
    /** The integral sea-level spectrum, N(>E) ∝ (E0 + E)^-γ in GeV, and the ionisation loss, 0.2 GeV a metre of water equivalent. */
    static final double E0 = 3, GAMMA = 1.7, LOSS = 0.2, ROCK = 2.67;

    private final int[] counts = new int[PIXELS * PIXELS];
    /** Per pixel, per second: what would arrive through rock of the country's density along the same path, and its length. */
    private final float[] rockRate = new float[PIXELS * PIXELS], path = new float[PIXELS * PIXELS];
    private float[] rate = new float[PIXELS * PIXELS];
    private long seconds;
    private int sinceModel = REMODEL;

    public MuonTelescopeBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.muonTelescopeEntity(), pos, state);
    }

    public long seconds() { return seconds; }
    public int counts(int i, int j) { return counts[i + PIXELS * j]; }

    /** The share of the open-sky flux that crosses {@code mwe} metres of water equivalent. */
    public static double survival(double mwe) {
        return Math.pow(E0 / (E0 + LOSS * mwe), GAMMA);
    }

    /**
     * Where the telescope's axis points: straight up, or for one set against a wall, into it and tilted {@link #TILT}° above level,
     * as the pyramid telescopes were, since almost nothing comes in flat.
     */
    public static Vec3 axis(Direction facing) {
        if (facing.getAxis().isVertical()) return new Vec3(0, 1, 0);
        double c = Math.cos(Math.toRadians(TILT));
        return new Vec3(facing.getStepX() * c, Math.sin(Math.toRadians(TILT)), facing.getStepZ() * c);
    }

    /** Pixel (i, j) as a direction: looking up, i runs east and j south; looking level, i to the right and j down from the top. */
    public static Vec3 direction(Direction facing, int i, int j) {
        double t = Math.tan(Math.toRadians(HALF_ANGLE)), u = ((i + 0.5) / PIXELS * 2 - 1) * t, v = ((j + 0.5) / PIXELS * 2 - 1) * t;
        if (facing.getAxis().isVertical()) return new Vec3(u, 1, v).normalize();
        Direction right = facing.getClockWise();
        double s = Math.sin(Math.toRadians(TILT)), c = Math.cos(Math.toRadians(TILT));
        Vec3 up = new Vec3(-facing.getStepX() * s, c, -facing.getStepZ() * s);
        return axis(facing).add(u * right.getStepX(), 0, u * right.getStepZ()).add(up.scale(-v)).normalize();
    }

    /** The muons a second each pixel should count: through what is there, and through plain rock along the same path. */
    void model(Level level) {
        Vec3 from = Vec3.atCenterOf(worldPosition);
        double t = Math.tan(Math.toRadians(HALF_ANGLE)), pixel = 2 * t / PIXELS;
        Vec3 axis = axis(facing());
        for (int j = 0; j < PIXELS; j++) {
            for (int i = 0; i < PIXELS; i++) {
                Vec3 dir = direction(facing(), i, j);
                int k = i + PIXELS * j;
                if (dir.y <= 0) {
                    rate[k] = rockRate[k] = path[k] = 0;
                    continue;
                }
                // the path through the ground runs from where the line first meets matter to where it last leaves it
                double mass = 0, first = -1, last = 0, step = 0.5;
                for (double s = 0.75; s < RANGE; s += step) {
                    Vec3 p = from.add(dir.scale(s));
                    if (p.y >= level.getMaxBuildHeight()) break;
                    double rho = Ground.density(level.getBlockState(BlockPos.containing(p)));
                    if (rho > 0) {
                        if (first < 0) first = s;
                        last = s;
                    }
                    mass += rho * step;
                }
                double length = first < 0 ? 0 : last - first + step;
                double cosZenith = dir.y, offAxis = Math.max(0, dir.dot(axis));
                double solid = pixel * pixel * Math.pow(offAxis, 3);
                double sky = VERTICAL * cosZenith * cosZenith * solid * AREA * offAxis * EFFICIENCY;
                rate[k] = (float) (sky * survival(mass));
                rockRate[k] = (float) (sky * survival(ROCK * length));
                path[k] = (float) length;
            }
        }
    }

    /** Counts for a stretch of time: each pixel a Poisson draw on its rate. Called a second at a time, and by tests for longer. */
    public void expose(ServerLevel level, long time) {
        if (sinceModel++ >= REMODEL) {
            model(level);
            sinceModel = 0;
        }
        RandomSource random = level.random;
        for (int k = 0; k < counts.length; k++) counts[k] += poisson(rate[k] * time, random);
        seconds += time;
    }

    static int poisson(double mean, RandomSource random) {
        if (mean <= 0) return 0;
        if (mean > 30) return (int) Math.max(0, Math.round(mean + Math.sqrt(mean) * random.nextGaussian()));
        double limit = Math.exp(-mean), p = 1;
        int n = -1;
        do {
            n++;
            p *= random.nextDouble();
        } while (p > limit);
        return n;
    }

    /** Counted over expected through plain rock: above one, less mass than rock along that line; below, more. NaN if unseen. */
    public double transmission(int i, int j) {
        int k = i + PIXELS * j;
        double expected = rockRate[k] * seconds;
        return expected <= 0 ? Double.NaN : counts[k] / expected;
    }

    /** The transmission's one-sigma error, from the count's Poisson spread. */
    public double error(int i, int j) {
        int k = i + PIXELS * j;
        double expected = rockRate[k] * seconds;
        return expected <= 0 ? Double.NaN : Math.sqrt(Math.max(counts[k], 1)) / expected;
    }

    /** Through open sky, with no rock in the way. */
    public boolean open(int i, int j) {
        return path[i + PIXELS * j] == 0 && rockRate[i + PIXELS * j] > 0;
    }

    public long total() {
        long n = 0;
        for (int c : counts) n += c;
        return n;
    }

    @Override
    protected void read(ServerLevel level) {
        expose(level, 1);
    }

    @Override
    public double fraction() {
        return Math.clamp(Math.log10(1 + total()) / 6, 0, 1);
    }

    /**
     * The picture as a record: a sheet one cell thick standing where the telescope looks, a pixel to a cell; void where more came
     * through than rock allows by three sigma, dense where fewer, unknown until a pixel has expected nine.
     */
    public SurveyRecord record() {
        if (seconds == 0 || level == null) return null;
        boolean up = facing().getAxis().isVertical();
        Direction right = up ? Direction.EAST : facing().getClockWise();
        int sx = up ? PIXELS : right.getAxis() == Direction.Axis.X ? PIXELS : 1, sz = up ? PIXELS : right.getAxis() == Direction.Axis.Z ? PIXELS : 1;
        int sy = up ? 1 : PIXELS;
        BlockPos centre = worldPosition.relative(facing(), 2);
        BlockPos origin = up ? centre.offset(-PIXELS / 2, 0, -PIXELS / 2)
                : new BlockPos(sx == 1 ? centre.getX() : centre.getX() - PIXELS / 2, centre.getY() - PIXELS / 2 + 1, sz == 1 ? centre.getZ() : centre.getZ() - PIXELS / 2);
        byte[] cells = new byte[sx * sy * sz];
        SurveyRecord record = new SurveyRecord(level.dimension(), origin, sx, sy, sz, 1, SurveyRecord.MUON, cells);
        for (int j = 0; j < PIXELS; j++) {
            for (int i = 0; i < PIXELS; i++) {
                int x, y, z;
                if (up) {
                    x = i;
                    y = 0;
                    z = j;
                } else {
                    // across to the right, which runs against the axis for a telescope looking south or west; j counts down from the top
                    int across = right.getAxisDirection() == Direction.AxisDirection.POSITIVE ? i : PIXELS - 1 - i;
                    x = sx == 1 ? 0 : across;
                    z = sz == 1 ? 0 : across;
                    y = PIXELS - 1 - j;
                }
                cells[record.index(x, y, z)] = classify(i, j);
            }
        }
        return record;
    }

    byte classify(int i, int j) {
        if (open(i, j)) return SurveyRecord.pack(Ground.VOID, 3, 0);
        int k = i + PIXELS * j;
        if (rockRate[k] * seconds < 9) return Ground.UNKNOWN;
        double t = transmission(i, j), sigma = error(i, j);
        int confidence = sigma < 0.03 ? 3 : sigma < 0.07 ? 2 : sigma < 0.15 ? 1 : 0;
        if (t > 1 + Math.max(3 * sigma, 0.15)) return SurveyRecord.pack(Ground.VOID, confidence, 0);
        if (t < 1 - Math.max(3 * sigma, 0.12)) return SurveyRecord.pack(Ground.ORE, confidence, 0);
        return SurveyRecord.pack(Ground.ROCK, confidence, 0);
    }

    @Override
    protected void describe(List<Component> lines) {
        String key = "goggles.fundamentals.muon_telescope.";
        long n = total();
        lines.add(Component.translatable(key + "exposure", String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60), String.format(Locale.ROOT, "%,d", n))
                .withStyle(ChatFormatting.GRAY));
        double best = 0;
        int bi = -1, bj = -1;
        for (int j = 0; j < PIXELS; j++) {
            for (int i = 0; i < PIXELS; i++) {
                double t = transmission(i, j), sigma = error(i, j);
                if (Double.isNaN(t) || open(i, j) || rockRate[i + PIXELS * j] * seconds < 9) continue;
                double significance = Math.abs(t - 1) / sigma;
                if (significance > best) {
                    best = significance;
                    bi = i;
                    bj = j;
                }
            }
        }
        if (best < 3) {
            lines.add(Component.translatable(key + "uniform").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        Vec3 dir = direction(facing(), bi, bj);
        double t = transmission(bi, bj);
        lines.add(Component.translatable(key + (t > 1 ? "void" : "dense"), Survey.bearing(dir.x, dir.z),
                String.format(Locale.ROOT, "%.0f", Math.toDegrees(Math.asin(dir.y))), String.format(Locale.ROOT, "%+.0f", (t - 1) * 100),
                String.format(Locale.ROOT, "%.1f", best)).withStyle(t > 1 ? ChatFormatting.AQUA : ChatFormatting.GOLD));
    }

    @Override
    protected void save(CompoundTag tag) {
        tag.putIntArray("counts", counts);
        tag.putLong("seconds", seconds);
        CompoundTag model = new CompoundTag();
        byte[] rocks = new byte[rockRate.length * 8];
        java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(rocks);
        for (int k = 0; k < rockRate.length; k++) buffer.putFloat(rockRate[k]).putFloat(path[k]);
        model.putByteArray("rock", rocks);
        tag.put("model", model);
    }

    @Override
    protected void load(CompoundTag tag) {
        int[] saved = tag.getIntArray("counts");
        Arrays.fill(counts, 0);
        System.arraycopy(saved, 0, counts, 0, Math.min(saved.length, counts.length));
        seconds = tag.getLong("seconds");
        byte[] rocks = tag.getCompound("model").getByteArray("rock");
        if (rocks.length == rockRate.length * 8) {
            java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(rocks);
            for (int k = 0; k < rockRate.length; k++) {
                rockRate[k] = buffer.getFloat();
                path[k] = buffer.getFloat();
            }
        }
    }

    /** Starts the exposure again, as when the telescope is turned. */
    public void reset() {
        Arrays.fill(counts, 0);
        seconds = 0;
        sinceModel = REMODEL;
        setChanged();
    }
}
