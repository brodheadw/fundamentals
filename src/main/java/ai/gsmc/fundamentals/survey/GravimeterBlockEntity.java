package ai.gsmc.fundamentals.survey;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/**
 * A spring gravimeter, as LaCoste and Romberg built from 1939: a beam held level by a zero-length spring, so that the least change
 * in gravity moves it, nulled by a micrometer screw whose turns are the reading. It reads the pull of every block denser than the
 * country rock within {@link #RANGE} blocks, each a cubic metre pulling down as Newton has it, its share of g the vertical part
 * of G·Δρ/r², and so the Bouguer anomaly a dense ore body leaves at the surface. Its gauge is the anomaly; its full reading adds
 * normal gravity, less the free-air fall of 0.3086 mGal for each metre above sea level.
 */
public class GravimeterBlockEntity extends SurveyBlockEntity {

    public static final double G = 6.674e-11, NORMAL = 980665, FREE_AIR = 0.3086;
    public static final int RANGE = 12;

    /** The anomaly in microgal, and where its pull comes from: horizontal offsets and depth in blocks, weighted by pull. */
    public record Reading(double microgal, double x, double z, double depth) {}

    private Reading reading = new Reading(0, 0, 0, 0);
    private double gravity = NORMAL;

    public GravimeterBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.gravimeterEntity(), pos, state);
    }

    public Reading reading() { return reading; }
    public double gravity() { return gravity; }

    public static Reading read(Level level, BlockPos at) {
        double sum = 0, wx = 0, wz = 0, wd = 0, weight = 0;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-RANGE, -RANGE, -RANGE), at.offset(RANGE, RANGE, RANGE))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            double contrast = Densities.contrast(state);
            if (contrast == 0) continue;
            int dx = pos.getX() - at.getX(), dy = at.getY() - pos.getY(), dz = pos.getZ() - at.getZ();
            double r2 = dx * dx + dy * dy + dz * dz;
            if (r2 == 0) continue;
            // a cubic metre of contrast, its pull's vertical part, in m/s²; a microgal is 1e-8 m/s²
            double gz = G * contrast * dy / (r2 * Math.sqrt(r2)) * 1e8;
            sum += gz;
            double w = Math.abs(gz);
            wx += w * dx;
            wz += w * dz;
            wd += w * dy;
            weight += w;
        }
        return weight == 0 ? new Reading(0, 0, 0, 0) : new Reading(sum, wx / weight, wz / weight, wd / weight);
    }

    @Override
    protected void read(ServerLevel level) {
        reading = read(level, worldPosition);
        gravity = NORMAL - FREE_AIR * (worldPosition.getY() - level.getSeaLevel()) + reading.microgal() / 1000;
    }

    /** Logarithmic: nothing below a microgal, full at a milligal, a buried block of ore metal close under it. */
    @Override
    public double fraction() {
        return Math.clamp(Math.log10(Math.max(reading.microgal(), 1)) / 3, 0, 1);
    }

    @Override
    protected void describe(List<Component> lines) {
        String key = "goggles.fundamentals.gravimeter.";
        double mgal = reading.microgal() / 1000;
        lines.add(Component.translatable(key + "anomaly", String.format(Locale.ROOT, "%+.4f", mgal), String.format(Locale.ROOT, "%+,.1f", reading.microgal()))
                .withStyle(reading.microgal() > 10 ? ChatFormatting.GOLD : reading.microgal() < -10 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        if (Math.abs(reading.microgal()) > 1) {
            double off = Math.hypot(reading.x(), reading.z());
            lines.add(Component.translatable(off < 1 ? key + "below" : key + "toward", Survey.bearing(reading.x(), reading.z()),
                    String.format(Locale.ROOT, "%.0f", off), String.format(Locale.ROOT, "%.0f", reading.depth())).withStyle(ChatFormatting.YELLOW));
        }
        lines.add(Component.translatable(key + "gravity", String.format(Locale.ROOT, "%,.3f", gravity), RANGE).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    protected void save(CompoundTag tag) {
        tag.putDouble("microgal", reading.microgal());
        tag.putDouble("x", reading.x());
        tag.putDouble("z", reading.z());
        tag.putDouble("depth", reading.depth());
        tag.putDouble("gravity", gravity);
    }

    @Override
    protected void load(CompoundTag tag) {
        reading = new Reading(tag.getDouble("microgal"), tag.getDouble("x"), tag.getDouble("z"), tag.getDouble("depth"));
        gravity = tag.contains("gravity") ? tag.getDouble("gravity") : NORMAL;
    }
}
