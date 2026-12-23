package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.fission.Fission;
import ai.gsmc.fundamentals.fission.PlantBlock;
import ai.gsmc.fundamentals.fission.TurbineBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The fission plant drawn whole from each controller: the meshes tools/paint_fission.py writes, turned to the way the plant faces and
 * lit as the open air over it is; and the turbine's coupling, turning while it generates.
 */
public final class FissionClient {

    // made when this class loads, from the mod's constructor, before models are registered
    private static final PartialModel REACTOR = PartialModel.of(Fundamentals.id("block/pressurised_water_reactor_mesh"));
    private static final PartialModel TURBINE = PartialModel.of(Fundamentals.id("block/steam_turbine_mesh"));
    private static final PartialModel TOWER = PartialModel.of(Fundamentals.id("block/cooling_tower_mesh"));
    private static final PartialModel COUPLING = PartialModel.of(Fundamentals.id("block/steam_turbine_coupling_mesh"));

    private FissionClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerBlockEntityRenderer(Fission.reactorEntity(), context -> new Plant<>(REACTOR, 12));
            event.registerBlockEntityRenderer(Fission.turbineEntity(), context -> new Plant<>(TURBINE, 4));
            event.registerBlockEntityRenderer(Fission.towerEntity(), context -> new Plant<>(TOWER, 37));
        });
    }

    static final class Plant<T extends SmartBlockEntity> implements BlockEntityRenderer<T> {
        private final PartialModel mesh;
        private final int lightFrom;

        Plant(PartialModel mesh, int lightFrom) {
            this.mesh = mesh;
            this.lightFrom = lightFrom;
        }

        @Override
        public void render(T plant, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            if (plant.getLevel() == null) return;
            Direction facing = plant.getBlockState().getValue(PlantBlock.FACING);
            // one light for the whole plant, the open air's above it, so a tall shell is not lit by the ground at its foot
            int lit = Math.max(light, LevelRenderer.getLightColor(plant.getLevel(), plant.getBlockPos().above(lightFrom)));
            ms.pushPose();
            ms.translate(0.5, 0.5, 0.5);
            ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
            ms.translate(-0.5, -0.5, -0.5);
            CachedBuffers.partial(mesh, plant.getBlockState()).light(lit).renderInto(ms, buffer.getBuffer(RenderType.cutout()));
            if (plant instanceof TurbineBlockEntity turbine) {
                // the coupling between the generator and the low-pressure turbine, turning on the shaft's line while it generates
                float angle = turbine.output() > 0 ? (plant.getLevel().getGameTime() + partialTick) * 12 % 360 : 0;
                ms.translate(0.5, 0.5, 0);
                ms.mulPose(Axis.ZP.rotationDegrees(angle));
                ms.translate(-0.5, -0.5, 0);
                CachedBuffers.partial(COUPLING, plant.getBlockState()).light(lit).renderInto(ms, buffer.getBuffer(RenderType.cutout()));
            }
            ms.popPose();
        }

        @Override
        public boolean shouldRenderOffScreen(T plant) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 256;
        }

        @Override
        public AABB getRenderBoundingBox(T plant) {
            return plant.getRenderBoundingBox();
        }
    }
}
