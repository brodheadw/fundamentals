package ai.gsmc.fundamentals.fission;

import ai.gsmc.fundamentals.bombs.Fallout;
import ai.gsmc.fundamentals.content.nuclear.SpentFuel;
import ai.gsmc.fundamentals.goggles.Readout;
import com.drmangotea.tfmg.content.electricity.base.ElectricBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The reactor's controller, at the coolant pump: it holds the core, the fuel and rods loaded into it, and the steam generator's two
 * tanks. The pump runs on The Factory's electricity, 215 kW at 690 V; without it the loop circulates by itself, slowly. A redstone
 * signal into the pump's block withdraws the rods, none fully in and fifteen fully out; a signal into any other part of the plant
 * trips it. The steam generator takes fresh water at its feedwater nozzle and gives steam at the top of its drum, a kilogram for
 * every 1.835 MJ, the rise from 220 °C feedwater to steam saturated at 64 bar.
 */
public class ReactorBlockEntity extends ElectricBlockEntity implements PlantController, IHaveGoggleInformation {

    public static final int VOLTS = 690;
    public static final double PUMP_WATTS = 215e3, STEAM_ENTHALPY = 1.835e6;
    /** A fuel assembly lasts three cycles at full power, four and a half years, a game day for every year. */
    public static final double LIFE_SECONDS = 4.5 * 24000 / 20;
    static final double DT = 0.05;

    public final Core core = new Core();
    private final ItemStack[] fuel = new ItemStack[Core.SLOTS];
    private final double[] burn = new double[Core.SLOTS];
    private final ItemStack[] rods = new ItemStack[Core.RODS];
    private final PortTank feedwater = new PortTank(5000, f -> f.is(Fluids.WATER), true, this::setChanged);
    private final PortTank steam = new PortTank(2000, f -> f.is(Fission.steam()), false, this::setChanged);
    private final Set<BlockPos> powered = new HashSet<>();
    private double boiling;
    private boolean dismantling, released;
    private BlockPos stack;
    private int sinceScan = 1000, sentSignal = -1;
    /** Client: the readouts. */
    private double steamRate;

    public ReactorBlockEntity(BlockPos pos, BlockState state) {
        super(Fission.reactorEntity(), pos, state);
        java.util.Arrays.fill(fuel, ItemStack.EMPTY);
        java.util.Arrays.fill(rods, ItemStack.EMPTY);
    }

    @Override public Structure.Plan plan() { return Structure.plan(Fission.REACTOR); }
    @Override public Direction facing() { return getBlockState().getValue(PlantBlock.FACING); }
    @Override public BlockPos origin() { return worldPosition; }
    @Override public boolean dismantling() { return dismantling; }

    public BlockPos portPos(String port) {
        return Structure.place(worldPosition, facing(), plan().ports().get(port));
    }

    public int assemblies() {
        int n = 0;
        for (ItemStack s : fuel) if (!s.isEmpty()) n++;
        return n;
    }

    public int rodCount() {
        int n = 0;
        for (ItemStack s : rods) if (!s.isEmpty()) n++;
        return n;
    }

    public PortTank feedwater() { return feedwater; }
    public PortTank steamTank() { return steam; }

    // ---- the electricity: the coolant pump is a 215 kW load on the grid --------------------------------------------------------------

    @Override
    public float resistance() {
        return dismantling ? 0 : (float) (VOLTS * VOLTS / PUMP_WATTS);
    }

    @Override
    public int voltageGeneration() { return 0; }

    @Override
    public float powerGeneration() { return 0; }

    public double pumpSpeed() {
        int volts = getData().getVoltage();
        return canWork() && volts >= 0.7 * VOLTS ? Math.min(1, volts / (double) VOLTS) : 0;
    }

    // ---- loading -------------------------------------------------------------------------------------------------------------------

    /** Fuel and rods go in, or come out, only with the core shut down. */
    public boolean shutDown() {
        return core.n < 0.01;
    }

    public boolean load(ItemStack stack) {
        String id = Fission.id(stack);
        ItemStack[] into = Fission.FUEL.contains(id) ? fuel : Fission.ROD_WORTH.containsKey(id) ? rods : null;
        if (into == null || !shutDown()) return false;
        for (int i = 0; i < into.length; i++) {
            if (into[i].isEmpty()) {
                into[i] = stack.copyWithCount(1);
                if (into == fuel) {
                    Float burnt = stack.get(Fission.burnup());
                    burn[i] = burnt == null ? 0 : burnt;
                    into[i].remove(Fission.burnup());
                }
                setChanged();
                sendData();
                return true;
            }
        }
        return false;
    }

    private ItemStack unload() {
        for (int i = fuel.length - 1; i >= 0; i--) {
            if (!fuel[i].isEmpty()) {
                ItemStack out = withBurnup(fuel[i], burn[i]);
                fuel[i] = ItemStack.EMPTY;
                burn[i] = 0;
                return out;
            }
        }
        for (int i = rods.length - 1; i >= 0; i--) {
            if (!rods[i].isEmpty()) {
                ItemStack out = rods[i];
                rods[i] = ItemStack.EMPTY;
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack withBurnup(ItemStack stack, double burnt) {
        ItemStack out = stack.copy();
        if (burnt > 0) out.set(Fission.burnup(), (float) burnt);
        return out;
    }

    @Override
    public ItemInteractionResult use(Player player, InteractionHand hand, ItemStack stack) {
        if (level == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        String id = stack.isEmpty() ? "" : Fission.id(stack);
        if (!stack.isEmpty() && (Fission.FUEL.contains(id) || Fission.ROD_WORTH.containsKey(id))) {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            if (!shutDown()) {
                player.displayClientMessage(Component.translatable("message.fundamentals.reactor.at_power").withStyle(ChatFormatting.GOLD), true);
                return ItemInteractionResult.FAIL;
            }
            if (load(stack)) {
                stack.consume(1, player);
                return ItemInteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.translatable("message.fundamentals.reactor.full").withStyle(ChatFormatting.GOLD), true);
            return ItemInteractionResult.FAIL;
        }
        if (stack.isEmpty() && player.isShiftKeyDown()) {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            if (!shutDown()) {
                player.displayClientMessage(Component.translatable("message.fundamentals.reactor.at_power").withStyle(ChatFormatting.GOLD), true);
                return ItemInteractionResult.FAIL;
            }
            ItemStack out = unload();
            if (out.isEmpty()) return ItemInteractionResult.FAIL;
            player.setItemInHand(hand, out);
            setChanged();
            sendData();
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private final IItemHandler head = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return stack;
            if (simulate) {
                ReactorBlockEntity self = ReactorBlockEntity.this;
                String id = Fission.id(stack);
                ItemStack[] into = Fission.FUEL.contains(id) ? self.fuel : Fission.ROD_WORTH.containsKey(id) ? self.rods : null;
                boolean room = into != null && self.shutDown() && java.util.Arrays.stream(into).anyMatch(ItemStack::isEmpty);
                return room ? stack.copyWithCount(stack.getCount() - 1) : stack;
            }
            return load(stack) ? stack.copyWithCount(stack.getCount() - 1) : stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            String id = Fission.id(stack);
            return Fission.FUEL.contains(id) || Fission.ROD_WORTH.containsKey(id);
        }
    };

    @Override
    protected net.minecraft.world.phys.AABB createRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(8, 14, 8);
    }

    @Override
    public IFluidHandler fluid(String port) {
        return "feedwater".equals(port) ? feedwater : "steam".equals(port) ? steam : null;
    }

    @Override
    public IItemHandler items(String port) {
        return "head".equals(port) ? head : null;
    }

    // ---- signals -------------------------------------------------------------------------------------------------------------------

    @Override
    public void partSignal(BlockPos pos, boolean on) {
        if (on) {
            powered.add(pos.immutable());
            if (core.trip == Core.Trip.NONE) core.trip = Core.Trip.MANUAL;
        } else {
            powered.remove(pos);
        }
    }

    @Override
    public int signal() {
        return (int) Math.round(Math.clamp(core.thermalPower() / Core.RATED, 0, 1) * 15);
    }

    // ---- running -------------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || dismantling) return;
        int withdrawn = level.getBestNeighborSignal(worldPosition);
        core.rodDemand = 1 - withdrawn / 15.0;
        core.pumpDemand = pumpSpeed();
        core.assemblies = assemblies();
        double burnt = 0, worth = 0;
        for (int i = 0; i < fuel.length; i++) if (!fuel[i].isEmpty()) burnt += burn[i];
        core.burnup = core.assemblies == 0 ? 0 : burnt / core.assemblies;
        for (ItemStack rod : rods) if (!rod.isEmpty()) worth += Fission.ROD_WORTH.getOrDefault(Fission.id(rod), 0.0);
        core.rodWorth = worth;
        // the steam generator boils what feedwater it has into what room its drum has
        double kg = Math.min(feedwater.getFluidAmount(), steam.getSpace()) + 0.0;
        core.sgLimit = kg / DT * STEAM_ENTHALPY;
        // a trip resets once the rods are demanded fully in, nothing holds it, and nothing would trip it again
        if (core.trip != Core.Trip.NONE && core.trip != Core.Trip.CORE_DAMAGE && withdrawn == 0 && powered.isEmpty()
                && core.rods >= 0.999 && core.hotLeg() < 335 && core.n < 1) {
            core.trip = Core.Trip.NONE;
        }
        core.step(DT);
        boiling += core.toSteam * DT / STEAM_ENTHALPY;
        int whole = (int) boiling;
        if (whole > 0) {
            int drawn = feedwater.take(whole).getAmount();
            steam.put(new FluidStack(Fission.steam(), drawn));
            boiling -= whole;
        }
        steamRate = core.toSteam / STEAM_ENTHALPY;
        burnFuel();
        if (core.damaged && !released) release();
        if (core.melted) {
            meltdown();
            return;
        }
        if (++sinceScan >= 600) {
            sinceScan = 0;
            stack = findStack();
        }
        if (level.getGameTime() % 10 == 0) sendData();
        if (signal() != sentSignal) {
            sentSignal = signal();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void burnFuel() {
        if (core.assemblies == 0 || core.n <= 0) return;
        double share = core.fissionPower() / core.assemblies / (Core.RATED / Core.SLOTS) * DT / LIFE_SECONDS;
        for (int i = 0; i < fuel.length; i++) {
            if (fuel[i].isEmpty()) continue;
            burn[i] += share;
            if (burn[i] >= 1) {
                // a spent assembly is discharged at once, into a container on the vessel head or onto it
                fuel[i] = ItemStack.EMPTY;
                burn[i] = 0;
                SpentFuel.discharge(level, portPos("head"));
                setChanged();
            }
        }
    }

    /** The nearest of The Factory's smokestacks within 16 blocks, the reactor building's vent stack: its top. */
    private BlockPos findStack() {
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-16, 0, -16), worldPosition.offset(16, 24, 16))) {
            if (!isStack(level.getBlockState(pos))) continue;
            double d = pos.distSqr(worldPosition);
            if (d < nearest) {
                nearest = d;
                best = pos.immutable();
            }
        }
        if (best == null) return null;
        while (isStack(level.getBlockState(best.above()))) best = best.above();
        return best;
    }

    private static boolean isStack(BlockState state) {
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("tfmg") && id.getPath().endsWith("smokestack");
    }

    /**
     * The cladding has failed and the fission products in the fuel's gap are loose in the coolant and the building. With a vent stack
     * they go up it and come down thinner and wider; without one they come out at the ground around the plant.
     */
    private void release() {
        released = true;
        if (!(level instanceof ServerLevel server)) return;
        if (stack != null) Fallout.get(server).add(stack, 32, Fallout.DIRTY_TICKS);
        else Fallout.get(server).add(worldPosition, 16, Fallout.DIRTY_TICKS);
        setChanged();
    }

    /**
     * The core has melted. Melted in a power excursion while still under water, the fuel fragments into it and flashes it to steam
     * and the vessel bursts, as at SL-1: a steam explosion that scatters corium. Melted slowly in an uncovered core, it slumps through
     * the bottom of the vessel as a pool of corium, as at Three Mile Island and Fukushima. Either way the plant is lost with its fuel,
     * and fallout lies around it for three days, carried up and wider by a vent stack if there is one.
     */
    private void meltdown() {
        if (!(level instanceof ServerLevel server)) return;
        boolean exploded = core.exploded;
        BlockPos vessel = Structure.place(worldPosition, facing(), new BlockPos(-2, 0, -4));
        BlockPos fallout = stack != null ? stack : vessel;
        dismantle(false);
        if (exploded) server.explode(null, vessel.getX() + 0.5, vessel.getY() + 3, vessel.getZ() + 0.5, 5.0F, Level.ExplosionInteraction.BLOCK);
        var random = server.getRandom();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos at = exploded ? vessel.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4) : vessel.offset(dx, 0, dz);
                while (at.getY() > server.getMinBuildHeight() && server.getBlockState(at.below()).canBeReplaced()) at = at.below();
                server.setBlock(at, Fission.corium().defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        server.sendParticles(ParticleTypes.LARGE_SMOKE, vessel.getX() + 0.5, vessel.getY() + 4, vessel.getZ() + 0.5, 60, 2, 3, 2, 0.05);
        Fallout.get(server).add(fallout, stack != null ? 40 : 24, Fallout.TICKS);
    }

    @Override
    public void dismantle(boolean drop) {
        if (dismantling || level == null) return;
        dismantling = true;
        if (drop) {
            Block.popResource(level, worldPosition, new ItemStack(Fission.kit(Fission.REACTOR)));
            for (int i = 0; i < fuel.length; i++) if (!fuel[i].isEmpty()) Block.popResource(level, worldPosition, withBurnup(fuel[i], burn[i]));
            for (ItemStack rod : rods) if (!rod.isEmpty()) Block.popResource(level, worldPosition, rod);
        }
        Structure.clear(level, worldPosition, facing(), plan());
        level.setBlock(worldPosition, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    // ---- saving --------------------------------------------------------------------------------------------------------------------

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        CompoundTag c = new CompoundTag();
        c.putDouble("N", core.n);
        c.putDouble("Precursors", core.precursors);
        c.putDouble("Fuel", core.fuel);
        c.putDouble("Coolant", core.coolant);
        c.putDouble("Mass", core.mass);
        c.putDouble("Flow", core.flow);
        c.putDouble("Rods", core.rods);
        c.putDouble("RodDemand", core.rodDemand);
        c.putDouble("Iodine", core.iodine);
        c.putDouble("Xenon", core.xenon);
        for (int i = 0; i < 4; i++) c.putDouble("Decay" + i, core.decay[i]);
        c.putString("Trip", core.trip.name());
        c.putBoolean("Damaged", core.damaged);
        c.putDouble("Reactivity", core.reactivity);
        c.putDouble("Burnup", core.burnup);
        c.putBoolean("RodStop", core.rodStop);
        c.putInt("Assemblies", assemblies());
        c.putDouble("ToSteam", core.toSteam);
        c.putDouble("PumpDemand", core.pumpDemand);
        c.putDouble("Zirconium", core.zirconium);
        tag.put("Core", c);
        tag.putDouble("SteamRate", steamRate);
        tag.putInt("RodCount", rodCount());
        tag.putBoolean("Stack", stack != null);
        tag.putBoolean("Released", released);
        tag.put("Feedwater", feedwater.writeToNBT(registries, new CompoundTag()));
        tag.put("Steam", steam.writeToNBT(registries, new CompoundTag()));
        if (clientPacket) return;
        ListTag list = new ListTag();
        for (int i = 0; i < fuel.length; i++) {
            if (fuel[i].isEmpty()) continue;
            CompoundTag slot = new CompoundTag();
            slot.putInt("Slot", i);
            slot.putDouble("Burn", burn[i]);
            slot.put("Item", fuel[i].save(registries));
            list.add(slot);
        }
        tag.put("FuelSlots", list);
        ListTag rodList = new ListTag();
        for (ItemStack rod : rods) if (!rod.isEmpty()) rodList.add(rod.save(registries));
        tag.put("RodSlots", rodList);
        tag.putDouble("Boiling", boiling);
    }

    private int clientRods;
    private boolean clientStack;

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        CompoundTag c = tag.getCompound("Core");
        core.n = c.getDouble("N");
        core.precursors = c.getDouble("Precursors");
        core.fuel = c.contains("Fuel") ? c.getDouble("Fuel") : 20;
        core.coolant = c.contains("Coolant") ? c.getDouble("Coolant") : 20;
        core.mass = c.contains("Mass") ? c.getDouble("Mass") : Core.COOLANT;
        core.flow = c.contains("Flow") ? c.getDouble("Flow") : Core.NATURAL;
        core.rods = c.contains("Rods") ? c.getDouble("Rods") : 1;
        core.rodDemand = c.contains("RodDemand") ? c.getDouble("RodDemand") : 1;
        core.iodine = c.getDouble("Iodine");
        core.xenon = c.getDouble("Xenon");
        for (int i = 0; i < 4; i++) core.decay[i] = c.getDouble("Decay" + i);
        try {
            core.trip = Core.Trip.valueOf(c.getString("Trip"));
        } catch (IllegalArgumentException e) {
            core.trip = Core.Trip.NONE;
        }
        core.damaged = c.getBoolean("Damaged");
        core.reactivity = c.getDouble("Reactivity");
        core.burnup = c.getDouble("Burnup");
        core.rodStop = c.getBoolean("RodStop");
        core.toSteam = c.getDouble("ToSteam");
        core.pumpDemand = c.getDouble("PumpDemand");
        core.zirconium = c.contains("Zirconium") ? c.getDouble("Zirconium") : Core.ZIRCONIUM;
        steamRate = tag.getDouble("SteamRate");
        released = tag.getBoolean("Released");
        feedwater.readFromNBT(registries, tag.getCompound("Feedwater"));
        steam.readFromNBT(registries, tag.getCompound("Steam"));
        if (clientPacket) {
            core.assemblies = c.getInt("Assemblies");
            clientRods = tag.getInt("RodCount");
            clientStack = tag.getBoolean("Stack");
            return;
        }
        java.util.Arrays.fill(fuel, ItemStack.EMPTY);
        for (Tag entry : tag.getList("FuelSlots", Tag.TAG_COMPOUND)) {
            CompoundTag slot = (CompoundTag) entry;
            int i = slot.getInt("Slot");
            if (i < 0 || i >= fuel.length) continue;
            fuel[i] = ItemStack.parseOptional(registries, slot.getCompound("Item"));
            burn[i] = slot.getDouble("Burn");
        }
        java.util.Arrays.fill(rods, ItemStack.EMPTY);
        ListTag rodList = tag.getList("RodSlots", Tag.TAG_COMPOUND);
        for (int i = 0; i < rodList.size() && i < rods.length; i++) rods[i] = ItemStack.parseOptional(registries, rodList.getCompound(i));
        boiling = tag.getDouble("Boiling");
    }

    // ---- the goggles ---------------------------------------------------------------------------------------------------------------

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        Component name = getBlockState().getBlock().getName();
        int loaded = level != null && level.isClientSide ? core.assemblies : assemblies();
        int rodsIn = level != null && level.isClientSide ? clientRods : rodCount();
        String state = core.damaged ? "reactor_damaged" : core.trip != Core.Trip.NONE ? "reactor_tripped" : loaded == 0 ? "reactor_empty"
                : core.n >= 0.02 ? "reactor_at_power" : core.reactivity > -1e-4 ? "reactor_critical" : "reactor_subcritical";
        Readout.status(tooltip, name, state, Component.translatable("goggles.fundamentals.reactor.trip." + core.trip.name().toLowerCase()));
        double thermal = core.thermalPower();
        Readout.bar(tooltip, "reactor_power", thermal, Core.RATED, thermal < Core.RATED * 1.03,
                Component.translatable("goggles.fundamentals.reactor.power", mw(thermal), mw(Core.RATED), mw(core.decayHeat())));
        double rho = core.reactivity;
        tooltip.add(Readout.indent(Component.translatable("goggles.fundamentals.reactor.reactivity", Math.round(rho * 1e5),
                String.format("%.2f", rho / core.beta()), Math.round(-Core.SIGMA_PHI * core.xenon / Core.NU * 1e5)).withStyle(ChatFormatting.GRAY)));
        Readout.bar(tooltip, "reactor_rods", 1 - core.rods, 1, !core.rodStop, Component.translatable("goggles.fundamentals.reactor.rods",
                Math.round(core.rods * 228), Math.round((1 - core.rodDemand) * 15), rodsIn));
        Readout.bar(tooltip, "reactor_temperature", core.hotLeg(), 343, core.hotLeg() < 335, Component.translatable("goggles.fundamentals.reactor.temperatures",
                Math.round(core.hotLeg()), Math.round(core.coldLeg()), Math.round(core.fuel), Math.round(core.pressure())));
        Readout.bar(tooltip, "reactor_flow", core.flow, 1, core.flow > 0.87 || core.n < 0.1, Component.translatable("goggles.fundamentals.reactor.flow",
                Math.round(core.flow * Core.FLOW), Math.round(core.flow * 100), Math.round(core.mass / 1000.0)));
        Readout.bar(tooltip, "reactor_steam", steamRate, Core.RATED / STEAM_ENTHALPY, steamRate > 0,
                Component.translatable("goggles.fundamentals.reactor.steam", String.format("%.1f", steamRate), feedwater.getFluidAmount(), steam.getFluidAmount()));
        tooltip.add(Readout.indent(Component.translatable("goggles.fundamentals.reactor.fuel", loaded, Core.SLOTS,
                Math.round(core.burnup * 1000) / 10.0).withStyle(ChatFormatting.GRAY)));
        boolean vented = level != null && level.isClientSide ? clientStack : stack != null;
        tooltip.add(Readout.indent(Component.translatable(vented ? "goggles.fundamentals.reactor.vented" : "goggles.fundamentals.reactor.unvented").withStyle(ChatFormatting.GRAY)));
        if (core.pumpDemand <= 0) Readout.needs(tooltip, "reactor_pump_power");
        if (loaded > 0 && rodsIn == 0) Readout.needs(tooltip, "reactor_no_rods");
        if (feedwater.getFluidAmount() == 0 && core.coolant > 105) Readout.needs(tooltip, "reactor_feedwater");
        return true;
    }

    static String mw(double watts) {
        return String.format(watts >= 10e6 ? "%.0f" : "%.1f", watts / 1e6);
    }
}
