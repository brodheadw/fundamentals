package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.arm.ProgrammableArm;
import ai.gsmc.fundamentals.arm.ProgrammableArmBlockEntity;
import ai.gsmc.fundamentals.arm.ProgrammableArmItem;
import ai.gsmc.fundamentals.mixin.ArmVisualAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.createmod.catnip.nbt.NBTHelper;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The programmable arm is drawn as Create's arm in a darker steel, its parts moved onto our own models of them, with the running
 * program lit in a little orange window on each side of its base. Holding it outlines the edited program's points.
 */
public final class ArmClient {

    private static final PartialModel BASE = part("base"), LOWER_BODY = part("lower_body"), UPPER_BODY = part("upper_body"),
            CLAW = part("claw_base"), CLAW_GOGGLES = part("claw_base_goggles"), UPPER_GRIP = part("upper_claw_grip"), LOWER_GRIP = part("lower_claw_grip");
    private static final int NIXIE = 0xFFFF9A3C, WINDOW = 0xFF15110E;

    private ArmClient() {}

    private static PartialModel part(String name) {
        return PartialModel.of(Fundamentals.id("block/programmable_arm/" + name));
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() ->
                SimpleBlockEntityVisualizer.builder(ProgrammableArm.entity()).factory(SteelArmVisual::new).skipVanillaRender(be -> false).apply()));
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerBlockEntityRenderer(ProgrammableArm.entity(), Renderer::new));
        NeoForge.EVENT_BUS.addListener(ArmClient::onScroll);
        NeoForge.EVENT_BUS.addListener(ArmClient::outlinePoints);
    }

    private static boolean holding(Player player) {
        return player != null && player.getMainHandItem().getItem() instanceof ProgrammableArmItem;
    }

    private static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || !holding(mc.player) || !mc.player.isShiftKeyDown() || event.getScrollDeltaY() == 0) return;
        PacketDistributor.sendToServer(new ProgrammableArm.SelectProgram(event.getScrollDeltaY() > 0 ? 1 : -1));
        event.setCanceled(true);
    }

    // as Create outlines a held arm's selection: green to take from, purple to deposit to
    private static void outlinePoints(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !holding(mc.player)) return;
        for (Tag tag : ProgrammableArmItem.editedPoints(mc.player.getMainHandItem())) {
            BlockPos pos = NBTHelper.readBlockPos((CompoundTag) tag, "Pos");
            BlockState state = mc.level.getBlockState(pos);
            VoxelShape shape = state.getShape(mc.level, pos);
            if (shape.isEmpty()) continue;
            ArmInteractionPoint.Mode mode = NBTHelper.readEnum((CompoundTag) tag, "Mode", ArmInteractionPoint.Mode.class);
            Outliner.getInstance().showAABB("fundamentals:arm_point " + pos.asLong(), shape.bounds().move(pos)).colored(mode.getColor()).lineWidth(1 / 16f);
        }
    }

    /** Create's arm renderer, with the running program's number on each side of the base. */
    static class Renderer extends ArmRenderer {

        Renderer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void renderSafe(ArmBlockEntity be, float pt, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            super.renderSafe(be, pt, ms, buffer, light, overlay);
            if (!(be instanceof ProgrammableArmBlockEntity arm)) return;
            Font font = Minecraft.getInstance().font;
            String digit = Integer.toString(arm.activeProgram());
            float height = be.getBlockState().getValue(ArmBlock.CEILING) ? 13 : 3;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                ms.pushPose();
                ms.translate(0.5, 0, 0.5);
                ms.mulPose(Axis.YP.rotationDegrees(-side.toYRot()));
                // right of Create's selection-mode box, a hair proud of the face
                ms.translate(4.5 / 16, height / 16, 0.5 + 0.002);
                float scale = 3.5F / 7 / 16;
                ms.scale(scale, -scale, scale);
                font.drawInBatch(digit, -font.width(digit) / 2F, -3.5F, NIXIE, false, ms.last().pose(), buffer,
                        Font.DisplayMode.POLYGON_OFFSET, WINDOW, LightTexture.FULL_BRIGHT);
                ms.popPose();
            }
        }
    }

    /** Create's arm visual with its parts moved onto our steel models of them. */
    static class SteelArmVisual extends ArmVisual {

        SteelArmVisual(VisualizationContext context, ProgrammableArmBlockEntity be, float partialTick) {
            super(context, be, partialTick);
            ArmVisualAccessor parts = (ArmVisualAccessor) this;
            move(BASE, parts.fundamentals$base());
            move(LOWER_BODY, parts.fundamentals$lowerBody());
            move(UPPER_BODY, parts.fundamentals$upperBody());
            move(UPPER_GRIP, parts.fundamentals$clawGrips().get(0));
            move(LOWER_GRIP, parts.fundamentals$clawGrips().get(1));
            moveClaw();
        }

        private void move(PartialModel model, TransformedInstance instance) {
            instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(model)).stealInstance(instance);
        }

        private void moveClaw() {
            move(((ai.gsmc.fundamentals.mixin.ArmBlockEntityAccessor) blockEntity).fundamentals$goggles() ? CLAW_GOGGLES : CLAW, ((ArmVisualAccessor) this).fundamentals$claw());
        }

        // Create's update puts the claw back on its own model when goggles go on
        @Override
        public void update(float pt) {
            super.update(pt);
            moveClaw();
        }
    }
}
