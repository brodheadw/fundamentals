package ai.gsmc.fundamentals.mixin;

import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create asks only the driving side whether two blocks mesh: a small cogwheel driving a kiln's girth gear needs this half. */
@Mixin(value = RotationPropagator.class, remap = false)
public abstract class KilnGearMeshMixin {

    @Inject(method = "getRotationSpeedModifier", at = @At("HEAD"), cancellable = true)
    private static void fundamentals$kilnGear(KineticBlockEntity from, KineticBlockEntity to, CallbackInfoReturnable<Float> cir) {
        // half as fast, the other way: a small cogwheel turning a large one
        if (to instanceof KilnDrumBlockEntity drum && drum.meshes() && drum.meshesWith(from.getBlockPos(), from.getBlockState())) cir.setReturnValue(-0.5F);
    }
}
