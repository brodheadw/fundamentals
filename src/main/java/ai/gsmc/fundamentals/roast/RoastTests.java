package ai.gsmc.fundamentals.roast;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class RoastTests {

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(Fundamentals.id(id));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(Fundamentals.id(id));
    }

    private static <T extends ColumnBlockEntity> T column(GameTestHelper helper, String id, int height, Class<T> type) {
        for (int y = 1; y <= height; y++) helper.setBlock(new BlockPos(1, y, 1), block(id));
        return type.cast(helper.getBlockEntity(new BlockPos(1, 1, 1)));
    }

    private static RoasterBlockEntity roaster(GameTestHelper helper, double celsius) {
        RoasterBlockEntity bed = column(helper, "fluid_bed_roaster", 2, RoasterBlockEntity.class);
        bed.celsius = celsius;
        bed.air.fill(new FluidStack(Roast.air(), 2000), IFluidHandler.FluidAction.EXECUTE);
        bed.accept(new ItemStack(item("raw_sphalerite"), 8), false);
        return bed;
    }

    @GameTest(template = "empty")
    public void aHotBedRoastsSphaleriteAndKeepsItselfHot(GameTestHelper helper) {
        RoasterBlockEntity bed = roaster(helper, 960);
        helper.succeedWhen(() -> {
            helper.assertTrue(bed.calcine.getStackInSlot(0).is(item("zinc_oxide")) && bed.calcine.getStackInSlot(0).getCount() >= 4,
                    "a lit bed should roast sphalerite to zinc oxide");
            helper.assertTrue(bed.gas.getFluidAmount() >= 500, "the roast should give 125 mB of sulfur dioxide an item");
            helper.assertTrue(bed.celsius > 940, "a fed bed should hold its own heat with no burner under it");
        });
    }

    @GameTest(template = "empty")
    public void aColdBedOrABedWithoutAirRoastsNothing(GameTestHelper helper) {
        RoasterBlockEntity cold = roaster(helper, ColumnBlockEntity.AMBIENT);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(cold.calcine.getStackInSlot(0).isEmpty(), "sphalerite should not roast in a cold bed");
            cold.celsius = 960;
            cold.air.setFluid(FluidStack.EMPTY);
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(cold.calcine.getStackInSlot(0).isEmpty(), "with no air the bed slumps and nothing roasts");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public void theRoasterGasLeavesByTheTopAndTheAirGoesInAtTheBed(GameTestHelper helper) {
        RoasterBlockEntity bed = roaster(helper, 960);
        IFluidHandler bottom = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(new BlockPos(1, 1, 1)), Direction.NORTH);
        IFluidHandler top = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(new BlockPos(1, 2, 1)), Direction.NORTH);
        bed.air.drain(500, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(bottom.fill(new FluidStack(Roast.air(), 100), IFluidHandler.FluidAction.SIMULATE) == 100, "the bed should take air");
        helper.assertTrue(bottom.drain(100, IFluidHandler.FluidAction.SIMULATE).isEmpty(), "the bed should give no gas");
        helper.assertTrue(top.fill(new FluidStack(Roast.air(), 100), IFluidHandler.FluidAction.SIMULATE) == 0, "the top should take no air");
        helper.succeedWhen(() -> helper.assertTrue(top.drain(100, IFluidHandler.FluidAction.SIMULATE).getAmount() == 100, "the gas should be drawn off the top"));
    }

    private static CatalystBedBlockEntity converter(GameTestHelper helper, int beds, double celsius) {
        CatalystBedBlockEntity bottom = column(helper, "catalyst_bed", beds, CatalystBedBlockEntity.class);
        for (int y = 1; y <= beds; y++) ((CatalystBedBlockEntity) helper.getBlockEntity(new BlockPos(1, y, 1))).accept(new ItemStack(item("vanadium_pentoxide")), false);
        bottom.celsius = celsius;
        bottom.dioxide.fill(new FluidStack(Roast.sulfurDioxide(), 1000), IFluidHandler.FluidAction.EXECUTE);
        bottom.air.fill(new FluidStack(Roast.air(), 1000), IFluidHandler.FluidAction.EXECUTE);
        return bottom;
    }

    @GameTest(template = "empty")
    public void eachCatalystBedTakesTheDioxideFurther(GameTestHelper helper) {
        CatalystBedBlockEntity three = converter(helper, 3, 450);
        helper.assertTrue(three.converted() == 0.95, "three beds should convert 95 per cent");
        helper.succeedWhen(() -> helper.assertTrue(three.trioxide.getFluidAmount() == 95 && three.dioxide.getFluidAmount() == 900,
                "a batch of 100 mB through three beds should give 95 mB of trioxide, the rest going up the stack"));
    }

    @GameTest(template = "empty")
    public void anUnlitConverterConvertsNothing(GameTestHelper helper) {
        CatalystBedBlockEntity cold = converter(helper, 2, ColumnBlockEntity.AMBIENT);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(cold.trioxide.isEmpty(), "the catalyst should not strike below 400 °C");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public void theTowerAbsorbsOnlyIntoAHeelOfAcid(GameTestHelper helper) {
        AbsorptionTowerBlockEntity tower = column(helper, "absorption_tower", 2, AbsorptionTowerBlockEntity.class);
        tower.trioxide.fill(new FluidStack(Roast.sulfurTrioxide(), 500), IFluidHandler.FluidAction.EXECUTE);
        tower.water.fill(new FluidStack(Fluids.WATER, 500), IFluidHandler.FluidAction.EXECUTE);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(tower.acid.isEmpty(), "trioxide is never put into water alone");
            tower.acid.fill(new FluidStack(Roast.sulfuricAcid(), AbsorptionTowerBlockEntity.HEEL), IFluidHandler.FluidAction.EXECUTE);
            IFluidHandler port = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(new BlockPos(1, 2, 1)), Direction.NORTH);
            helper.assertTrue(port.drain(100, IFluidHandler.FluidAction.SIMULATE).isEmpty(), "the heel should stay in the tower");
            helper.succeedWhen(() -> helper.assertTrue(port.drain(100, IFluidHandler.FluidAction.SIMULATE).getAmount() == 100,
                    "a primed tower should make acid that can be drawn off"));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void everyVesselDrawsItsPartOfTheStack(GameTestHelper helper) {
        Block[] vessels = {Roast.roaster(), Roast.catalystBed(), Roast.absorptionTower()};
        for (int i = 0; i < vessels.length; i++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(1 + i * 2, y, 1), vessels[i]);
            helper.setBlock(new BlockPos(1 + i * 2, 1, 4), vessels[i]);
        }
        helper.succeedWhen(() -> {
            for (int i = 0; i < vessels.length; i++) {
                int x = 1 + i * 2;
                helper.assertBlockProperty(new BlockPos(x, 1, 1), ColumnBlock.PART, ColumnBlock.Part.BOTTOM);
                helper.assertBlockProperty(new BlockPos(x, 2, 1), ColumnBlock.PART, ColumnBlock.Part.MIDDLE);
                helper.assertBlockProperty(new BlockPos(x, 3, 1), ColumnBlock.PART, ColumnBlock.Part.TOP);
                helper.assertBlockProperty(new BlockPos(x, 1, 4), ColumnBlock.PART, ColumnBlock.Part.SINGLE);
            }
        });
    }
}
