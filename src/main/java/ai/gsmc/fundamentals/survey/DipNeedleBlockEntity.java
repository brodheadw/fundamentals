package ai.gsmc.fundamentals.survey;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A dip needle, the Swedish mine compass iron prospectors walked ore fields with: a magnetised needle balanced to lie level in
 * the Earth's field, free to swing and to dip. Over magnetic rock the anomaly's pull adds to the Earth's and the needle turns and
 * dips toward the ore. It reads the same field a fluxgate does, from the magnetite, lodestone, iron, ilmenite and hematite
 * within {@link MagnetometerItem#RANGE} blocks.
 */
public class DipNeedleBlockEntity extends SurveyBlockEntity {

    /** The Earth's horizontal field at middle latitudes; its vertical part is what the needle's balance weight cancels. */
    public static final double HORIZONTAL = 20000;

    private MagnetometerItem.Reading reading = new MagnetometerItem.Reading(0, Vec3.ZERO, 0);

    public DipNeedleBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.dipNeedleEntity(), pos, state);
    }

    public MagnetometerItem.Reading reading() { return reading; }

    @Override
    protected void read(ServerLevel level) {
        reading = MagnetometerItem.read(level, Vec3.atCenterOf(worldPosition));
    }

    /** The field the needle lines up with: the Earth's, north toward negative z, plus the anomaly's pull. */
    public Vec3 field() {
        return new Vec3(0, 0, -HORIZONTAL).add(reading.toward());
    }

    /** Logarithmic: nothing at the day's drift of 5 nT, full at 50,000 nT, a lodestone beside it. */
    @Override
    public double fraction() {
        return Math.clamp(Math.log10(Math.max(reading.anomaly(), MagnetometerItem.NOISE) / MagnetometerItem.NOISE) / 4, 0, 1);
    }

    @Override
    protected void describe(List<Component> lines) {
        lines.add(MagnetometerItem.reading(reading));
    }

    @Override
    protected void save(CompoundTag tag) {
        tag.putDouble("anomaly", reading.anomaly());
        tag.putDouble("x", reading.toward().x);
        tag.putDouble("y", reading.toward().y);
        tag.putDouble("z", reading.toward().z);
        tag.putDouble("nearest", reading.nearest());
    }

    @Override
    protected void load(CompoundTag tag) {
        reading = new MagnetometerItem.Reading(tag.getDouble("anomaly"), new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")),
                tag.getDouble("nearest"));
    }
}
