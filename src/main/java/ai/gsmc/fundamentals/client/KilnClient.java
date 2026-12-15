package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.kiln.Kiln;
import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The kiln drum turns as a shaft does; {@link KilnVisual} draws it. */
public final class KilnClient {

    private KilnClient() {}

    public static void register(IEventBus modBus) {
        KilnVisual.init();
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() ->
                SimpleBlockEntityVisualizer.builder(Kiln.drumEntity())
                        .factory(KilnVisual::new)
                        .skipVanillaRender(be -> true).apply()));
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerBlockEntityRenderer(Kiln.drumEntity(), KineticBlockEntityRenderer::new));
    }

}
