package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import ai.gsmc.fundamentals.kiln.KilnShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/** What {@link KilnVisual} draws, for Ponder and for Flywheel turned off: the drum of a cross-section and its girth gear. */
public class KilnRenderer extends KineticBlockEntityRenderer<KilnDrumBlockEntity> {

    public KilnRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(KilnDrumBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) return;
        BlockPos pos = be.getBlockPos();
        KilnShape shape = KilnShape.of(be.getLevel(), pos);
        if (!shape.draws(pos)) return;
        Direction.Axis axis = shape.axis();
        boolean geared = shape.geared(be.getLevel(), pos);
        VertexConsumer vc = buffer.getBuffer(RenderType.cutoutMipped());
        ms.pushPose();
        if (shape.size() == 2) {
            Direction.Axis across = shape.across();
            ms.translate(across == Direction.Axis.X ? 0.5F : 0, 0.5F, across == Direction.Axis.Z ? 0.5F : 0);
        }
        renderRotatingBuffer(be, partial(KilnVisual.drum(shape, pos, geared), be, axis), ms, vc, light);
        if (geared && shape.size() == 1) {
            // Create's large cogwheel, offset as its own is so its teeth fall between a small cogwheel's
            float time = AnimationTickHolder.getRenderTime(be.getLevel());
            float angle = (time * be.getSpeed() * 3 / 10 + BracketedKineticBlockEntityRenderer.getShaftAngleOffset(axis, pos)) % 360 / 180 * (float) Math.PI;
            kineticRotationTransform(partial(KilnVisual.GEAR[0], be, axis), be, axis, angle, light).renderInto(ms, vc);
        } else if (geared) {
            renderRotatingBuffer(be, partial(KilnVisual.GEAR[shape.size() - 1], be, axis), ms, vc, light);
        }
        ms.popPose();
    }

    private static SuperByteBuffer partial(PartialModel model, KilnDrumBlockEntity be, Direction.Axis axis) {
        return CachedBuffers.partialFacingVertical(model, be.getBlockState(), Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE));
    }

    // a three-wide kiln's gear reaches three blocks and more from the length that draws it
    @Override
    public AABB getRenderBoundingBox(KilnDrumBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(4);
    }
}
