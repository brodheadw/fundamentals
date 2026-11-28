package ai.gsmc.fundamentals.fission;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Supplier;

/** A plant in kit form: used on the ground, it stands the whole plant up, running away from you, if there is room for it. */
public class PlantKitItem extends Item {

    private final String plan;
    private final Supplier<Block> controller;

    public PlantKitItem(Properties properties, String plan, Supplier<Block> controller) {
        super(properties);
        this.plan = plan;
        this.controller = controller;
    }

    /** Stands the plant up with its controller at {@code origin}; false if anything is in the way. */
    public static boolean erect(Level level, BlockPos origin, Direction facing, String name, Block controller) {
        Structure.Plan plan = Structure.plan(name);
        if (Structure.blocked(level, origin, facing, plan) != null) return false;
        level.setBlock(origin, controller.defaultBlockState().setValue(PlantBlock.FACING, facing), Block.UPDATE_ALL);
        Structure.build(level, origin, facing, plan);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos).canBeReplaced(new BlockPlaceContext(context))) pos = pos.relative(context.getClickedFace());
        Structure.Plan plan = Structure.plan(this.plan);
        BlockPos origin = pos.above(plan.lift());
        Direction facing = context.getHorizontalDirection();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos blocked = Structure.blocked(level, origin, facing, plan);
        if (blocked != null) {
            if (context.getPlayer() != null) context.getPlayer().displayClientMessage(Component.translatable("message.fundamentals.plant_blocked",
                    blocked.getX(), blocked.getY(), blocked.getZ()).withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        erect(level, origin, facing, this.plan, controller.get());
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.fundamentals." + plan).withStyle(ChatFormatting.GRAY));
    }
}
