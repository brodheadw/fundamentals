package ai.gsmc.fundamentals.flotation;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class FlotationTests {

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(Fundamentals.id(id));
    }

    /** A bank of {@code cells} two-by-two cells, two deep, along x from x = 1, each stirred by a mixer turned through a cogwheel; returns the root. */
    private static BlockPos bank(GameTestHelper helper, int cells, int rpm) {
        for (int x = 1; x <= 2 * cells; x++) {
            for (int z = 1; z <= 2; z++) for (int y = 1; y <= 2; y++) helper.setBlock(new BlockPos(x, y, z), Flotation.cell());
        }
        for (int c = 0; c < cells; c++) {
            helper.setBlock(new BlockPos(1 + 2 * c, 3, 1), AllBlocks.MECHANICAL_MIXER.getDefaultState());
            // a mixer is a cog: an upright cogwheel beside it, off the tank, turns it
            helper.setBlock(new BlockPos(1 + 2 * c, 3, 0), AllBlocks.COGWHEEL.getDefaultState());
            BlockPos motor = new BlockPos(1 + 2 * c, 4, 0);
            helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
            ((CreativeMotorBlockEntity) helper.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
        }
        return new BlockPos(1, 1, 1);
    }

    private static void charge(FlotationCellBlockEntity cell, int galena) {
        cell.water.fill(new FluidStack(Fluids.WATER, 125 * galena), IFluidHandler.FluidAction.EXECUTE);
        cell.reagent.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("tfmg:creosote")), 1000), IFluidHandler.FluidAction.EXECUTE);
        cell.insert(new ItemStack(item("raw_galena"), galena), false);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public void aTurningBankFloatsGalenaToConcentrate(GameTestHelper helper) {
        BlockPos root = bank(helper, 4, 256);
        helper.runAfterDelay(2, () -> {
            FlotationCellBlockEntity cell = helper.getBlockEntity(root);
            charge(cell, 16);
            helper.succeedWhen(() -> {
                helper.assertTrue(cell.floated + cell.sunk == 16, "all sixteen should pass through the bank; passed " + (cell.floated + cell.sunk)
                        + ", shape " + FlotationShape.of(helper.getLevel(), helper.absolutePos(root)) + ", impellers " + java.util.Arrays.toString(FlotationShape.of(helper.getLevel(), helper.absolutePos(root)).impellers(helper.getLevel()))
                        + ", water " + cell.water.getFluidAmount() + ", reagent " + cell.reagent.getFluidAmount() + ", feed " + cell.feed.getStackInSlot(0));
                helper.assertTrue(cell.froth.getStackInSlot(0).is(item("galena_concentrate")) && cell.floated >= 8,
                        "a four-cell bank should float most of the galena, floated " + cell.floated);
                helper.assertTrue(cell.water.getFluidAmount() == 0, "each item takes 125 mB of water");
            });
        });
    }

    @GameTest(template = "empty")
    public void aStillBankFloatsNothing(GameTestHelper helper) {
        BlockPos root = bank(helper, 2, 0);
        helper.runAfterDelay(2, () -> {
            FlotationCellBlockEntity cell = helper.getBlockEntity(root);
            charge(cell, 4);
            helper.runAfterDelay(60, () -> {
                helper.assertTrue(cell.floated + cell.sunk == 0, "with no turn the impellers draw no air and nothing floats");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public void aLongerBankRecoversMore(GameTestHelper helper) {
        var recipe = (FlotationRecipe) helper.getLevel().getRecipeManager().byKey(Fundamentals.id("flotation/galena_concentrate")).orElseThrow().value();
        helper.assertTrue(FlotationCellBlockEntity.recovered(recipe, 1) < FlotationCellBlockEntity.recovered(recipe, 4)
                && FlotationCellBlockEntity.recovered(recipe, 8) < recipe.recovery(), "each cell should float half of what reaches it, short of the mineral's best");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void aTankThatIsNotAWholeBoxFloatsNothing(GameTestHelper helper) {
        BlockPos root = bank(helper, 1, 256);
        helper.setBlock(new BlockPos(2, 1, 2), net.minecraft.world.level.block.Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            FlotationCellBlockEntity cell = helper.getBlockEntity(root);
            charge(cell, 4);
            helper.runAfterDelay(60, () -> {
                helper.assertTrue(cell.floated + cell.sunk == 0, "three blocks of four are no cell");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public void wallsStandRoundEachCellAndNotInsideOne(GameTestHelper helper) {
        bank(helper, 2, 0);
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(new BlockPos(1, 1, 1), FlotationCellBlock.JOINED.get(Direction.EAST), true);
            helper.assertBlockProperty(new BlockPos(2, 1, 1), FlotationCellBlock.JOINED.get(Direction.EAST), false);
            helper.assertBlockProperty(new BlockPos(3, 1, 1), FlotationCellBlock.JOINED.get(Direction.WEST), false);
            helper.assertBlockProperty(new BlockPos(1, 1, 1), FlotationCellBlock.JOINED.get(Direction.SOUTH), true);
            helper.assertBlockProperty(new BlockPos(2, 1, 1), FlotationCellBlock.PARTITION, FlotationCellBlock.Partition.EAST);
            helper.assertBlockProperty(new BlockPos(1, 1, 1), FlotationCellBlock.PARTITION, FlotationCellBlock.Partition.NONE);
            helper.assertBlockProperty(new BlockPos(3, 2, 1), FlotationCellBlock.LAUNDER, FlotationCellBlock.Partition.NORTH);
            helper.assertBlockProperty(new BlockPos(3, 2, 2), FlotationCellBlock.LAUNDER, FlotationCellBlock.Partition.NONE);
            helper.assertBlockProperty(new BlockPos(3, 2, 1), FlotationCellBlock.IMPELLER, true);
            helper.assertBlockProperty(new BlockPos(4, 2, 1), FlotationCellBlock.IMPELLER, false);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public void aOneBlockDeepTankIsNoCell(GameTestHelper helper) {
        for (int x = 1; x <= 2; x++) for (int z = 1; z <= 2; z++) helper.setBlock(new BlockPos(x, 1, z), Flotation.cell());
        helper.assertFalse(FlotationShape.of(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1))).formed(), "a cell stands at least two deep");
        helper.succeed();
    }
}
