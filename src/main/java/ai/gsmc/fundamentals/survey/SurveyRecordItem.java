package ai.gsmc.fundamentals.survey;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A survey's printout: what a seismograph or a muon telescope saw, for a holotable to show. */
public class SurveyRecordItem extends Item {

    public SurveyRecordItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(SurveyRecord record) {
        ItemStack stack = new ItemStack(Survey.surveyRecord());
        stack.set(SurveyRecord.COMPONENT, record);
        return stack;
    }

    /** Paper used on an instrument prints what it holds; a recorder with nothing to print says so. */
    public static ItemInteractionResult print(SurveyRecord record, ItemStack held, Level level, Player player) {
        if (!held.is(Items.PAPER)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (record == null) {
            player.displayClientMessage(Component.translatable("message.fundamentals.survey_record.nothing").withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.FAIL;
        }
        held.consume(1, player);
        player.getInventory().placeItemBackInInventory(of(record));
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SurveyRecord record = stack.get(SurveyRecord.COMPONENT);
        String key = "tooltip.fundamentals.survey_record.";
        if (record == null) {
            tooltip.add(Component.translatable(key + "blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable(key + record.method(), record.origin().getX(), record.origin().getY(), record.origin().getZ()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(key + "size", record.sizeX() * record.cell(), record.sizeY() * record.cell(), record.sizeZ() * record.cell(), record.cell())
                .withStyle(ChatFormatting.DARK_GRAY));
        int voids = record.count(Ground.VOID), ore = record.count(Ground.ORE), fluid = record.count(Ground.WATER) + record.count(Ground.LAVA),
                oil = record.count(Ground.OIL), built = record.count(Ground.STRUCTURE);
        tooltip.add(Component.translatable(key + "found", voids, ore, fluid, oil, built).withStyle(oil > 0 ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
    }
}
