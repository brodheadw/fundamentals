package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.storage.CellBankBlockEntity;
import ai.gsmc.fundamentals.storage.Chemistry;
import ai.gsmc.fundamentals.storage.FlywheelStoreBlockEntity;
import ai.gsmc.fundamentals.storage.StoreBlockEntity;
import ai.gsmc.fundamentals.storage.Storage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.CreateClient;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The cell banks' connected casings and the status panel at the foot of each outside face that shows the bank's state of charge; and
 * the flywheel's wheel, turning at its own speed on its shaft.
 */
public final class StorageClient {

    // made when this class loads, from the mod's constructor, before models are registered
    private static final PartialModel ROTOR = PartialModel.of(Fundamentals.id("block/flywheel_store_rotor"));

    private StorageClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> {
            for (Chemistry chemistry : Chemistry.values()) {
                String id = Storage.bankId(chemistry);
                CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(Fundamentals.id(id), model -> new TankModel(model, id));
            }
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            for (var type : Storage.bankEntities().values()) event.registerBlockEntityRenderer(type, context -> new Meter());
            event.registerBlockEntityRenderer(Storage.flywheelEntity(), context -> new Wheel());
        });
    }

    /**
     * A status panel at the foot of the middle of each outside face: a cabinet's or a capacitor module's display, a battery filled to the
     * charge, and on a lead-acid rack a voltmeter whose needle sweeps from empty at the left to full at the right.
     */
    static final class Meter implements BlockEntityRenderer<CellBankBlockEntity> {
        private static final int BEZEL = 0xFF1C2024, SCREEN = 0xFF0E1A22, OUTLINE = 0xFFB4BEC8, DARK = 0xFF1E3322, GREEN = 0xFF46F06A,
                AMBER = 0xFFFFB428, RED = 0xFFFF3A28, PLATE = 0xFF2A2C30, DIAL = 0xFFF0ECDC, NEEDLE = 0xFF18181A;
        private static final float SWEEP = (float) Math.toRadians(55);

        @Override
        public void render(CellBankBlockEntity bank, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            CellBankBlockEntity head = bank.getControllerBE();
            if (head == null || bank.getLevel() == null) return;
            BlockPos pos = bank.getBlockPos(), origin = head.getBlockPos();
            if (pos.getY() != origin.getY()) return;
            int centre = (head.getWidth() - 1) / 2;
            double soc = bank.soc();
            // the charging light flickers while it charges
            boolean flicker = bank.mode() == StoreBlockEntity.Mode.CHARGING && (bank.getLevel().getGameTime() / 10) % 2 == 0;
            int lit = soc >= 0.5 ? GREEN : soc >= 0.2 ? AMBER : RED;
            for (Direction face : Direction.Plane.HORIZONTAL) {
                if (ConnectivityHandler.isConnected(bank.getLevel(), pos, pos.relative(face))) continue;
                int across = face.getAxis() == Direction.Axis.X ? pos.getZ() - origin.getZ() : pos.getX() - origin.getX();
                if (across != centre) continue;
                ms.pushPose();
                ms.translate(0.5, 0.5, 0.5);
                ms.mulPose(Axis.YP.rotationDegrees(-face.toYRot()));
                ms.translate(-0.5, -0.5, 0.5 + 0.002);
                ms.scale(1 / 16F, 1 / 16F, 1 / 16F);
                VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
                PoseStack.Pose pose = ms.last();
                if (bank.chemistry() == Chemistry.LEAD_ACID) voltmeter(quads, pose, soc, flicker);
                else display(quads, pose, soc, lit, flicker);
                ms.popPose();
            }
        }

        private static void display(VertexConsumer quads, PoseStack.Pose pose, double soc, int lit, boolean flicker) {
            rect(quads, pose, 9.5F, 4.5F, 5, 6, 0, BEZEL);
            rect(quads, pose, 10, 5, 4, 5, 0.003F, SCREEN);
            rect(quads, pose, 10.75F, 5.5F, 2.5F, 3.75F, 0.006F, OUTLINE);
            rect(quads, pose, 11.5F, 9.25F, 1, 0.5F, 0.006F, OUTLINE);
            rect(quads, pose, 11.25F, 6, 1.5F, 2.75F, 0.009F, DARK);
            rect(quads, pose, 11.25F, 6, 1.5F, (float) (2.75 * soc), 0.012F, lit);
            if (flicker) rect(quads, pose, 13.25F, 5.5F, 0.5F, 0.5F, 0.009F, GREEN);
        }

        private static void voltmeter(VertexConsumer quads, PoseStack.Pose pose, double soc, boolean flicker) {
            rect(quads, pose, 4.5F, 5, 7, 7, 0, PLATE);
            rect(quads, pose, 5.25F, 5.75F, 5.5F, 5.5F, 0.003F, DIAL);
            rect(quads, pose, 5.75F, 9.75F, 1.25F, 0.75F, 0.006F, RED);
            rect(quads, pose, 7, 10.25F, 1.25F, 0.75F, 0.006F, AMBER);
            rect(quads, pose, 8.25F, 10.25F, 1.25F, 0.75F, 0.006F, GREEN);
            rect(quads, pose, 9.5F, 9.75F, 0.75F, 0.75F, 0.006F, GREEN);
            float a = (float) ((soc * 2 - 1) * SWEEP), px = 8, py = 6.75F, len = 4, w = 0.3F;
            float dx = (float) Math.sin(a), dy = (float) Math.cos(a);
            quads.addVertex(pose, px - dy * w, py + dx * w, 0.009F).setColor(NEEDLE);
            quads.addVertex(pose, px + dy * w, py - dx * w, 0.009F).setColor(NEEDLE);
            quads.addVertex(pose, px + dx * len + dy * w * 0.4F, py + dy * len - dx * w * 0.4F, 0.009F).setColor(NEEDLE);
            quads.addVertex(pose, px + dx * len - dy * w * 0.4F, py + dy * len + dx * w * 0.4F, 0.009F).setColor(NEEDLE);
            rect(quads, pose, 7.5F, 6.25F, 1, 1, 0.012F, PLATE);
            if (flicker) rect(quads, pose, 10.25F, 5.5F, 0.75F, 0.75F, 0.006F, GREEN);
        }

        private static void rect(VertexConsumer quads, PoseStack.Pose pose, float x, float y, float w, float h, float z, int colour) {
            quads.addVertex(pose, x, y, z).setColor(colour);
            quads.addVertex(pose, x + w, y, z).setColor(colour);
            quads.addVertex(pose, x + w, y + h, z).setColor(colour);
            quads.addVertex(pose, x, y + h, z).setColor(colour);
        }

        @Override
        public boolean shouldRenderOffScreen(CellBankBlockEntity bank) {
            return false;
        }
    }

    /** The shaft turns with the network; the wheel at its own speed, slipping behind the shaft while it spins up. */
    static final class Wheel implements BlockEntityRenderer<FlywheelStoreBlockEntity> {
        @Override
        public void render(FlywheelStoreBlockEntity wheel, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            Direction.Axis axis = wheel.getBlockState().getValue(BlockStateProperties.HORIZONTAL_AXIS);
            VertexConsumer solid = buffer.getBuffer(RenderType.solid());
            KineticBlockEntityRenderer.renderRotatingKineticBlock(wheel, KineticBlockEntityRenderer.shaft(axis), ms, solid, light);
            SuperByteBuffer rotor = CachedBuffers.partial(ROTOR, wheel.getBlockState());
            // the wheel is modelled turning about x; laid along z it is turned a quarter about y
            if (axis == Direction.Axis.Z) rotor.rotateCentered((float) Math.PI / 2, Direction.UP);
            rotor.rotateCentered((float) Math.toRadians(wheel.angle(partialTick)), Direction.EAST);
            rotor.light(light).renderInto(ms, solid);
        }
    }
}
