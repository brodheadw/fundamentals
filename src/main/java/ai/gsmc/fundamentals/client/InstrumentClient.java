package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.survey.DipNeedleBlockEntity;
import ai.gsmc.fundamentals.survey.OscilloscopeBlockEntity;
import ai.gsmc.fundamentals.survey.SpectrometerBlockEntity;
import ai.gsmc.fundamentals.survey.Survey;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** The oscilloscope's trace on its tube, the sample on the spectrometer's stand, and the dip needle's needle. */
public final class InstrumentClient {

    private InstrumentClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerBlockEntityRenderer(Survey.oscilloscopeEntity(), context -> new Trace());
            event.registerBlockEntityRenderer(Survey.spectrometerEntity(), context -> new Stand());
            event.registerBlockEntityRenderer(Survey.dipNeedleEntity(), context -> new Needle());
        });
        modBus.addListener(ModelEvent.RegisterAdditional.class, event -> event.register(Needle.MODEL));
    }

    /** Turns the pose so +z points out of the instrument's front, +x to the viewer's right and +y up, about the block's centre. */
    static void faceFront(PoseStack ms, Direction facing) {
        ms.translate(0.5, 0.5, 0.5);
        switch (facing) {
            case EAST -> ms.mulPose(Axis.YP.rotationDegrees(-90));
            case SOUTH -> ms.mulPose(Axis.YP.rotationDegrees(180));
            case WEST -> ms.mulPose(Axis.YP.rotationDegrees(90));
            default -> {}
        }
        ms.mulPose(Axis.YP.rotationDegrees(180));
    }

    static final class Trace implements BlockEntityRenderer<OscilloscopeBlockEntity> {
        /** The tube's face in model pixels, seen face on from the bottom left, and the glass's plane just proud of the panel. */
        private static final float LEFT = 2, RIGHT = 10, BOTTOM = 3, TOP = 10, Z = 7.02F / 16;
        private static final float PLOT_BOTTOM = BOTTOM + 0.5F, PLOT_TOP = TOP - 1.6F;
        private static final int GRID = 0xFF0E3A1C, BEAM = 0xFF7CFF8C, SECOND = 0xFF2FA850, TEXT = 0xFF9CFFA8;

        @Override
        public void render(OscilloscopeBlockEntity scope, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            ms.pushPose();
            faceFront(ms, scope.facing());
            ms.translate(-0.5, -0.5, Z);
            ms.scale(1 / 16F, 1 / 16F, 1 / 16F);
            VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
            PoseStack.Pose pose = ms.last();
            for (int i = 1; i < 4; i++) rect(quads, pose, LEFT + i * (RIGHT - LEFT) / 4 - 0.05F, PLOT_BOTTOM, 0.1F, PLOT_TOP - PLOT_BOTTOM, GRID);
            for (int i = 0; i < 3; i++) rect(quads, pose, LEFT, PLOT_BOTTOM + i * (PLOT_TOP - PLOT_BOTTOM) / 2 - 0.05F, RIGHT - LEFT, 0.1F, GRID);
            int n = scope.count();
            if (n > 0) {
                long now = scope.getLevel() == null ? 0 : scope.getLevel().getGameTime();
                float scroll = Math.clamp((now - scope.arrived() + partialTick) / OscilloscopeBlockEntity.SAMPLE, 0, 1);
                boolean two = scope.source() == OscilloscopeBlockEntity.Source.ELECTRIC || scope.source() == OscilloscopeBlockEntity.Source.KINETIC;
                if (two) trace(quads, pose, scope, true, n, scroll, SECOND);
                trace(quads, pose, scope, false, n, scroll, BEAM);
                Font font = Minecraft.getInstance().font;
                ms.pushPose();
                ms.translate(LEFT + 0.3F, TOP - 0.3F, 0.01F);
                ms.scale(0.13F, -0.13F, 0.13F);
                font.drawInBatch(scope.now(false), 0, 0, TEXT, false, ms.last().pose(), buffer, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
                if (two) {
                    String b = scope.now(true);
                    font.drawInBatch(b, (RIGHT - LEFT - 0.6F) / 0.13F - font.width(b), 0, SECOND, false, ms.last().pose(), buffer,
                            Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
                }
                ms.popPose();
            }
            ms.popPose();
        }

        /** One channel as a polyline, newest at the right, scrolling left a step each second. */
        private static void trace(VertexConsumer quads, PoseStack.Pose pose, OscilloscopeBlockEntity scope, boolean second, int n, float scroll, int colour) {
            float step = (RIGHT - LEFT) / (OscilloscopeBlockEntity.LENGTH - 1), full = scope.fullScale(second);
            float px = 0, py = 0;
            for (int i = 0; i < n; i++) {
                float x = RIGHT - (i + scroll) * step;
                if (x < LEFT) break;
                float value = second ? scope.ch2(i) : scope.ch1(i);
                float y = PLOT_BOTTOM + Math.clamp(value / full, 0, 1) * (PLOT_TOP - PLOT_BOTTOM);
                if (i > 0) segment(quads, pose, px, py, x, y, 0.22F, colour);
                else rect(quads, pose, x - 0.2F, y - 0.2F, 0.4F, 0.4F, 0xFFE0FFE4);
                px = x;
                py = y;
            }
        }

        private static void rect(VertexConsumer quads, PoseStack.Pose pose, float x, float y, float w, float h, int colour) {
            quads.addVertex(pose, x, y, 0).setColor(colour);
            quads.addVertex(pose, x + w, y, 0).setColor(colour);
            quads.addVertex(pose, x + w, y + h, 0).setColor(colour);
            quads.addVertex(pose, x, y + h, 0).setColor(colour);
        }

        private static void segment(VertexConsumer quads, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float width, int colour) {
            float dx = x1 - x0, dy = y1 - y0, length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length < 1e-4F) return;
            float nx = -dy / length * width / 2, ny = dx / length * width / 2;
            quads.addVertex(pose, x0 - nx, y0 - ny, 0.005F).setColor(colour);
            quads.addVertex(pose, x1 - nx, y1 - ny, 0.005F).setColor(colour);
            quads.addVertex(pose, x1 + nx, y1 + ny, 0.005F).setColor(colour);
            quads.addVertex(pose, x0 + nx, y0 + ny, 0.005F).setColor(colour);
        }
    }

    static final class Stand implements BlockEntityRenderer<SpectrometerBlockEntity> {
        @Override
        public void render(SpectrometerBlockEntity spectrometer, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            ItemStack sample = spectrometer.sample();
            if (sample.isEmpty()) return;
            ms.pushPose();
            faceFront(ms, spectrometer.facing());
            // in front of the lower electrode, on the stand's floor
            ms.translate(-4.0 / 16, 1.6 / 16, 4.5 / 16);
            ms.scale(0.22F, 0.22F, 0.22F);
            Minecraft.getInstance().getItemRenderer().renderStatic(sample, ItemDisplayContext.FIXED, light, overlay, ms, buffer, spectrometer.getLevel(), 0);
            ms.popPose();
        }
    }

    /** The needle turns to the field's bearing and dips toward it, as far as its case lets it. */
    static final class Needle implements BlockEntityRenderer<DipNeedleBlockEntity> {
        static final ModelResourceLocation MODEL = ModelResourceLocation.standalone(Fundamentals.id("block/dip_needle_needle"));
        /** The pivot, in model pixels, and the most the case lets the needle dip before its tip meets the card. */
        private static final float PIVOT_Y = 3.25F, MAX_DIP = 22;

        @Override
        public void render(DipNeedleBlockEntity needle, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            Vec3 field = needle.field();
            float bearing = (float) Math.toDegrees(Math.atan2(field.x, -field.z));
            float dip = (float) Math.clamp(Math.toDegrees(Math.atan2(-field.y, Math.hypot(field.x, field.z))), -MAX_DIP, MAX_DIP);
            ms.pushPose();
            ms.translate(0.5, PIVOT_Y / 16, 0.5);
            ms.mulPose(Axis.YP.rotationDegrees(-bearing));
            ms.mulPose(Axis.XP.rotationDegrees(-dip));
            ms.translate(-0.5, -PIVOT_Y / 16, -0.5);
            BakedModel model = Minecraft.getInstance().getModelManager().getModel(MODEL);
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(ms.last(), buffer.getBuffer(RenderType.solid()), null, model,
                    1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.solid());
            ms.popPose();
        }
    }
}
