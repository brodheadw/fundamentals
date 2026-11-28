package ai.gsmc.fundamentals.mixin;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ArmBlockEntity.class, remap = false)
public interface ArmBlockEntityAccessor {

    @Accessor("interactionPointTag")
    void fundamentals$setPoints(ListTag points);

    @Accessor("updateInteractionPoints")
    void fundamentals$setUpdatePoints(boolean update);

    @Accessor("heldItem")
    ItemStack fundamentals$held();

    @Accessor("goggles")
    boolean fundamentals$goggles();

    @Accessor("phase")
    void fundamentals$setPhase(ArmBlockEntity.Phase phase);

    @Accessor("chasedPointIndex")
    void fundamentals$setTarget(int index);

    @Accessor("chasedPointProgress")
    void fundamentals$setProgress(float progress);
}
