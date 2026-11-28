package ai.gsmc.fundamentals.survey;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * A transit telescope on its pier, as observatories timed the stars by from Rømer's on: the Sun's height and bearing and the
 * local time it gives, the Moon's height and phase, and whether the stars are out, which wants night and a clear sky over the
 * tube. A sky with no Sun to cross it, the Nether's roof or the End's, it says so. A comparator reads the Moon's phase while the
 * Moon is up and in view, from 1 at new moon to 8 at a waning crescent, and nothing otherwise.
 */
public class TransitTelescopeBlockEntity extends SurveyBlockEntity {

    public static final String[] PHASES = {"full", "waning_gibbous", "last_quarter", "waning_crescent", "new", "waxing_crescent", "first_quarter", "waxing_gibbous"};

    /** The stars come out once the Sun is six degrees under, at the end of civil twilight. */
    public static final double TWILIGHT = -6;

    public enum Sky { OPEN, COVERED, NONE }

    private Sky sky = Sky.NONE;
    private double sunAltitude, sunAzimuth;
    private int phase, minutes;
    private boolean raining, stars;

    public TransitTelescopeBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.transitTelescopeEntity(), pos, state);
    }

    public Sky sky() { return sky; }
    public int phase() { return phase; }
    public boolean stars() { return stars; }
    public double sunAltitude() { return sunAltitude; }

    /** The Moon stands opposite the Sun. */
    public boolean moonUp() { return sky == Sky.OPEN && sunAltitude < 0; }

    @Override
    protected void read(ServerLevel level) {
        if (level.dimensionType().hasFixedTime()) {
            sky = Sky.NONE;
            stars = false;
            return;
        }
        sky = level.canSeeSky(worldPosition.above()) ? Sky.OPEN : Sky.COVERED;
        Vec3 sun = RadioTelescopeBlockEntity.sun(level);
        sunAltitude = Math.toDegrees(Math.asin(Math.clamp(sun.y, -1, 1)));
        // the Sun crosses the zenith from east to west: azimuth from north, clockwise
        sunAzimuth = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(sun.x, -sun.z))), 360);
        phase = level.getMoonPhase();
        minutes = (int) Math.floorMod((level.getDayTime() + 6000) * 60 / 1000, 24 * 60);
        raining = level.isRaining();
        stars = sky == Sky.OPEN && !raining && sunAltitude < TWILIGHT;
    }

    @Override
    public double fraction() {
        if (!moonUp() || raining) return 0;
        // vanilla counts phases from full; the gauge counts them from new
        return (Math.floorMod(phase - 4, 8) + 1) / 15.0;
    }

    @Override
    protected void describe(List<Component> lines) {
        String key = "goggles.fundamentals.transit_telescope.";
        if (sky == Sky.NONE) {
            lines.add(Component.translatable(key + "no_sky").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(Component.translatable(key + "time", String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(sunAltitude >= 0 ? key + "sun" : key + "sun_set", String.format(Locale.ROOT, "%.1f", sunAltitude),
                String.format(Locale.ROOT, "%.0f", sunAzimuth), Survey.bearing(Math.sin(Math.toRadians(sunAzimuth)), -Math.cos(Math.toRadians(sunAzimuth))))
                .withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable(key + (moonUp() ? "moon" : "moon_down"), Component.translatable(key + "phase." + PHASES[phase]),
                String.format(Locale.ROOT, "%.0f", -sunAltitude)).withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable(sky == Sky.COVERED ? key + "covered" : stars ? key + "stars" : raining ? key + "clouded" : key + "daylight")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    protected void save(CompoundTag tag) {
        tag.putString("sky", sky.name());
        tag.putDouble("sun_altitude", sunAltitude);
        tag.putDouble("sun_azimuth", sunAzimuth);
        tag.putInt("phase", phase);
        tag.putInt("minutes", minutes);
        tag.putBoolean("raining", raining);
        tag.putBoolean("stars", stars);
    }

    @Override
    protected void load(CompoundTag tag) {
        try {
            sky = Sky.valueOf(tag.getString("sky"));
        } catch (IllegalArgumentException e) {
            sky = Sky.NONE;
        }
        sunAltitude = tag.getDouble("sun_altitude");
        sunAzimuth = tag.getDouble("sun_azimuth");
        phase = Math.floorMod(tag.getInt("phase"), 8);
        minutes = tag.getInt("minutes");
        raining = tag.getBoolean("raining");
        stars = tag.getBoolean("stars");
    }
}
