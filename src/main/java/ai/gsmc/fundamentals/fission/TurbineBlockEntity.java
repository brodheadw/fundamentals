package ai.gsmc.fundamentals.fission;

import ai.gsmc.fundamentals.goggles.Readout;
import ai.gsmc.fundamentals.separation.Separation;
import ai.gsmc.fundamentals.survey.HygrometerBlockEntity;
import com.drmangotea.tfmg.content.electricity.base.ElectricBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.wildspell.fundamental.api.heat.Heat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;

/**
 * The turbine-generator's controller, at the generator's terminal end. Steam saturated at 64 bar and 280 °C goes in at the stop
 * valves, through the high-pressure and the low-pressure turbines, and out into the condenser; the generator gives The Factory's grid
 * what its load draws, as much as the steam allows, at 690 V. The cycle gives three quarters of what Carnot allows between the
 * steam and the condenser, a third at the design condenser of 40 °C (7.4 kPa); what is left condenses on tubes cooled by circulating
 * water, warming it 10 K, and comes out of the hotwell as feedwater. Short of circulating water, the condenser heats, its pressure
 * rises and the turbine gives less, and past 25 kPa (65 °C) it trips on low vacuum until the condenser cools below 50 °C.
 */
public class TurbineBlockEntity extends ElectricBlockEntity implements PlantController, IHaveGoggleInformation {

    public static final int VOLTS = 690;
    public static final double STEAM_TEMPERATURE = 280, STEAM_ENTHALPY = ReactorBlockEntity.STEAM_ENTHALPY;
    /** The design steam flow, kg/s, and the most the valves wide open pass. */
    public static final double DESIGN_STEAM = Core.RATED / STEAM_ENTHALPY, MAX_STEAM = DESIGN_STEAM * 1.05;
    public static final double GENERATOR = 0.985, CARNOT_SHARE = 0.75;
    /** The circulating water's rise across the condenser, its approach to the wet bulb out of the tower and the condenser's terminal difference. */
    public static final double RANGE = 10, APPROACH = 8, TERMINAL = 4, WATER_CP = 4186;
    public static final double TRIP_CELSIUS = 65, RESET_CELSIUS = 50;
    /** The condenser's shell and hotwell, J/K. */
    static final double CONDENSER_HEAT = 20e6;
    static final double DT = 0.05;

    private final PortTank steam = new PortTank(2000, f -> f.is(Fission.steam()), true, this::setChanged);
    private final PortTank condensate = new PortTank(5000, f -> f.is(Fluids.WATER), false, this::setChanged);
    private final PortTank circulatingIn = new PortTank(10000, TurbineBlockEntity::coolingWater, true, this::setChanged);
    private final PortTank circulatingOut = new PortTank(10000, TurbineBlockEntity::coolingWater, false, this::setChanged);
    private boolean dismantling, tripped;
    private double condenser = -1, steamUse, waterUse, inflow, lastSteam, available, output, rejected;
    private int sinceUpdate, sentSignal = -1, sentAvailable;

    public TurbineBlockEntity(BlockPos pos, BlockState state) {
        super(Fission.turbineEntity(), pos, state);
    }

    static boolean coolingWater(FluidStack f) {
        return f.is(Fluids.WATER) || f.getFluid() == Separation.fluid("seawater");
    }

    @Override public Structure.Plan plan() { return Structure.plan(Fission.TURBINE); }
    @Override public Direction facing() { return getBlockState().getValue(PlantBlock.FACING); }
    @Override public BlockPos origin() { return worldPosition; }
    @Override public boolean dismantling() { return dismantling; }

    public PortTank steamTank() { return steam; }
    public PortTank condensate() { return condensate; }
    public PortTank circulatingIn() { return circulatingIn; }
    public PortTank circulatingOut() { return circulatingOut; }
    public double condenserCelsius() { return condenser; }
    public double output() { return output; }
    public double available() { return available; }
    public boolean tripped() { return tripped; }

    /** The cycle's efficiency from the steam to the shaft: three quarters of Carnot's between the steam and the condenser. */
    public static double efficiency(double steamCelsius, double condenserCelsius) {
        return Math.max(0, CARNOT_SHARE * (1 - (condenserCelsius + 273.15) / (steamCelsius + 273.15)));
    }

    /** Electricity from a steam flow, W. */
    public static double power(double steamKgPerSecond, double condenserCelsius) {
        return steamKgPerSecond * STEAM_ENTHALPY * efficiency(STEAM_TEMPERATURE, condenserCelsius) * GENERATOR;
    }

    /** Water vapour's saturation pressure, kPa (Magnus, good to about 100 °C). */
    public static double saturationKpa(double celsius) {
        return 0.61094 * Math.exp(17.625 * celsius / (celsius + 243.04));
    }

    /** The wet-bulb temperature for air at a temperature and relative humidity (Stull, 2011). */
    public static double wetBulb(double celsius, double humidity) {
        double t = celsius, rh = Math.clamp(humidity, 5, 99);
        return t * Math.atan(0.151977 * Math.sqrt(rh + 8.313659)) + Math.atan(t + rh) - Math.atan(rh - 1.676331)
                + 0.00391838 * Math.pow(rh, 1.5) * Math.atan(0.023101 * rh) - 4.686035;
    }

    public static double wetBulb(Level level, BlockPos pos) {
        double t = Heat.at(level, pos);
        Biome biome = level.getBiome(pos).value();
        boolean rain = level.isRaining() && biome.getPrecipitationAt(pos) != Biome.Precipitation.NONE;
        return wetBulb(t, HygrometerBlockEntity.relativeHumidity(biome.getModifiedClimateSettings().downfall(), t, false, rain));
    }

    // ---- the generator on The Factory's grid -----------------------------------------------------------------------------------------

    @Override
    public int voltageGeneration() {
        return available >= 1 && !tripped ? VOLTS : 0;
    }

    @Override
    public int powerGeneration() {
        return tripped ? 0 : (int) Math.min(available, Integer.MAX_VALUE);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || dismantling) return;
        double coldWater = wetBulb(level, worldPosition) + APPROACH, design = coldWater + RANGE + TERMINAL;
        if (condenser < 0) condenser = coldWater;
        // what came in since the last tick, smoothed: the steam the reactor sends
        inflow += ((steam.getFluidAmount() - lastSteam + steamUse) / DT - inflow) * 0.1;
        double eff = efficiency(STEAM_TEMPERATURE, condenser);
        double supply = steam.getFluidAmount() >= steam.getCapacity() / 2 ? MAX_STEAM : Math.min(MAX_STEAM, Math.max(0, inflow));
        available = tripped ? 0 : supply * STEAM_ENTHALPY * eff * GENERATOR;
        // the load: this generator's share of what its network draws, as a store's is
        output = 0;
        if (!tripped && voltageGeneration() > 0) {
            int generation = getData().networkPowerGeneration;
            double usage = getNetworkPowerUsage();
            output = Math.min(available, generation <= 0 ? usage : Math.min(usage, powerGeneration() / (double) generation * usage));
        }
        // the steam that makes it, admitted as the governor opens the valves
        double kg = eff > 0 ? Math.min(steam.getFluidAmount(), output / (STEAM_ENTHALPY * eff * GENERATOR) * DT) : 0;
        steamUse += kg;
        int whole = (int) steamUse;
        if (whole > 0) {
            int took = steam.take(whole).getAmount();
            condensate.put(new FluidStack(Fluids.WATER, took));
            steamUse -= whole;
        }
        lastSteam = steam.getFluidAmount();
        double heat = kg / DT * STEAM_ENTHALPY * (1 - eff);
        rejected = heat;
        // the condenser: the circulating water carries off what it can at a 10 K rise; what it cannot carry heats the shell
        double perKg = WATER_CP * RANGE;
        double want = Math.max(0, heat + CONDENSER_HEAT * (condenser - design) / 5);
        double room = Math.min(circulatingIn.getFluidAmount() + waterUse, circulatingOut.getSpace());
        double carried = Math.min(want, room * perKg / DT);
        waterUse += carried * DT / perKg;
        int drawn = (int) waterUse;
        if (drawn > 0) {
            FluidStack water = circulatingIn.take(drawn);
            circulatingOut.put(water);
            waterUse -= drawn;
        }
        double ambient = Heat.at(level, worldPosition);
        condenser += ((heat - carried) * DT - CONDENSER_HEAT * (condenser - ambient) / 3600 * DT) / CONDENSER_HEAT;
        condenser = Math.max(Math.min(ambient, coldWater), condenser);
        if (!tripped && condenser > TRIP_CELSIUS) tripped = true;
        else if (tripped && condenser < RESET_CELSIUS) tripped = false;
        sinceUpdate++;
        int now = (int) Math.round(available / 1e4);
        if (sinceUpdate >= 10 && now != sentAvailable) {
            sentAvailable = now;
            sinceUpdate = 0;
            updateNextTick();
        }
        if (level.getGameTime() % 10 == 0) sendData();
        if (signal() != sentSignal) {
            sentSignal = signal();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected net.minecraft.world.phys.AABB createRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(14, 5, 14);
    }

    @Override
    public IFluidHandler fluid(String port) {
        return switch (port == null ? "" : port) {
            case "steam" -> steam;
            case "condensate" -> condensate;
            case "circulating_in" -> circulatingIn;
            case "circulating_out" -> circulatingOut;
            default -> null;
        };
    }

    @Override
    public int signal() {
        return (int) Math.round(Math.clamp(output / power(DESIGN_STEAM, 40), 0, 1) * 15);
    }

    @Override
    public void dismantle(boolean drop) {
        if (dismantling || level == null) return;
        dismantling = true;
        if (drop) Block.popResource(level, worldPosition, new net.minecraft.world.item.ItemStack(Fission.kit(Fission.TURBINE)));
        Structure.clear(level, worldPosition, facing(), plan());
        level.setBlock(worldPosition, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Steam", steam.writeToNBT(registries, new CompoundTag()));
        tag.put("Condensate", condensate.writeToNBT(registries, new CompoundTag()));
        tag.put("CirculatingIn", circulatingIn.writeToNBT(registries, new CompoundTag()));
        tag.put("CirculatingOut", circulatingOut.writeToNBT(registries, new CompoundTag()));
        tag.putBoolean("Tripped", tripped);
        tag.putDouble("Condenser", condenser);
        tag.putDouble("Output", output);
        tag.putDouble("Available", available);
        tag.putDouble("Rejected", rejected);
        tag.putDouble("Inflow", inflow);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        steam.readFromNBT(registries, tag.getCompound("Steam"));
        condensate.readFromNBT(registries, tag.getCompound("Condensate"));
        circulatingIn.readFromNBT(registries, tag.getCompound("CirculatingIn"));
        circulatingOut.readFromNBT(registries, tag.getCompound("CirculatingOut"));
        tripped = tag.getBoolean("Tripped");
        condenser = tag.contains("Condenser") ? tag.getDouble("Condenser") : -1;
        output = tag.getDouble("Output");
        available = tag.getDouble("Available");
        rejected = tag.getDouble("Rejected");
        inflow = tag.getDouble("Inflow");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        double rated = power(DESIGN_STEAM, 40);
        Readout.status(tooltip, getBlockState().getBlock().getName(), tripped ? "turbine_tripped" : output > 0 ? "turbine_generating"
                : available > 0 ? "turbine_no_load" : "turbine_no_steam");
        Readout.bar(tooltip, "turbine_output", output, rated, output > 0, Component.translatable("goggles.fundamentals.turbine.output",
                ReactorBlockEntity.mw(output), ReactorBlockEntity.mw(available), VOLTS));
        double steamFlow = output > 0 ? output / (STEAM_ENTHALPY * Math.max(1e-6, efficiency(STEAM_TEMPERATURE, Math.max(condenser, 0))) * GENERATOR) : 0;
        Readout.bar(tooltip, "turbine_steam", steamFlow, DESIGN_STEAM, steam.getFluidAmount() > 0, Component.translatable("goggles.fundamentals.turbine.steam",
                String.format("%.1f", steamFlow), steam.getFluidAmount()));
        double kpa = saturationKpa(Math.max(condenser, 0));
        Readout.bar(tooltip, "turbine_condenser", condenser, TRIP_CELSIUS, condenser < 50, Component.translatable("goggles.fundamentals.turbine.condenser",
                String.format("%.1f", kpa), Math.round(condenser), Math.round(efficiency(STEAM_TEMPERATURE, Math.max(condenser, 0)) * 1000) / 10.0));
        tooltip.add(Readout.indent(Component.translatable("goggles.fundamentals.turbine.water", String.format("%.0f", rejected / (WATER_CP * RANGE)),
                circulatingIn.getFluidAmount(), circulatingOut.getFluidAmount(), condensate.getFluidAmount()).withStyle(ChatFormatting.GRAY)));
        if (circulatingIn.isEmpty() && output > 0) Readout.needs(tooltip, "turbine_circulating_water");
        if (circulatingOut.getSpace() == 0) Readout.needs(tooltip, "turbine_circulating_return");
        if (condensate.getSpace() == 0) Readout.needs(tooltip, "turbine_hotwell");
        return true;
    }
}
