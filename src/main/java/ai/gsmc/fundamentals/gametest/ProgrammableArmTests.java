package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.arm.ProgrammableArm;
import ai.gsmc.fundamentals.arm.ProgrammableArmBlockEntity;
import ai.gsmc.fundamentals.arm.ProgrammableArmItem;
import ai.gsmc.fundamentals.mixin.ArmBlockEntityAccessor;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class ProgrammableArmTests {

    private static final BlockPos FLOOR = new BlockPos(2, 1, 2), ARM = new BlockPos(2, 2, 2), COG = new BlockPos(3, 2, 2), MOTOR = new BlockPos(3, 1, 2);

    /** Right-clicks {@code pos} with the arm in hand, as a player recording points does. */
    private static void click(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
    }

    private static Player holdingArm(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ProgrammableArm.item()));
        return player;
    }

    private static void depot(GameTestHelper helper, BlockPos pos, Item item) {
        helper.setBlock(pos, AllBlocks.DEPOT.getDefaultState());
        if (item != null) handler(helper, pos).insertItem(0, new ItemStack(item, 16), false);
    }

    private static IItemHandler handler(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), null);
    }

    private static int count(GameTestHelper helper, BlockPos pos, Item item) {
        IItemHandler handler = handler(helper, pos);
        int n = 0;
        for (int i = 0; i < handler.getSlots(); i++) if (handler.getStackInSlot(i).is(item)) n += handler.getStackInSlot(i).getCount();
        return n;
    }

    /** The arm set down from the hand, its programs with it, beside a cogwheel turned by a motor, as Create's arm is driven. */
    private static ProgrammableArmBlockEntity place(GameTestHelper helper, Player player) {
        helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.UP));
        ((CreativeMotorBlockEntity) helper.getBlockEntity(MOTOR)).generatedSpeed.setValue(64);
        helper.setBlock(COG, AllBlocks.COGWHEEL.getDefaultState().setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.Y));
        helper.setBlock(FLOOR, Blocks.STONE);
        click(helper, player, FLOOR);
        return helper.getBlockEntity(ARM);
    }

    @GameTest(template = "empty")
    public void programsRideTheItemAndSurviveASave(GameTestHelper helper) {
        BlockPos source = new BlockPos(1, 2, 2), target = new BlockPos(2, 2, 3);
        depot(helper, source, null);
        depot(helper, target, null);
        Player player = holdingArm(helper);
        click(helper, player, source);
        ProgrammableArmItem.select(player, 1);
        click(helper, player, target);
        click(helper, player, target);
        helper.assertTrue(ProgrammableArmItem.editing(player.getMainHandItem()) == 1 && ProgrammableArmItem.editedPoints(player.getMainHandItem()).size() == 1,
                "the second click on the target makes it program 1's output");
        ProgrammableArmBlockEntity arm = place(helper, player);
        helper.assertTrue(arm.program(0).size() == 1 && arm.program(1).size() == 1, "the placed arm has a point in each of programs 0 and 1");
        helper.assertTrue(NBTHelper.readBlockPos(arm.program(0).getCompound(0), "Pos").equals(source.subtract(ARM)), "program 0's point is held relative to the arm");

        BlockEntity loaded = BlockEntity.loadStatic(arm.getBlockPos(), arm.getBlockState(), arm.saveWithFullMetadata(helper.getLevel().registryAccess()),
                helper.getLevel().registryAccess());
        helper.assertTrue(loaded instanceof ProgrammableArmBlockEntity copy && copy.program(0).equals(arm.program(0)) && copy.program(1).equals(arm.program(1))
                && copy.program(2).isEmpty(), "the programs survive a save and load");

        ItemStack dropped = new ItemStack(ProgrammableArm.item());
        dropped.applyComponents(arm.collectComponents());
        CompoundTag point = ProgrammableArmItem.editedPoints(dropped).getCompound(0);
        helper.assertTrue(NBTHelper.readBlockPos(point, "Pos").equals(helper.absolutePos(source)), "a broken arm's item keeps program 0's point where it is in the world");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Fundamentals.id("programmable_arm"))
                .map(recipe -> recipe.value().getIngredients().stream().allMatch(i -> i.getItems().length > 0)).orElse(false), "the arm has a recipe whose every ingredient exists");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public void theSignalPicksTheProgramAndAHandOffFinishesFirst(GameTestHelper helper) {
        BlockPos ironFrom = new BlockPos(1, 2, 2), ironTo = new BlockPos(3, 2, 3), goldFrom = new BlockPos(2, 2, 1), goldTo = new BlockPos(1, 2, 1);
        BlockPos comparator = new BlockPos(2, 2, 3), chest = new BlockPos(2, 2, 4);
        depot(helper, ironFrom, Items.IRON_INGOT);
        depot(helper, ironTo, null);
        depot(helper, goldFrom, Items.GOLD_INGOT);
        depot(helper, goldTo, null);
        // a comparator reading a chest gives the arm 0 while the chest is empty and 1 once anything is in it
        helper.setBlock(chest, Blocks.CHEST);
        helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.SOUTH));
        Player player = holdingArm(helper);
        click(helper, player, ironFrom);
        click(helper, player, ironTo);
        click(helper, player, ironTo);
        ProgrammableArmItem.select(player, 1);
        click(helper, player, goldFrom);
        click(helper, player, goldTo);
        click(helper, player, goldTo);
        ProgrammableArmBlockEntity arm = place(helper, player);
        ArmBlockEntityAccessor hand = (ArmBlockEntityAccessor) arm;
        boolean[] switched = {false};
        helper.onEachTick(() -> {
            ItemStack held = hand.fundamentals$held();
            if (held.is(Items.IRON_INGOT)) {
                helper.assertTrue(arm.activeProgram() == 0, "the arm keeps program 0 while it holds program 0's iron");
                if (!switched[0]) {
                    ((ChestBlockEntity) helper.getBlockEntity(chest)).setItem(0, new ItemStack(Items.STICK));
                    switched[0] = true;
                }
            }
            helper.assertTrue(count(helper, ironFrom, Items.IRON_INGOT) + count(helper, ironTo, Items.IRON_INGOT) + (held.is(Items.IRON_INGOT) ? held.getCount() : 0) == 16,
                    "no iron made or lost");
            helper.assertTrue(count(helper, goldFrom, Items.GOLD_INGOT) + count(helper, goldTo, Items.GOLD_INGOT) + (held.is(Items.GOLD_INGOT) ? held.getCount() : 0) == 16,
                    "no gold made or lost");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(switched[0], "the arm picked up iron at signal 0");
            helper.assertTrue(count(helper, ironTo, Items.IRON_INGOT) == 16 && count(helper, goldTo, Items.IRON_INGOT) == 0,
                    "the iron in hand went to program 0's output, not program 1's");
            helper.assertTrue(count(helper, goldTo, Items.GOLD_INGOT) == 16, "at signal 1 program 1 moves the gold, " + count(helper, goldTo, Items.GOLD_INGOT) + " so far");
            helper.assertTrue(arm.activeProgram() == 1 && arm.getBlockState().getAnalogOutputSignal(helper.getLevel(), arm.getBlockPos()) == 1,
                    "a comparator reads program 1");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public void theFilterLetsOnlyItsItemThrough(GameTestHelper helper) {
        BlockPos ironFrom = new BlockPos(1, 2, 2), goldFrom = new BlockPos(2, 2, 1), target = new BlockPos(3, 2, 3);
        depot(helper, ironFrom, Items.IRON_INGOT);
        depot(helper, goldFrom, Items.GOLD_INGOT);
        depot(helper, target, null);
        Player player = holdingArm(helper);
        click(helper, player, goldFrom);
        click(helper, player, ironFrom);
        click(helper, player, target);
        click(helper, player, target);
        ProgrammableArmBlockEntity arm = place(helper, player);
        arm.getBehaviour(FilteringBehaviour.TYPE).setFilter(new ItemStack(Items.IRON_INGOT));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, target, Items.IRON_INGOT) == 16, "the arm moves the iron its filter names: " + count(helper, target, Items.IRON_INGOT));
            helper.assertTrue(count(helper, goldFrom, Items.GOLD_INGOT) == 16 && count(helper, target, Items.GOLD_INGOT) == 0, "and leaves the gold where it lies");
            BlockEntity loaded = BlockEntity.loadStatic(arm.getBlockPos(), arm.getBlockState(), arm.saveWithFullMetadata(helper.getLevel().registryAccess()),
                    helper.getLevel().registryAccess());
            helper.assertTrue(loaded instanceof ProgrammableArmBlockEntity copy && copy.getBehaviour(FilteringBehaviour.TYPE).getFilter().is(Items.IRON_INGOT),
                    "the filter survives a save");
        });
    }
}
