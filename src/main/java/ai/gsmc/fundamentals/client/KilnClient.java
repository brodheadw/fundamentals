package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.kiln.Kiln;
import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The kiln drum turns as a shaft does: an upright partial spun about the drum's axis, a riding ring on every other length and a girth gear on one in four. */
public final class KilnClient {

    private static final PartialModel DRUM = PartialModel.of(Fundamentals.id("block/kiln_drum"));
    private static final PartialModel TYRED = PartialModel.of(Fundamentals.id("block/kiln_drum_tyre"));
    private static final PartialModel GEARED = PartialModel.of(Fundamentals.id("block/kiln_drum_gear"));

    private KilnClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() ->
                SimpleBlockEntityVisualizer.builder(Kiln.drumEntity())
                        .factory((context, be, partialTick) -> new SingleAxisRotatingVisual<KilnDrumBlockEntity>(context, be, partialTick, Models.partial(model(be))))
                        .skipVanillaRender(be -> true).apply()));
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerBlockEntityRenderer(Kiln.drumEntity(), KineticBlockEntityRenderer::new));
    }

    // riding rings on every other length, and the girth gear that turns the kiln on one length in four, between two rings
    private static PartialModel model(KilnDrumBlockEntity be) {
        int along = Math.floorMod(be.getBlockState().getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS).choose(be.getBlockPos().getX(), 0, be.getBlockPos().getZ()), 4);
        return along % 2 == 0 ? TYRED : along == 1 ? GEARED : DRUM;
    }
}
