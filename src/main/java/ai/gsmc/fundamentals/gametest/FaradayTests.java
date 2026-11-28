package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.air.FaradayCage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class FaradayTests {

    @GameTest(template = "empty", timeoutTicks = 60)
    public void aClosedMeshShellIsACageAndAGapOpensIt(GameTestHelper helper) {
        BlockPos centre = new BlockPos(1, 2, 1);
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, 1, 1))) {
            helper.setBlock(pos, pos.equals(centre) ? Blocks.AIR.defaultBlockState()
                    : pos.getY() == centre.getY() && pos.getX() == 0 ? FaradayCage.pane().defaultBlockState() : FaradayCage.mesh().defaultBlockState());
        }
        helper.assertTrue(FaradayCage.enclosed(helper.getLevel(), helper.absolutePos(centre)), "a closed shell of mesh and pane is a cage");
        helper.assertFalse(FaradayCage.enclosed(helper.getLevel(), helper.absolutePos(centre.above(2))), "and above it is not inside");
        helper.setBlock(centre.east(), Blocks.AIR);
        // the answer is held a second
        helper.runAfterDelay(21, () -> {
            helper.assertFalse(FaradayCage.enclosed(helper.getLevel(), helper.absolutePos(centre)), "a gap in the wall opens the cage");
            helper.setBlock(centre.east(), Blocks.STONE);
            helper.runAfterDelay(21, () -> {
                helper.assertFalse(FaradayCage.enclosed(helper.getLevel(), helper.absolutePos(centre)), "stone is no shield");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public void steelWoolPolishesRoseQuartzAsSandpaperDoes(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack wool = new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("steel_wool")));
        helper.assertTrue(wool.is(TagKey.create(Registries.ITEM, ResourceLocation.parse("create:sandpaper"))) && wool.getMaxDamage() > 8 * 4,
                "steel wool is sandpaper to Create's deployers and lasts many sheets: " + wool.getMaxDamage());
        player.setItemInHand(InteractionHand.MAIN_HAND, wool);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:rose_quartz"))));
        wool.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        held.finishUsingItem(helper.getLevel(), player);
        var polished = BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:polished_rose_quartz"));
        helper.assertTrue(player.getInventory().contains(new ItemStack(polished)), "the rose quartz comes back polished");
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).getDamageValue() == 1, "and the pad has worn by one use");
        helper.succeed();
    }
}
