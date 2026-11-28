package ai.gsmc.fundamentals.fission;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/** The block entity that speaks for a whole plant: its parts pass it their pipes, hoppers, clicks, signals and goggles. */
public interface PlantController {

    Structure.Plan plan();

    Direction facing();

    BlockPos origin();

    boolean dismantling();

    /** Takes the plant down, giving back its kit and what it holds if {@code drop}. */
    void dismantle(boolean drop);

    /** The fluid handler behind a port, named as in the plan; "controller" is the controller's own block. */
    default IFluidHandler fluid(String port) { return null; }

    default IItemHandler items(String port) { return null; }

    default int signal() { return 0; }

    default void partSignal(BlockPos pos, boolean powered) {}

    default ItemInteractionResult use(Player player, InteractionHand hand, ItemStack stack) { return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; }

    boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking);

    default String portAt(BlockPos pos) {
        return pos.equals(origin()) ? "controller" : Structure.port(origin(), facing(), plan(), pos);
    }
}
