package ai.gsmc.fundamentals.mixin;

import ai.gsmc.fundamentals.kiln.KilnDrumBlock;
import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Create asks only the driving side whether two blocks mesh, and a small cogwheel looks for partners only beside it and on its
 * diagonals: a pinion driving a kiln's girth gear needs both halves, and a wide kiln's ring stands farther off than a diagonal.
 */
@Mixin(value = RotationPropagator.class, remap = false)
public abstract class KilnGearMeshMixin {

    @Inject(method = "getRotationSpeedModifier", at = @At("HEAD"), cancellable = true)
    private static void fundamentals$kilnGear(KineticBlockEntity from, KineticBlockEntity to, CallbackInfoReturnable<Float> cir) {
        // slower by the ratio of their teeth, the other way: a small cogwheel turning a large one
        if (to instanceof KilnDrumBlockEntity drum && drum.meshes() && drum.meshesWith(from.getBlockPos(), from.getBlockState())) cir.setReturnValue(-1F / drum.ratio());
    }

    // a wide kiln's corner lengths are two across and one up, or one across and two up, from their pinions
    @Inject(method = "getPotentialNeighbourLocations", at = @At("RETURN"))
    private static void fundamentals$kilnPinion(KineticBlockEntity be, CallbackInfoReturnable<List<BlockPos>> cir) {
        BlockState state = be.getBlockState();
        if (!ICogWheel.isSmallCog(state) || be.getLevel() == null) return;
        Direction.Axis axis = ((IRotate) state.getBlock()).getRotationAxis(state);
        Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        if (axis == Direction.Axis.Y) return;
        for (int a : new int[] {-2, -1, 1, 2}) {
            for (int up : new int[] {-1, 1}) {
                BlockPos at = be.getBlockPos().relative(across, a).above(up * (3 - Math.abs(a)));
                if (be.getLevel().getBlockState(at).getBlock() instanceof KilnDrumBlock) cir.getReturnValue().add(at);
            }
        }
    }
}
