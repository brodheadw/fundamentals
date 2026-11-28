package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.fission.CoolingTowerBlockEntity;
import ai.gsmc.fundamentals.fission.Core;
import ai.gsmc.fundamentals.fission.Fission;
import ai.gsmc.fundamentals.fission.PlantKitItem;
import ai.gsmc.fundamentals.fission.ReactorBlockEntity;
import ai.gsmc.fundamentals.fission.TurbineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class FissionTests {

    private static final double AIC = Fission.ROD_WORTH.get("fundamentals:silver_indium_cadmium_control_rod");

    private static Core fullCore() {
        Core core = new Core();
        core.assemblies = Core.SLOTS;
        core.rodWorth = Core.RODS * AIC;
        core.pumpDemand = 1;
        core.flow = 1;
        return core;
    }

    private static void run(Core core, double seconds) {
        for (int i = 0; i < seconds * 20; i++) core.step(0.05);
    }

    /** A fresh core at full power and temperature, every slow variable settled, the rods where it is just critical. */
    private static Core atFullPower() {
        Core core = fullCore();
        core.coolant = 309;
        core.fuel = 609;
        core.n = 1;
        core.settle();
        core.sgLimit = 1e9;
        double lo = 0, hi = 1;
        for (int i = 0; i < 40; i++) {
            core.rods = (lo + hi) / 2;
            if (core.rho() > 0) lo = core.rods;
            else hi = core.rods;
        }
        core.rodDemand = core.rods;
        return core;
    }

    private static String blockedAt(GameTestHelper helper, BlockPos origin, String plan) {
        BlockPos at = ai.gsmc.fundamentals.fission.Structure.blocked(helper.getLevel(), origin, Direction.SOUTH, ai.gsmc.fundamentals.fission.Structure.plan(plan));
        return at == null ? "nothing" : at.subtract(origin) + " by " + helper.getLevel().getBlockState(at);
    }

    @GameTest(template = "empty")
    public void rodsHoldAColdCoreSubcriticalAndWithdrawingThemTakesItCritical(GameTestHelper helper) {
        Core core = fullCore();
        run(core, 60);
        helper.assertTrue(core.reactivity < -0.01 && core.n < 1e-6, "a fresh core with all nine Ag-In-Cd rods in should be well subcritical, rho " + core.reactivity);
        core.sgLimit = 1e9;
        core.rodDemand = 0;
        run(core, 240);
        helper.assertTrue(core.n > 0.5, "with the rods withdrawn it should go critical and climb to power, at " + core.n);
        helper.assertTrue(core.trip == Core.Trip.NONE, "the rod stops should bring it up without a trip, tripped on " + core.trip);
        helper.assertTrue(core.n < 1.18, "and hold it below the high-flux trip, at " + core.n);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void temperatureFeedbackHoldsPowerSteadyAndFollowsTheSteamDemand(GameTestHelper helper) {
        Core core = atFullPower();
        run(core, 300);
        double before = core.thermalPower();
        run(core, 60);
        helper.assertTrue(Math.abs(core.thermalPower() - before) < 0.01 * before, "with the rods still, feedback should hold the power steady: "
                + before + " then " + core.thermalPower());
        double hot = core.coolant;
        core.sgLimit = 40e6;
        run(core, 600);
        helper.assertTrue(Math.abs(core.thermalPower() - 40e6) < 4e6, "asked for 40 MW of steam it should settle near 40 MW, at " + core.thermalPower());
        helper.assertTrue(core.coolant > hot && core.trip == Core.Trip.NONE, "running hotter (" + core.coolant + " °C against " + hot + "), untripped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void aScramDropsThePowerToDecayHeat(GameTestHelper helper) {
        Core core = atFullPower();
        core.trip = Core.Trip.MANUAL;
        core.step(0.05);
        double decay = core.decayHeat() / Core.RATED;
        helper.assertTrue(decay > 0.06 && decay < 0.075, "decay heat at shutdown should be about 7 % of full power, was " + decay);
        run(core, 120);
        helper.assertTrue(core.fissionPower() < 1e-3 * Core.RATED, "two minutes after a scram the fission power should be gone, at " + core.fissionPower());
        double left = core.decayHeat() / Core.RATED;
        helper.assertTrue(left > 0.02 && left < 0.05, "and decay heat, a few per cent two minutes on, left: " + left);
        helper.assertTrue(core.rods == 1, "the rods should be fully in");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void xenonPeaksAfterShutdownAndThenDecays(GameTestHelper helper) {
        Core core = atFullPower();
        core.rho();
        double equilibrium = core.xenonReactivity;
        core.trip = Core.Trip.MANUAL;
        double peak = 0;
        for (int hour = 0; hour < 60; hour++) {
            run(core, 3600 / Core.WORLD);
            peak = Math.min(peak, core.xenonReactivity);
        }
        helper.assertTrue(peak < 1.4 * equilibrium, "xenon should build past its equilibrium after shutdown, " + peak + " against " + equilibrium);
        helper.assertTrue(core.xenonReactivity > 0.5 * equilibrium, "and decay away over two game days, at " + core.xenonReactivity);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void theTurbineGivesAThirdOfItsSteamsHeatAndLessWithAHotCondenser(GameTestHelper helper) {
        double design = TurbineBlockEntity.efficiency(TurbineBlockEntity.STEAM_TEMPERATURE, 40);
        helper.assertTrue(design > 0.31 && design < 0.34, "a PWR's cycle should be about a third at a 40 °C condenser, was " + design);
        double full = TurbineBlockEntity.power(TurbineBlockEntity.DESIGN_STEAM, 40);
        helper.assertTrue(Math.abs(TurbineBlockEntity.power(TurbineBlockEntity.DESIGN_STEAM / 2, 40) - full / 2) < 1, "half the steam, half the power");
        helper.assertTrue(TurbineBlockEntity.power(TurbineBlockEntity.DESIGN_STEAM, 60) < 0.95 * full, "a condenser at 60 °C should cost several per cent");
        double kpa = TurbineBlockEntity.saturationKpa(TurbineBlockEntity.TRIP_CELSIUS);
        helper.assertTrue(kpa > 23 && kpa < 27, "it trips on low vacuum about 25 kPa, at " + kpa);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fission_plant", timeoutTicks = 200)
    public void theReactorTakesRodsAndFuelAtItsHeadAndBoilsItsFeedwater(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(4, 12, 1));
        helper.assertTrue(PlantKitItem.erect(helper.getLevel(), origin, Direction.SOUTH, Fission.REACTOR, Fission.reactor()), "the reactor should stand up, blocked at "
                + blockedAt(helper, origin, Fission.REACTOR));
        ReactorBlockEntity reactor = (ReactorBlockEntity) helper.getLevel().getBlockEntity(origin);
        IItemHandler head = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, reactor.portPos("head"), Direction.UP);
        helper.assertTrue(head != null, "the vessel head should take items");
        ItemStack sand = new ItemStack(Blocks.SAND);
        helper.assertTrue(head.insertItem(0, sand, false).getCount() == 1, "it should refuse what is not fuel or a rod");
        for (int i = 0; i < Core.RODS; i++) head.insertItem(0, new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("silver_indium_cadmium_control_rod"))), false);
        for (int i = 0; i < Core.SLOTS; i++) head.insertItem(0, new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("fuel_assembly"))), false);
        helper.assertTrue(reactor.rodCount() == Core.RODS && reactor.assemblies() == Core.SLOTS, "nine rods and 25 assemblies should be loaded");
        IFluidHandler feed = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, reactor.portPos("feedwater"), Direction.EAST);
        helper.assertTrue(feed.fill(new FluidStack(Fluids.WATER, 4000), IFluidHandler.FluidAction.EXECUTE) == 4000, "the feedwater nozzle should take water");
        // just scrammed from full power: the decay heat boils feedwater on its own
        reactor.core.coolant = 309;
        reactor.core.fuel = 609;
        reactor.core.n = 1;
        reactor.core.assemblies = Core.SLOTS;
        reactor.core.settle();
        reactor.core.n = 0;
        reactor.core.precursors = 0;
        reactor.core.trip = Core.Trip.MANUAL;
        helper.runAfterDelay(40, () -> {
            int made = reactor.steamTank().getFluidAmount();
            helper.assertTrue(made > 0, "decay heat should have boiled some feedwater into steam");
            helper.assertTrue(made + reactor.feedwater().getFluidAmount() == 4000, "a kilogram of steam for a kilogram of feedwater");
            IFluidHandler out = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, reactor.portPos("steam"), Direction.UP);
            helper.assertTrue(out.drain(1000, IFluidHandler.FluidAction.EXECUTE).getFluid() == Fission.steam(), "and give it up at the steam nozzle");
            helper.getLevel().setBlock(reactor.portPos("head"), Blocks.AIR.defaultBlockState(), 3);
            helper.assertTrue(helper.getLevel().getBlockState(origin).isAir(), "breaking a part should take the whole plant down");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "fission_tower", timeoutTicks = 300)
    public void theCoolingTowerLosesAboutTwoPerCentOfWhatItCools(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, 12, 1));
        helper.assertTrue(PlantKitItem.erect(helper.getLevel(), origin, Direction.SOUTH, Fission.TOWER, Fission.tower()), "the tower should stand up, blocked at "
                + blockedAt(helper, origin, Fission.TOWER));
        CoolingTowerBlockEntity tower = (CoolingTowerBlockEntity) helper.getLevel().getBlockEntity(origin);
        int poured = 40_000;
        tower.inlet().fill(new FluidStack(Fluids.WATER, poured), IFluidHandler.FluidAction.EXECUTE);
        helper.runAfterDelay(240, () -> {
            int passed = poured - tower.inlet().getFluidAmount();
            int kept = tower.pond().getFluidAmount();
            helper.assertTrue(passed > 0, "water should have passed through the fill");
            double lost = 1 - (double) kept / passed;
            helper.assertTrue(lost > 0.015 && lost < 0.025, "about 2 % of it should be lost, mostly to evaporation, lost " + lost);
            helper.assertTrue(passed < poured, "no faster than the tower can cool it, " + passed + " kg in 12 s");
            helper.assertTrue(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, origin, Direction.NORTH) != null, "the pond is drawn off at the controller");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public void thePlantIsMadeFromTheChainsRealParts(GameTestHelper helper) {
        String[][] built = {{"fuel_assembly", "fundamentals:uranium_fuel_pellet"}, {"fuel_assembly", "fundamentals:zircaloy_tube"},
                {"silver_indium_cadmium_control_rod", "fundamentals:indium_ingot"}, {"boron_carbide_control_rod", "fundamentals:boron_carbide"},
                {"hafnium_control_rod", "fundamentals:hafnium_ingot"}, {"pressurised_water_reactor", "tfmg:steel_mechanical_pump"},
                {"steam_turbine", "tfmg:turbine_blade"}, {"cooling_tower", "tfmg:rebar_concrete"}};
        for (String[] pair : built) {
            var recipe = helper.getLevel().getRecipeManager().byKey(Fundamentals.id("fission/" + pair[0])).orElseThrow(() -> new AssertionError("no recipe for " + pair[0])).value();
            var part = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(pair[1])));
            helper.assertTrue(recipe.getIngredients().stream().anyMatch(i -> i.test(part)), pair[0] + " should be built from " + pair[1]);
        }
        helper.succeed();
    }
}
