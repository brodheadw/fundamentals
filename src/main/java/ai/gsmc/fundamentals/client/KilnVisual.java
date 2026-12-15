package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import ai.gsmc.fundamentals.kiln.KilnShape;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockEntityRenderer;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.TickableVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A kiln length's turning drum. A narrow kiln draws each length, ringed on every other one and carrying Create's own large
 * cogwheel as its girth gear on one in four; a wide kiln draws one drum per cross-section, from the length at its centre, turning
 * about the seam between lengths when it is two wide.
 */
public class KilnVisual extends KineticBlockEntityVisual<KilnDrumBlockEntity> implements SimpleTickableVisual {
    static final PartialModel[] DRUM = {part("kiln_drum"), part("kiln_drum_2"), part("kiln_drum_3")};
    static final PartialModel[] TYRED = {part("kiln_drum_tyre"), part("kiln_drum_2_tyre"), part("kiln_drum_3_tyre")};

    private final List<RotatingInstance> parts = new ArrayList<>();
    private KilnShape drawn;
    private RotatingInstance cog;

    /** Partial models are baked only if made before models load: called while the mod is constructed. */
    static void init() {
    }

    private static PartialModel part(String name) {
        return PartialModel.of(Fundamentals.id("block/" + name));
    }

    public KilnVisual(VisualizationContext context, KilnDrumBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        build();
    }

    private void build() {
        parts.forEach(Instance::delete);
        parts.clear();
        cog = null;
        KilnShape shape = KilnShape.of(blockEntity.getLevel(), pos);
        drawn = shape;
        if (!shape.draws(pos)) return;
        Direction.Axis axis = shape.axis();
        boolean tyred = KilnShape.tyred(axis, pos);
        PartialModel drum = (tyred ? TYRED : DRUM)[shape.size() - 1];
        RotatingInstance body = add(drum, axis);
        // a two-wide drum turns about the seam at the far corner of the length that draws it
        if (shape.size() == 2) {
            Direction.Axis across = shape.across();
            body.nudge(across == Direction.Axis.X ? 0.5F : 0, 0.5F, across == Direction.Axis.Z ? 0.5F : 0);
        }
        if (shape.size() == 1 && KilnShape.geared(axis, pos)) {
            cog = add(AllPartialModels.SHAFTLESS_LARGE_COGWHEEL, axis);
            cog.setRotationOffset(BracketedKineticBlockEntityRenderer.getShaftAngleOffset(axis, pos));
        }
        parts.forEach(RotatingInstance::setChanged);
    }

    private RotatingInstance add(PartialModel model, Direction.Axis axis) {
        RotatingInstance instance = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(model)).createInstance()
                .rotateToFace(axis).setup(blockEntity).setPosition(getVisualPosition());
        parts.add(instance);
        return instance;
    }

    @Override
    public void tick(TickableVisual.Context context) {
        // a kiln grows and shrinks as lengths are placed beside it; look twice a second
        if (blockEntity.getLevel() != null && blockEntity.getLevel().getGameTime() % 10 == 0
                && !KilnShape.of(blockEntity.getLevel(), pos).equals(drawn)) build();
    }

    @Override
    public void update(float partialTick) {
        for (RotatingInstance part : parts) part.setup(blockEntity);
        if (cog != null) cog.setRotationOffset(BracketedKineticBlockEntityRenderer.getShaftAngleOffset(drawn.axis(), pos));
        parts.forEach(RotatingInstance::setChanged);
    }

    @Override
    public void updateLight(float partialTick) {
        relight(parts.toArray(new RotatingInstance[0]));
    }

    @Override
    protected void _delete() {
        parts.forEach(Instance::delete);
        parts.clear();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        parts.forEach(consumer);
    }
}
