package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.air.Barometer;
import ai.gsmc.fundamentals.air.BarometerBlockEntity;
import ai.gsmc.fundamentals.air.Barometers;
import ai.gsmc.fundamentals.air.FortinBarometerBlock;
import ai.gsmc.fundamentals.heat.Dial;
import ai.gsmc.fundamentals.heat.Thermometers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Sweeps the needle of any dial gauge, and raises the Fortin barometer's column. */
public class ThermometerRenderer<T extends BlockEntity & Dial> implements BlockEntityRenderer<T> {

    private static final ModelResourceLocation NEEDLE = ModelResourceLocation.standalone(
            Fundamentals.id("block/thermometer_needle"));
    private static final ModelResourceLocation MERCURY = ModelResourceLocation.standalone(
            Fundamentals.id("block/fortin_barometer_mercury"));
    private static final float SWEEP = 240;
    /** The Fortin's slot, in model pixels: the column's head shows between these heights across the barometer's span. */
    private static final float SLOT_BOTTOM = 8, SLOT_TOP = 14;

    public static void register(IEventBus modBus) {
        modBus.addListener(ModelEvent.RegisterAdditional.class, event -> {
            event.register(NEEDLE);
            event.register(MERCURY);
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> {
                    event.registerBlockEntityRenderer(Thermometers.entity(), context -> new ThermometerRenderer<>());
                    event.registerBlockEntityRenderer(Barometers.entity(), context -> new ThermometerRenderer<>());
                    event.registerBlockEntityRenderer(ai.gsmc.fundamentals.air.FieldMill.entity(), context -> new ThermometerRenderer<>());
                    event.registerBlockEntityRenderer(ai.gsmc.fundamentals.survey.Survey.seismometerEntity(), context -> new ThermometerRenderer<>());
                    event.registerBlockEntityRenderer(ai.gsmc.fundamentals.survey.Survey.hygrometerEntity(), context -> new ThermometerRenderer<>());
                });
    }

    @Override
    public void render(T gauge, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        ms.pushPose();
        ms.translate(0.5, 0.5, 0.5);
        switch (gauge.facing()) {
            case EAST -> ms.mulPose(Axis.YP.rotationDegrees(-90));
            case SOUTH -> ms.mulPose(Axis.YP.rotationDegrees(180));
            case WEST -> ms.mulPose(Axis.YP.rotationDegrees(90));
            case UP -> ms.mulPose(Axis.XP.rotationDegrees(90));
            case DOWN -> ms.mulPose(Axis.XP.rotationDegrees(-90));
            default -> {}
        }
        boolean column = gauge instanceof BarometerBlockEntity barometer && barometer.kind() == Barometer.FORTIN;
        if (column) {
            // the mercury stands from the slot's foot to its head, the reading's place on the scale
            if (gauge.getBlockState().getValue(FortinBarometerBlock.STANDING)) ms.translate(0, 0, -6 / 16F);
            float head = (SLOT_TOP - SLOT_BOTTOM) * Math.clamp(gauge.dial(partialTick), 0.02F, 1);
            ms.translate(0, (SLOT_BOTTOM - 8) / 16F, 0);
            ms.scale(1, head, 1);
            ms.translate(0, -(SLOT_BOTTOM - 8) / 16F, 0);
        } else {
            ms.mulPose(Axis.ZP.rotationDegrees(SWEEP * (gauge.dial(partialTick) - 0.5F)));
        }
        ms.translate(-0.5, -0.5, -0.5);
        BakedModel needle = Minecraft.getInstance().getModelManager().getModel(column ? MERCURY : NEEDLE);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(ms.last(), buffer.getBuffer(RenderType.solid()), null, needle,
                1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.solid());
        ms.popPose();
    }
}
