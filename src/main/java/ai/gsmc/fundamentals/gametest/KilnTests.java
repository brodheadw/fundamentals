package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.kiln.Kiln;
import ai.gsmc.fundamentals.kiln.KilnDrumBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import ai.gsmc.fundamentals.kiln.KilnDrumBlock;
import com.drmangotea.tfmg.registry.TFMGBlocks;
import com.drmangotea.tfmg.registry.TFMGFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class KilnTests {

    /** Four drum lengths along +x at row z, turned from the west by a motor, a burner under the east (hot) end, a chest past it. */
    private static BlockPos kiln(GameTestHelper helper, int z, int rpm, BlazeBurnerBlock.HeatLevel heat) {
        for (int x = 2; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 2, z), Kiln.drum().defaultBlockState().setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        }
        BlockPos burner = new BlockPos(5, 1, z);
        helper.setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
        ((BlazeBurnerBlockEntity) helper.getBlockEntity(burner)).isCreative = true;
        BlockPos motor = new BlockPos(1, 2, z);
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) helper.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
        helper.setBlock(new BlockPos(6, 2, z), Blocks.CHEST);
        return new BlockPos(2, 2, z);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(Fundamentals.id(id));
    }

    private static void feed(GameTestHelper helper, BlockPos feed, Item item) {
        // the motor's speed reaches the drum a tick after it is set
        helper.runAfterDelay(2, () -> {
            KilnDrumBlockEntity drum = helper.getBlockEntity(feed);
            helper.assertTrue(drum.insert(new ItemStack(item, 4), false).isEmpty(), "the feed end takes four");
            helper.assertTrue(((KilnDrumBlockEntity) helper.getBlockEntity(feed.east())).insert(new ItemStack(item), true).getCount() == 1,
                    "only the feed end takes a charge");
        });
    }

    private static int inChest(GameTestHelper helper, int z, Item item) {
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(6, 2, z));
        int count = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).is(item)) count += chest.getItem(i).getCount();
        }
        return count;
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public void aSlowKilnRoastsBastnasiteOnItsWayToTheHotEnd(GameTestHelper helper) {
        feed(helper, kiln(helper, 1, 32, BlazeBurnerBlock.HeatLevel.KINDLED), item("bastnasite_concentrate"));
        helper.succeedWhen(() -> helper.assertTrue(inChest(helper, 1, item("roasted_bastnasite")) == 4,
                "four roasted bastnasite out of the hot end, not " + inChest(helper, 1, item("roasted_bastnasite"))));
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public void tooFastOrTooCoolTheChargePassesThroughRaw(GameTestHelper helper) {
        // at 256 RPM bastnasite lies 30 ticks above 600 °C, not the 100 it needs; a kindled kiln never reaches clinker's 1,450
        feed(helper, kiln(helper, 1, 256, BlazeBurnerBlock.HeatLevel.KINDLED), item("bastnasite_concentrate"));
        feed(helper, kiln(helper, 4, 32, BlazeBurnerBlock.HeatLevel.KINDLED), item("cement_raw_meal"));
        helper.succeedWhen(() -> {
            helper.assertTrue(inChest(helper, 1, item("bastnasite_concentrate")) == 4, "the fast kiln passes the bastnasite raw");
            helper.assertTrue(inChest(helper, 4, item("cement_raw_meal")) == 4, "the kindled kiln passes the raw meal unburnt");
            helper.assertTrue(inChest(helper, 4, item("cement_clinker")) == 0, "and makes no clinker");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public void aSeethingKilnBurnsClinker(GameTestHelper helper) {
        feed(helper, kiln(helper, 1, 32, BlazeBurnerBlock.HeatLevel.SEETHING), item("cement_raw_meal"));
        helper.succeedWhen(() -> helper.assertTrue(inChest(helper, 1, item("cement_clinker")) == 4, "four clinker out of a seething kiln"));
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public void aFireboxBurningPropaneBurnsClinker(GameTestHelper helper) {
        BlockPos feed = kiln(helper, 1, 32, BlazeBurnerBlock.HeatLevel.SEETHING);
        BlockPos firebox = new BlockPos(5, 1, 1);
        helper.setBlock(firebox, TFMGBlocks.FIREBOX.getDefaultState());
        IFluidHandler tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(firebox), null);
        helper.assertTrue(tank != null && tank.fill(new FluidStack(TFMGFluids.PROPANE.get(), 8000), IFluidHandler.FluidAction.EXECUTE) > 0, "the firebox takes propane");
        feed(helper, feed, item("cement_raw_meal"));
        helper.succeedWhen(() -> helper.assertTrue(inChest(helper, 1, item("cement_clinker")) == 4,
                "four clinker out of a propane-fired kiln, not " + inChest(helper, 1, item("cement_clinker"))));
    }
    private static void drum(GameTestHelper helper, int x, int y, int z) {
        helper.setBlock(new BlockPos(x, y, z), Kiln.drum().defaultBlockState().setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
    }

    private static void motor(GameTestHelper helper, BlockPos at, int rpm) {
        helper.setBlock(at, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) helper.getBlockEntity(at)).generatedSpeed.setValue(rpm);
    }

    private static float speed(GameTestHelper helper, int x, int y, int z) {
        return ((KineticBlockEntity) helper.getBlockEntity(new BlockPos(x, y, z))).getSpeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void aTwoWideKilnTurnsAsOneFromOneDrivenLength(GameTestHelper helper) {
        for (int x = 2; x <= 4; x++) for (int y = 2; y <= 3; y++) for (int z = 2; z <= 3; z++) drum(helper, x, y, z);
        motor(helper, new BlockPos(1, 2, 2), 32);
        helper.succeedWhen(() -> {
            for (int x = 2; x <= 4; x++) for (int y = 2; y <= 3; y++) for (int z = 2; z <= 3; z++) {
                helper.assertTrue(speed(helper, x, y, z) == 32, "every length of the wide kiln turns at 32, not " + speed(helper, x, y, z) + " at " + x + "," + y + "," + z);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public void aWideKilnIsFiredFromUnderItsBottomLayer(GameTestHelper helper) {
        for (int x = 2; x <= 5; x++) for (int y = 2; y <= 3; y++) for (int z = 2; z <= 3; z++) drum(helper, x, y, z);
        BlockPos burner = new BlockPos(5, 1, 3);
        helper.setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED));
        ((BlazeBurnerBlockEntity) helper.getBlockEntity(burner)).isCreative = true;
        motor(helper, new BlockPos(1, 2, 2), 32);
        helper.setBlock(new BlockPos(6, 3, 2), Blocks.CHEST);
        // the top row has no fire under it; the drum's gas heats it all the same
        helper.runAfterDelay(2, () -> helper.assertTrue(((KilnDrumBlockEntity) helper.getBlockEntity(new BlockPos(2, 3, 2)))
                .insert(new ItemStack(item("bastnasite_concentrate"), 4), false).isEmpty(), "the top row's feed end takes four"));
        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(6, 3, 2));
            int roasted = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(item("roasted_bastnasite"))) roasted += chest.getItem(i).getCount();
            helper.assertTrue(roasted == 4, "four roasted bastnasite out of the top row's hot end, not " + roasted);
        });
    }

    private static void cog(GameTestHelper helper, BlockPos at) {
        helper.setBlock(at, AllBlocks.COGWHEEL.getDefaultState().setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.X));
    }

    private static boolean geared(GameTestHelper helper, int x, int y, int z) {
        return helper.getBlockState(new BlockPos(x, y, z)).getValue(KilnDrumBlock.GEARED);
    }

    /** Fits a girth gear round the cross-section of {@code at} as a player does, and checks the gear was used. */
    private static void fit(GameTestHelper helper, BlockPos at) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Kiln.girthGear()));
        helper.useBlock(at, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "fitting the girth gear uses it");
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void theGirthGearDrivesASmallCogwheelOnItsDiagonal(GameTestHelper helper) {
        for (int x = 2; x <= 5; x++) drum(helper, x, 2, 2);
        fit(helper, new BlockPos(3, 2, 2));
        cog(helper, new BlockPos(3, 3, 3));
        motor(helper, new BlockPos(1, 2, 2), 32);
        helper.succeedWhen(() -> helper.assertTrue(speed(helper, 3, 3, 3) == -64,
                "a large gear turns a small cog twice as fast the other way: -64, not " + speed(helper, 3, 3, 3)));
    }

    /** A kiln {@code size} across at x 2 to 4 and z from {@code z}, a gear fitted round x 3, and a small cogwheel at x 3 driven at 64 RPM. */
    private static void geared(GameTestHelper helper, int size, int z, boolean fitted, int cogY, int cogZ) {
        for (int x = 2; x <= 4; x++) for (int y = 2; y < 2 + size; y++) for (int dz = 0; dz < size; dz++) drum(helper, x, y, z + dz);
        if (fitted) fit(helper, new BlockPos(3, 2, z));
        cog(helper, new BlockPos(3, cogY, cogZ));
        motor(helper, new BlockPos(2, cogY, cogZ), 64);
    }

    /** After two seconds, every length of the kiln at z turns at {@code rpm}. */
    private static void turns(GameTestHelper helper, int size, int z, float rpm) {
        for (int x = 2; x <= 4; x++) for (int y = 2; y < 2 + size; y++) for (int dz = 0; dz < size; dz++) {
            float at = speed(helper, x, y, z + dz);
            helper.assertTrue(Math.abs(at - rpm) < 0.01, "the kiln at z " + z + " turns at " + rpm + ", not " + at + " at " + x + "," + y + "," + (z + dz));
        }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void aSmallCogwheelOnTheGirthGearsDiagonalDrivesANarrowKiln(GameTestHelper helper) {
        geared(helper, 1, 2, true, 3, 3);
        // no gear fitted: a cogwheel on the diagonal touches nothing
        geared(helper, 1, 8, false, 3, 9);
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(geared(helper, 3, 2, 2) && !geared(helper, 2, 2, 2), "the gear goes round the length it was fitted to");
            turns(helper, 1, 2, -32);
            turns(helper, 1, 8, 0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void aPinionTwoOutAndOneUpFromACornerDrivesATwoWideKiln(GameTestHelper helper) {
        // the axis is on the seam at y 3, z 3: the pinion's centre stands 2.5 out and 1.5 up from it, on the gear's teeth
        geared(helper, 2, 2, true, 4, 5);
        helper.runAtTickTime(40, () -> {
            for (int y = 2; y <= 3; y++) for (int z = 2; z <= 3; z++) helper.assertTrue(geared(helper, 3, y, z), "the gear goes round the whole cross-section");
            helper.assertTrue(!geared(helper, 2, 2, 2) && !geared(helper, 4, 3, 3), "and only that one");
            turns(helper, 2, 2, -64F / 5);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void aPinionOnTheCornerDiagonalStandsInsideATwoWideKilnsRing(GameTestHelper helper) {
        geared(helper, 2, 2, true, 4, 4);
        helper.runAtTickTime(40, () -> {
            turns(helper, 2, 2, 0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void aPinionThreeOutAndTwoUpFromTheAxisDrivesAThreeWideKiln(GameTestHelper helper) {
        // the axis runs through y 3, z 3; the pinion at y 5, z 6 stands three out and two up from it
        geared(helper, 3, 2, true, 5, 6);
        helper.runAtTickTime(40, () -> {
            turns(helper, 3, 2, -64F / 7);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void aPinionOnTheCornerDiagonalStandsInsideAThreeWideKilnsRing(GameTestHelper helper) {
        // one block nearer than three out and two up, it stands inside the ring and drives nothing
        geared(helper, 3, 2, true, 5, 5);
        helper.runAtTickTime(40, () -> {
            turns(helper, 3, 2, 0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void breakingAGearedLengthDropsTheGearAndTakesItOffTheCrossSection(GameTestHelper helper) {
        for (int x = 2; x <= 4; x++) for (int y = 2; y <= 3; y++) for (int z = 2; z <= 3; z++) drum(helper, x, y, z);
        fit(helper, new BlockPos(3, 2, 2));
        helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(3, 3, 3)), true);
        helper.assertTrue(!geared(helper, 3, 2, 2) && !geared(helper, 3, 3, 2) && !geared(helper, 3, 2, 3), "the rest of the ring loses the gear");
        helper.assertItemEntityPresent(Kiln.girthGear(), new BlockPos(3, 3, 3), 2);
        helper.succeed();
    }

    /** A narrow kiln saved before gears were fitted by hand, driven through its old gear: where one length in four had one. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public void anOldNarrowKilnDrivenThroughItsGearKeepsIt(GameTestHelper helper) {
        int old = -1;
        for (int x = 2; x <= 5; x++) if (Math.floorMod(helper.absolutePos(new BlockPos(x, 2, 2)).getX(), 4) == 1) old = x;
        int at = old;
        for (int x = 2; x <= 5; x++) {
            drum(helper, x, 2, 2);
            drum(helper, x, 2, 8);
            // as it was read from a save made before
            for (int z : new int[] {2, 8}) helper.getBlockEntity(new BlockPos(x, 2, z)).loadWithComponents(new CompoundTag(), helper.getLevel().registryAccess());
        }
        cog(helper, new BlockPos(at, 3, 3));
        motor(helper, new BlockPos(at - 1, 3, 3), 64);
        // no cogwheel on the old gear's diagonal: nothing to keep
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(geared(helper, at, 2, 2), "the old gear is fitted");
            for (int x = 2; x <= 5; x++) helper.assertTrue(x == at || !geared(helper, x, 2, 2), "and no other");
            for (int x = 2; x <= 5; x++) helper.assertTrue(!geared(helper, x, 2, 8), "a kiln with no cogwheel on it gets none");
            for (int x = 2; x <= 5; x++) helper.assertTrue(speed(helper, x, 2, 2) == -32, "the kiln still turns at -32, not " + speed(helper, x, 2, 2));
            helper.succeed();
        });
    }
}
