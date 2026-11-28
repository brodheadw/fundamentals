package ai.gsmc.fundamentals.mixin;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmVisual;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.ArrayList;

@Mixin(value = ArmVisual.class, remap = false)
public interface ArmVisualAccessor {

    @Accessor("base")
    TransformedInstance fundamentals$base();

    @Accessor("lowerBody")
    TransformedInstance fundamentals$lowerBody();

    @Accessor("upperBody")
    TransformedInstance fundamentals$upperBody();

    @Accessor("claw")
    TransformedInstance fundamentals$claw();

    @Accessor("clawGrips")
    ArrayList<TransformedInstance> fundamentals$clawGrips();
}
