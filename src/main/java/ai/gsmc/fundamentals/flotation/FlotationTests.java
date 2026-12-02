package ai.gsmc.fundamentals.flotation;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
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

    /** A bank of {@code cells} along x from x = 2, turned by a creative motor at x = 1; returns the root cell. */
    private static BlockPos bank(GameTestHelper helper, int cells, int rpm) {
        for (int x = 2; x < 2 + cells; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), Flotation.cell().defaultBlockState().setValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS, Direction.Axis.X));
        }
        BlockPos motor = new BlockPos(1, 2, 1);
        helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) helper.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
        return new BlockPos(2, 2, 1);
    }

    private static void charge(FlotationCellBlockEntity cell, int galena) {
        cell.water.fill(new FluidStack(Fluids.WATER, 2000), IFluidHandler.FluidAction.EXECUTE);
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
                helper.assertTrue(cell.floated + cell.sunk == 16, "all sixteen should pass through the bank");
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
}
