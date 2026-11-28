package ai.gsmc.fundamentals.survey;

import com.drmangotea.tfmg.content.electricity.base.ElectricalNetwork;
import com.drmangotea.tfmg.content.electricity.base.IElectric;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/**
 * A storage oscilloscope on a probe: once a second it samples what it touches and keeps the last minute, drawn on its tube as a
 * trace that scrolls left. On a Factory circuit it reads the voltage and the current through the block its probe is on, as a
 * multimeter does; on a Create shaft or cog, the speed and how much of the network's capacity is taken up; otherwise the redstone
 * signal coming in. It probes behind first, then below, above and to the sides.
 */
public class OscilloscopeBlockEntity extends SurveyBlockEntity {

    public static final int LENGTH = 60;

    public enum Source {
        NONE("", "", ""), ELECTRIC("V", "A", "voltage"), KINETIC("RPM", "%", "speed"), REDSTONE("", "", "signal");

        public final String unit1, unit2, name;

        Source(String unit1, String unit2, String name) {
            this.unit1 = unit1;
            this.unit2 = unit2;
            this.name = name;
        }
    }

    private Source source = Source.NONE;
    private final float[] ch1 = new float[LENGTH], ch2 = new float[LENGTH];
    private int head, count;
    private float capacity;
    /** Client only: the game time the last trace arrived, to scroll between samples. */
    private long arrived;

    public OscilloscopeBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.oscilloscopeEntity(), pos, state);
    }

    public Source source() { return source; }
    public int count() { return count; }
    public long arrived() { return arrived; }

    /** The i-th sample back from the newest, 0 the newest. */
    public float ch1(int back) { return ch1[Math.floorMod(head - 1 - back, LENGTH)]; }
    public float ch2(int back) { return ch2[Math.floorMod(head - 1 - back, LENGTH)]; }

    private Direction[] probes() {
        Direction back = facing().getOpposite();
        if (back.getAxis().isVertical()) return Direction.values();
        return new Direction[]{back, Direction.DOWN, Direction.UP, back.getClockWise(), back.getCounterClockWise()};
    }

    @Override
    protected void read(ServerLevel level) {
        Source found = Source.REDSTONE;
        float a = level.getBestNeighborSignal(worldPosition), b = 0;
        for (Direction side : probes()) {
            BlockEntity touched = level.getBlockEntity(worldPosition.relative(side));
            if (touched instanceof IElectric electric) {
                found = Source.ELECTRIC;
                a = electric.getData().getVoltage();
                b = electric.isCable() ? ElectricalNetwork.getCableCurrent(electric) : electric.getCurrent();
                break;
            }
            if (touched instanceof KineticBlockEntity kinetic) {
                found = Source.KINETIC;
                a = Math.abs(kinetic.getSpeed());
                capacity = 0;
                b = 0;
                if (kinetic.hasNetwork()) {
                    KineticNetwork network = kinetic.getOrCreateNetwork();
                    capacity = network.calculateCapacity();
                    b = capacity > 0 ? 100 * network.calculateStress() / capacity : 0;
                }
                break;
            }
        }
        if (found != source) {
            source = found;
            count = 0;
        }
        record(a, b);
    }

    /** Puts a sample on the trace. */
    public void record(float a, float b) {
        ch1[head] = a;
        ch2[head] = b;
        head = (head + 1) % LENGTH;
        count = Math.min(LENGTH, count + 1);
    }

    /** The top of the screen: a fixed scale for a signal or a shaft, else the 1-2-5 step above the trace's peak, as a scope ranges. */
    public float fullScale(boolean second) {
        if (!second && source == Source.REDSTONE) return 15;
        if (source == Source.KINETIC) return second ? 100 : 256;
        float peak = 0;
        for (int i = 0; i < count; i++) peak = Math.max(peak, Math.abs(second ? ch2(i) : ch1(i)));
        return range(peak);
    }

    static float range(float peak) {
        if (peak <= 0) return 1;
        float decade = (float) Math.pow(10, Math.floor(Math.log10(peak)));
        for (float step : new float[]{1, 2, 5, 10}) if (peak <= step * decade) return step * decade;
        return 10 * decade;
    }

    @Override
    public double fraction() {
        return count == 0 ? 0 : Math.clamp(ch1(0) / fullScale(false), 0, 1);
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, Math.abs(value) >= 100 ? "%.0f" : Math.abs(value) >= 10 ? "%.1f" : "%.2f", value);
    }

    /** "now", then min, max and mean over the trace, of one channel. */
    public String summary(boolean second) {
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE, sum = 0;
        for (int i = 0; i < count; i++) {
            float v = second ? ch2(i) : ch1(i);
            min = Math.min(min, v);
            max = Math.max(max, v);
            sum += v;
        }
        String unit = second ? source.unit2 : source.unit1;
        return String.format(Locale.ROOT, "%s %s  min %s  max %s  mean %s", number(second ? ch2(0) : ch1(0)), unit,
                number(min), number(max), number(sum / count));
    }

    /** The latest reading of a channel with its unit, for the tube. */
    public String now(boolean second) {
        return number(second ? ch2(0) : ch1(0)) + (second ? source.unit2 : source.unit1);
    }

    @Override
    protected void describe(List<Component> lines) {
        String key = "goggles.fundamentals.oscilloscope.";
        if (count == 0) {
            lines.add(Component.translatable(key + "warming").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(Component.translatable(key + source.name, count, summary(false)).withStyle(ChatFormatting.GREEN));
        if (source == Source.ELECTRIC) lines.add(Component.translatable(key + "current", summary(true)).withStyle(ChatFormatting.DARK_GREEN));
        if (source == Source.KINETIC) lines.add(Component.translatable(key + "stress", summary(true), number(capacity)).withStyle(ChatFormatting.DARK_GREEN));
    }

    @Override
    protected void save(CompoundTag tag) {
        tag.putString("source", source.name());
        tag.putInt("head", head);
        tag.putInt("count", count);
        tag.putFloat("capacity", capacity);
        CompoundTag trace = new CompoundTag();
        for (int i = 0; i < LENGTH; i++) {
            trace.putFloat("a" + i, ch1[i]);
            trace.putFloat("b" + i, ch2[i]);
        }
        tag.put("trace", trace);
    }

    @Override
    protected void load(CompoundTag tag) {
        try {
            source = Source.valueOf(tag.getString("source"));
        } catch (IllegalArgumentException e) {
            source = Source.NONE;
        }
        head = Math.floorMod(tag.getInt("head"), LENGTH);
        count = Math.clamp(tag.getInt("count"), 0, LENGTH);
        capacity = tag.getFloat("capacity");
        CompoundTag trace = tag.getCompound("trace");
        for (int i = 0; i < LENGTH; i++) {
            ch1[i] = trace.getFloat("a" + i);
            ch2[i] = trace.getFloat("b" + i);
        }
        if (level != null && level.isClientSide) arrived = level.getGameTime();
    }
}
