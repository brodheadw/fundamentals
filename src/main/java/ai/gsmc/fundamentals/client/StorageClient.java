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
 * The cell banks' connected casings and the charge meter down the middle of each outside face, a column of LEDs lit to the bank's
 * state of charge as a battery management system's display is; and the flywheel's wheel, turning at its own speed on its shaft.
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

    /** Four LEDs a block, so a bank eight high reads in steps of three per cent. */
    static final class Meter implements BlockEntityRenderer<CellBankBlockEntity> {
        private static final int PER_BLOCK = 4;
        private static final int BEZEL = 0xFF1C2024, DARK = 0xFF1E3322, GREEN = 0xFF46F06A, AMBER = 0xFFFFB428, RED = 0xFFFF3A28;

        @Override
        public void render(CellBankBlockEntity bank, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            CellBankBlockEntity head = bank.getControllerBE();
            if (head == null || bank.getLevel() == null) return;
            BlockPos pos = bank.getBlockPos(), origin = head.getBlockPos();
            int centre = (head.getWidth() - 1) / 2, height = head.getHeight(), layer = pos.getY() - origin.getY();
            double soc = bank.soc();
            boolean charging = bank.mode() == StoreBlockEntity.Mode.CHARGING;
            boolean blink = (bank.getLevel().getGameTime() / 10) % 2 == 0;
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
                rect(quads, pose, 6, 0, 4, 16, 0, BEZEL);
                for (int i = 0; i < PER_BLOCK; i++) {
                    int n = layer * PER_BLOCK + i, of = height * PER_BLOCK;
                    boolean on = (n + 0.5) / of < soc;
                    // the LED above the last lit one flickers while it charges
                    boolean next = charging && !on && (n - 0.5) / of < soc && blink;
                    rect(quads, pose, 6.75F, 1 + i * 4, 2.5F, 2.5F, 0.003F, on ? lit : next ? GREEN : DARK);
                }
                ms.popPose();
            }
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
