package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.automaton.Automata;
import ai.gsmc.fundamentals.automaton.BatteryPackBlock;
import ai.gsmc.fundamentals.automaton.BatteryPackItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class GolemTests {

    @GameTest(template = "empty")
    public void aWornPackSpendsACellToTopUpCellChargedGear(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack pack = new ItemStack(Automata.batteryPack());
        BatteryPackItem.setCells(pack, 4);
        player.setItemSlot(EquipmentSlot.CHEST, pack);
        ItemStack anchor = new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("reality_anchor")));
        int quarter = anchor.getMaxDamage() / 4;
        anchor.setDamageValue(quarter * 2);
        player.getInventory().setItem(0, anchor);
        helper.assertTrue(BatteryPackItem.topUp(player, pack), "a worn pack tops up a run-down anchor");
        helper.assertTrue(anchor.getDamageValue() == quarter, "by a quarter: " + anchor.getDamageValue());
        helper.assertTrue(BatteryPackItem.cells(pack) == 3, "and spends one cell: " + BatteryPackItem.cells(pack));
        anchor.setDamageValue(0);
        helper.assertTrue(!BatteryPackItem.topUp(player, pack) && BatteryPackItem.cells(pack) == 3, "full gear takes nothing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void aCellGoesIntoAPlacedPackUntilItIsFull(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at, Automata.batteryPack().defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cells = new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("lead_acid_cell")), 6);
        player.setItemInHand(InteractionHand.MAIN_HAND, cells);
        BlockPos abs = helper.absolutePos(at);
        for (int i = 0; i < 6; i++) {
            helper.getBlockState(at).useItemOn(cells, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        }
        helper.assertTrue(helper.getBlockState(at).getValue(BatteryPackBlock.CELLS) == 4, "a small pack takes four cells");
        helper.assertTrue(cells.getCount() == 2, "and leaves the rest in hand: " + cells.getCount());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void bothGolemsAndBothPacksHaveRecipesAndTheBronzeGolemFoldsIntoItsOwnItem(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String step : new String[] {"battery_pack", "large_battery_pack", "automaton", "bronze_golem"}) {
            helper.assertTrue(recipes.byKey(Fundamentals.id("automaton/" + step)).isPresent(), "a recipe makes " + step);
        }
        var golem = Automata.bronze().create(helper.getLevel());
        helper.assertTrue(golem != null && golem.pickupItem() == Automata.bronzeItem(), "a bronze golem folds into a bronze golem item");
        helper.assertTrue(golem.getMaxHealth() > Automata.entity().create(helper.getLevel()).getMaxHealth(), "and is tougher than the brass golem");
        helper.succeed();
    }
}
