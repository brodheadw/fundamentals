package ai.gsmc.fundamentals.arm;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

import static ai.gsmc.fundamentals.arm.ProgrammableArmBlockEntity.PROGRAMS;

/**
 * The programmable arm in hand records points as Create's arm does, into the program being edited: right-click a block to take
 * from it, again to deposit to it, a third time (or a left-click) to drop it. Sneak and scroll changes the program. The points are
 * kept on the item at their places in the world, so they survive relogs and are seen again when a placed arm is broken.
 */
public class ProgrammableArmItem extends BlockItem {

    public ProgrammableArmItem(Block block, Properties properties) {
        super(block, properties);
    }

    static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static int editing(ItemStack stack) {
        return Math.floorMod(data(stack).getInt("Editing"), PROGRAMS);
    }

    /** The points of the program being edited, at their places in the world. */
    public static ListTag editedPoints(ItemStack stack) {
        return ProgrammableArmBlockEntity.programs(data(stack).getList("Programs", Tag.TAG_LIST))[editing(stack)];
    }

    private static void save(ItemStack stack, ListTag[] programs, int editing) {
        CompoundTag data = data(stack);
        data.put("Programs", ProgrammableArmBlockEntity.list(programs));
        data.putInt("Editing", editing);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, data);
    }

    private static ListTag[] programs(ItemStack stack) {
        return ProgrammableArmBlockEntity.programs(data(stack).getList("Programs", Tag.TAG_LIST));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!ArmInteractionPoint.isInteractable(level, pos, state)) return super.useOn(ctx);
        if (!level.isClientSide) {
            ItemStack stack = ctx.getItemInHand();
            int editing = editing(stack);
            ListTag[] programs = programs(stack);
            ArmInteractionPoint.Mode mode = cycle(programs[editing], level, pos, state);
            save(stack, programs, editing);
            if (ctx.getPlayer() != null) {
                Component name = state.getBlock().getName().withStyle(ChatFormatting.WHITE);
                Component message = mode == null ? Component.translatable("fundamentals.programmable_arm.removed", name).withStyle(ChatFormatting.GRAY)
                        : Component.translatable("create." + mode.getTranslationKey(), name).withColor(mode.getColor());
                ctx.getPlayer().displayClientMessage(Component.empty().append(message).append(program(editing)), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Take, then deposit, then gone, as the point at {@code pos} is clicked again; null when it is gone. */
    private static ArmInteractionPoint.Mode cycle(ListTag points, Level level, BlockPos pos, BlockState state) {
        for (int i = 0; i < points.size(); i++) {
            CompoundTag point = points.getCompound(i);
            if (!NBTHelper.readBlockPos(point, "Pos").equals(pos)) continue;
            if (NBTHelper.readEnum(point, "Mode", ArmInteractionPoint.Mode.class) == ArmInteractionPoint.Mode.DEPOSIT) {
                points.remove(i);
                return null;
            }
            NBTHelper.writeEnum(point, "Mode", ArmInteractionPoint.Mode.DEPOSIT);
            return ArmInteractionPoint.Mode.DEPOSIT;
        }
        ArmInteractionPoint point = ArmInteractionPoint.create(level, pos, state);
        if (point == null) return null;
        point.cycleMode();
        points.add(point.serialize(BlockPos.ZERO));
        return point.getMode();
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !ArmInteractionPoint.isInteractable(level, pos, state);
    }

    /** A left-click drops a point from the program being edited, as it does with Create's arm. */
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (event.getLevel().isClientSide || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                || !(stack.getItem() instanceof ProgrammableArmItem)) return;
        int editing = editing(stack);
        ListTag[] programs = programs(stack);
        if (!programs[editing].removeIf(point -> NBTHelper.readBlockPos((CompoundTag) point, "Pos").equals(event.getPos()))) return;
        save(stack, programs, editing);
        event.getEntity().displayClientMessage(Component.translatable("fundamentals.programmable_arm.removed",
                event.getLevel().getBlockState(event.getPos()).getBlock().getName().withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY)
                .append(program(editing)), true);
        event.setCanceled(true);
    }

    /** Sneak-scroll: the next or previous program, and what it holds. */
    public static void select(Player player, int step) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof ProgrammableArmItem)) return;
        int editing = Math.floorMod(editing(stack) + step, PROGRAMS);
        ListTag[] programs = programs(stack);
        save(stack, programs, editing);
        player.displayClientMessage(summary(editing, programs[editing]).withStyle(ChatFormatting.GOLD), true);
    }

    private static Component program(int index) {
        return Component.translatable("fundamentals.programmable_arm.in_program", index).withStyle(ChatFormatting.GOLD);
    }

    private static net.minecraft.network.chat.MutableComponent summary(int index, ListTag points) {
        return Component.translatable("fundamentals.programmable_arm.editing", index,
                ProgrammableArmBlockEntity.count(points, ArmInteractionPoint.Mode.TAKE), ProgrammableArmBlockEntity.count(points, ArmInteractionPoint.Mode.DEPOSIT));
    }

    // Create's arm warns of points left out of reach where it is set down; the block entity drops them
    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack stack, BlockState state) {
        if (!level.isClientSide && player != null) {
            int outside = 0;
            for (ListTag program : programs(stack)) {
                for (Tag point : program) if (!ProgrammableArmBlockEntity.inRange(point, pos)) outside++;
            }
            if (outside > 0) player.displayClientMessage(Component.translatable("create.mechanical_arm.points_outside_range", outside).withStyle(ChatFormatting.RED), true);
        }
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().append(program(editing(stack)).copy().withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ListTag[] programs = programs(stack);
        for (int i = 0; i < PROGRAMS; i++) {
            if (!programs[i].isEmpty()) tooltip.add(summary(i, programs[i]).withStyle(i == editing(stack) ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.fundamentals.programmable_arm").withStyle(ChatFormatting.DARK_GRAY));
    }
}
