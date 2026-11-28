package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.power.Electricity;
import ai.gsmc.fundamentals.power.LampBlockEntity;
import ai.gsmc.fundamentals.separation.Separation;
import ai.gsmc.fundamentals.storage.CellBankBlockEntity;
import ai.gsmc.fundamentals.storage.Chemistry;
import ai.gsmc.fundamentals.storage.FlowStackBlockEntity;
import ai.gsmc.fundamentals.storage.FlywheelStoreBlockEntity;
import ai.gsmc.fundamentals.storage.Storage;
import ai.gsmc.fundamentals.storage.StoreBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class StorageTests {

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    private static void near(GameTestHelper helper, double got, double want, double tolerance, String what) {
        helper.assertTrue(Math.abs(got - want) <= tolerance * Math.abs(want), what + ": wanted " + want + ", got " + got);
    }

    @GameTest(template = "empty")
    public void eachStoreIsBuiltFromItsRealCells(GameTestHelper helper) {
        String[][] built = {{"nmc_cell_bank", "tfmg:lithium_charge"}, {"lfp_cell_bank", "fundamentals:lfp_cell"}, {"lead_acid_cell_bank", "fundamentals:lead_acid_cell"},
                {"supercapacitor_cell_bank", "fundamentals:supercapacitor_cell"}, {"supercapacitor_cell", "fundamentals:activated_carbon"},
                {"vanadium_flow_stack", "fundamentals:eptfe_laminate"}, {"flywheel_store", "create:clutch"}};
        for (String[] pair : built) {
            var recipe = helper.getLevel().getRecipeManager().byKey(Fundamentals.id("storage/" + pair[0])).orElseThrow(() -> new AssertionError("no recipe for " + pair[0])).value();
            var part = new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(pair[1])));
            helper.assertTrue(recipe.getIngredients().stream().anyMatch(i -> i.test(part)), pair[0] + " should be built from " + pair[1]);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public void aBankOfFourCellsHoldsFourTimesOneAndChargesAndGivesAtItsCRate(GameTestHelper helper) {
        Chemistry lfp = Chemistry.LFP;
        for (int x = 1; x <= 2; x++) for (int z = 1; z <= 2; z++) helper.setBlock(new BlockPos(x, 1, z), Storage.bank(lfp));
        helper.setBlock(new BlockPos(3, 1, 1), block("tfmg:creative_generator"));
        double[] before = new double[1];
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    CellBankBlockEntity bank = helper.getBlockEntity(new BlockPos(2, 1, 2));
                    CellBankBlockEntity head = bank.getControllerBE();
                    helper.assertTrue(head != null && head.getWidth() == 2 && head.getHeight() == 1, "four cells should join into one 2 by 2 bank");
                    near(helper, head.capacity(), 4 * lfp.joules, 1e-9, "a bank of four holds four blocks' energy");
                    near(helper, head.maxChargeWatts(), lfp.chargeC * 4 * lfp.joules / 3600, 1e-9, "its charge limit is its C-rate on its capacity");
                    helper.assertTrue(head.mode() == StoreBlockEntity.Mode.CHARGING, "a 500 V generator should charge a 109 V bank, got " + head.mode());
                    before[0] = head.energy();
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    CellBankBlockEntity head = ((CellBankBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1))).getControllerBE();
                    near(helper, head.energy() - before[0], head.maxChargeWatts() * lfp.efficiency(), 0.02,
                            "with power to spare it takes its C-rate, less the charge loss, joules a second");
                    helper.setBlock(new BlockPos(3, 1, 1), Blocks.AIR);
                    helper.setBlock(new BlockPos(3, 1, 2), Electricity.lightBulb());
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    CellBankBlockEntity head = ((CellBankBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1))).getControllerBE();
                    LampBlockEntity bulb = helper.getBlockEntity(new BlockPos(3, 1, 2));
                    helper.assertTrue(head.mode() == StoreBlockEntity.Mode.DISCHARGING && bulb.live(), "the bank should light a bulb, got " + head.mode() + " at " + bulb.getData().getVoltage() + " V");
                    helper.assertTrue(head.powerGeneration() == (int) (lfp.dischargeC * head.capacity() / 3600) && head.voltageGeneration() == Math.round(lfp.layerVolts()),
                            "it offers its C-rate at its own voltage, got " + head.powerGeneration() + " W at " + head.voltageGeneration() + " V");
                    before[0] = head.energy();
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    CellBankBlockEntity head = ((CellBankBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1))).getControllerBE();
                    LampBlockEntity bulb = helper.getBlockEntity(new BlockPos(3, 1, 2));
                    near(helper, before[0] - head.energy(), bulb.getPowerUsage() / lfp.efficiency(), 0.05, "it gives what the bulb draws, and its loss on top");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public void stackedLayersAddVoltsAndASupercapacitorFillsInSeconds(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), Storage.bank(Chemistry.NMC));
        helper.setBlock(new BlockPos(1, 2, 1), Storage.bank(Chemistry.NMC));
        helper.setBlock(new BlockPos(4, 1, 1), Storage.bank(Chemistry.EDLC));
        helper.setBlock(new BlockPos(5, 1, 1), block("tfmg:creative_generator"));
        helper.setBlock(new BlockPos(8, 1, 1), Storage.bank(Chemistry.LFP));
        helper.setBlock(new BlockPos(9, 1, 1), block("tfmg:creative_generator"));
        helper.startSequence()
                .thenIdle(80)
                .thenExecute(() -> {
                    CellBankBlockEntity tower = ((CellBankBlockEntity) helper.getBlockEntity(new BlockPos(1, 2, 1))).getControllerBE();
                    helper.assertTrue(tower.getHeight() == 2, "two NMC blocks one on the other should be one bank two high");
                    near(helper, tower.volts(), 2 * Chemistry.NMC.layerVolts(), 1e-9, "two layers in series double the voltage");
                    CellBankBlockEntity capacitor = helper.getBlockEntity(new BlockPos(4, 1, 1));
                    CellBankBlockEntity lfp = helper.getBlockEntity(new BlockPos(8, 1, 1));
                    helper.assertTrue(capacitor.soc() > 0.05, "in three seconds at 100C a supercapacitor should be past 5%, got " + capacitor.soc());
                    helper.assertTrue(capacitor.soc() > 100 * lfp.soc(), "it fills a hundred times faster than LFP, got " + capacitor.soc() + " against " + lfp.soc());
                    near(helper, capacitor.volts(), Chemistry.EDLC.layerVolts() * Math.sqrt(capacitor.soc()), 1e-9, "a capacitor's voltage follows the root of its charge");
                    helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(4, 1, 1)), true);
                })
                .thenExecute(() -> {
                    var dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(4, 1, 1))).inflate(2));
                    var data = dropped.isEmpty() ? null : dropped.getFirst().getItem().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
                    helper.assertTrue(data != null && data.copyTag().getDouble("Stored") > 0, "a bank taken down should keep its charge, got " + data);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public void aFlowBatteryHoldsWhatItsElectrolyteHolds(GameTestHelper helper) {
        BlockPos negative = new BlockPos(1, 1, 1), stack = new BlockPos(2, 1, 1), positive = new BlockPos(3, 1, 1);
        Block tank = block("fundamentals:plastic_fluid_tank");
        helper.setBlock(negative, tank);
        helper.setBlock(positive, tank);
        helper.setBlock(stack, Storage.flowStack());
        helper.setBlock(stack.above(), block("tfmg:creative_generator"));
        IFluidHandler neg = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(negative), Direction.UP);
        IFluidHandler pos = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(positive), Direction.UP);
        neg.fill(new FluidStack(Separation.fluid("vanadium_electrolyte"), 4000), IFluidHandler.FluidAction.EXECUTE);
        pos.fill(new FluidStack(Separation.fluid("vanadium_electrolyte"), 2000), IFluidHandler.FluidAction.EXECUTE);
        double[] charged = new double[1];
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    FlowStackBlockEntity battery = helper.getBlockEntity(stack);
                    near(helper, battery.capacity(), 2000 * FlowStackBlockEntity.JOULES_PER_MB, 1e-9, "the smaller tank sets the energy");
                    pos.fill(new FluidStack(Separation.fluid("vanadium_electrolyte"), 2000), IFluidHandler.FluidAction.EXECUTE);
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    FlowStackBlockEntity battery = helper.getBlockEntity(stack);
                    near(helper, battery.capacity(), 4000 * FlowStackBlockEntity.JOULES_PER_MB, 1e-9, "twice the electrolyte, twice the energy");
                    helper.assertTrue(battery.mode() == StoreBlockEntity.Mode.CHARGING && battery.energy() > 0, "the generator should charge it, got " + battery.mode());
                    helper.assertTrue(battery.maxChargeWatts() == FlowStackBlockEntity.STACK_WATTS, "one stack takes 30 kW");
                    charged[0] = battery.energy();
                    helper.setBlock(stack.above(), Blocks.AIR);
                    pos.drain(2000, IFluidHandler.FluidAction.EXECUTE);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    FlowStackBlockEntity battery = helper.getBlockEntity(stack);
                    near(helper, battery.energy(), charged[0] / 2, 0.02, "half the electrolyte piped away takes half the charge with it");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public void aFlywheelStoresRotationAndGivesItBackWithLosses(GameTestHelper helper) {
        BlockPos motor = new BlockPos(1, 1, 1), wheel = new BlockPos(2, 1, 1), shaft = new BlockPos(3, 1, 1);
        helper.setBlock(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(wheel, Storage.flywheel().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        helper.setBlock(shaft, block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        double[] stored = new double[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    FlywheelStoreBlockEntity flywheel = helper.getBlockEntity(wheel);
                    helper.assertTrue(Math.abs(flywheel.rpm()) >= 15.9, "the clutch should drag the wheel up to the motor's 16 RPM, at " + flywheel.rpm());
                })
                .thenExecute(() -> {
                    FlywheelStoreBlockEntity flywheel = helper.getBlockEntity(wheel);
                    double w = 16 * Math.PI / 30;
                    near(helper, flywheel.energy(), 0.5 * FlywheelStoreBlockEntity.INERTIA * w * w, 0.02, "it holds ½Iω²");
                    helper.assertTrue(flywheel.taken() > 1.5 * flywheel.energy(), "spinning up through a slipping clutch costs the shaft about twice what the wheel keeps, took "
                            + flywheel.taken() + " J for " + flywheel.energy());
                    stored[0] = flywheel.energy();
                    helper.setBlock(motor, Blocks.AIR);
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    FlywheelStoreBlockEntity flywheel = helper.getBlockEntity(wheel);
                    KineticBlockEntity driven = helper.getBlockEntity(shaft);
                    helper.assertTrue(flywheel.getSpeed() != 0 && driven.getSpeed() == flywheel.getSpeed(), "with the motor gone the wheel should turn the shaft, got "
                            + driven.getSpeed() + " RPM");
                    helper.assertTrue(flywheel.energy() < stored[0], "the bearings take their toll: " + flywheel.energy() + " J of " + stored[0]);
                })
                .thenSucceed();
    }
}
