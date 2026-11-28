package ai.gsmc.fundamentals.fission;

import ai.gsmc.fundamentals.goggles.Readout;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;

/**
 * A natural-draft cooling tower, 36 m high and 28 m across its base. Warm circulating water pumped into its inlet is sprayed over the
 * fill and falls through the air the tower's draft pulls in under its shell; it reaches the pond 10 K cooler, about 8 K above the
 * wet-bulb temperature, and the pond's water is drawn off at the controller. The draft, g·H·Δρ, about 18 Pa through 30 m of warm moist
 * air, moves some 770 kg of air a second through 530 m² of fill, enough to cool 1,200 kg of water a second at the design wet bulb of
 * 20 °C, 50 MW: fewer on a humid summer day, more in a frost. The heat goes mostly as the latent heat of the water that evaporates,
 * 1.4 % of what passes; with the drift and the blowdown that keeps the salts from building up, 1.9 % is lost and must be made up.
 */
public class CoolingTowerBlockEntity extends SmartBlockEntity implements PlantController, IHaveGoggleInformation {

    public static final double DESIGN_FLOW = 1195, DESIGN_WET_BULB = 20;
    /** Lost from each kilogram passed: evaporation at a 10 K range (4,186 × 10 × 0.8 / 2,430,000), drift, and blowdown at four cycles of concentration. */
    public static final double EVAPORATION = 0.0138, DRIFT = 0.0002, BLOWDOWN = EVAPORATION / 3;
    public static final double LOST = EVAPORATION + DRIFT + BLOWDOWN;
    static final double DT = 0.05;

    private final PortTank inlet = new PortTank(50_000, TurbineBlockEntity::coolingWater, true, this::setChanged);
    private final PortTank pond = new PortTank(370_000, TurbineBlockEntity::coolingWater, false, this::setChanged);
    private boolean dismantling;
    private double passing, evaporating, capacity = DESIGN_FLOW, wetBulb = DESIGN_WET_BULB, carry, keep;
    private int sinceCheck;

    public CoolingTowerBlockEntity(BlockPos pos, BlockState state) {
        super(Fission.towerEntity(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override public Structure.Plan plan() { return Structure.plan(Fission.TOWER); }
    @Override public Direction facing() { return getBlockState().getValue(PlantBlock.FACING); }
    @Override public BlockPos origin() { return worldPosition; }
    @Override public boolean dismantling() { return dismantling; }

    public PortTank inlet() { return inlet; }
    public PortTank pond() { return pond; }
    public double evaporating() { return evaporating; }

    /** What the tower can cool, kg/s: the draft and the air's capacity to take up heat both fall as the wet bulb rises. */
    public static double capacity(double wetBulb) {
        return DESIGN_FLOW * Math.clamp(1 + 0.03 * (DESIGN_WET_BULB - wetBulb), 0.3, 1.6);
    }

    /** The tower's centre at its top, where the plume leaves. */
    public Vec3 top() {
        BlockPos centre = Structure.place(worldPosition, facing(), new BlockPos(0, 36, -15));
        return new Vec3(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || dismantling) return;
        if (level.isClientSide) {
            plume();
            return;
        }
        if (++sinceCheck >= 100) {
            sinceCheck = 0;
            wetBulb = TurbineBlockEntity.wetBulb(level, worldPosition);
            capacity = capacity(wetBulb);
            if (!Structure.whole(level, worldPosition, facing(), plan())) {
                dismantle(true);
                return;
            }
        }
        // water falls through the fill as fast as the tower can cool it; what evaporates, drifts and is blown down is lost
        double kg = Math.min(inlet.getFluidAmount(), Math.min(capacity * DT, pond.getSpace() / (1 - LOST)));
        carry += kg;
        int whole = (int) carry;
        if (whole > 0) {
            FluidStack water = inlet.take(whole);
            keep += water.getAmount() * (1 - LOST);
            int kept = (int) keep;
            if (!water.isEmpty() && kept > 0) pond.put(water.copyWithAmount(kept));
            keep -= kept;
            carry -= whole;
        }
        passing += (kg / DT - passing) * 0.05;
        evaporating = passing * EVAPORATION;
        if (level.getGameTime() % 10 == 0) sendData();
    }

    /** The plume: saturated air leaving the top condenses into a white cloud, more of it the more the tower is cooling. */
    private void plume() {
        if (evaporating <= 0.1) return;
        Vec3 top = top();
        var random = level.getRandom();
        int puffs = (int) Math.ceil(evaporating / 4);
        for (int i = 0; i < puffs; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 8;
            level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, top.x + Math.cos(a) * r, top.y + random.nextDouble(),
                    top.z + Math.sin(a) * r, 0.01 * (random.nextDouble() - 0.5), 0.12 + random.nextDouble() * 0.05, 0.01 * (random.nextDouble() - 0.5));
        }
        if (random.nextInt(3) == 0) {
            level.addAlwaysVisibleParticle(ParticleTypes.CLOUD, true, top.x + (random.nextDouble() - 0.5) * 12, top.y + 0.5,
                    top.z + (random.nextDouble() - 0.5) * 12, 0, 0.2, 0);
        }
    }

    @Override
    public IFluidHandler fluid(String port) {
        return "inlet".equals(port) ? inlet : "controller".equals(port) ? pond : null;
    }

    @Override
    public int signal() {
        return (int) Math.round(15.0 * pond.getFluidAmount() / pond.getCapacity());
    }

    @Override
    public void dismantle(boolean drop) {
        if (dismantling || level == null) return;
        dismantling = true;
        if (drop) Block.popResource(level, worldPosition, new ItemStack(Fission.kit(Fission.TOWER)));
        Structure.clear(level, worldPosition, facing(), plan());
        level.setBlock(worldPosition, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(32, 40, 32);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inlet", inlet.writeToNBT(registries, new CompoundTag()));
        tag.put("Pond", pond.writeToNBT(registries, new CompoundTag()));
        tag.putDouble("Passing", passing);
        tag.putDouble("Evaporating", evaporating);
        tag.putDouble("Capacity", capacity);
        tag.putDouble("WetBulb", wetBulb);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inlet.readFromNBT(registries, tag.getCompound("Inlet"));
        pond.readFromNBT(registries, tag.getCompound("Pond"));
        passing = tag.getDouble("Passing");
        evaporating = tag.getDouble("Evaporating");
        capacity = tag.contains("Capacity") ? tag.getDouble("Capacity") : DESIGN_FLOW;
        wetBulb = tag.contains("WetBulb") ? tag.getDouble("WetBulb") : DESIGN_WET_BULB;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        Readout.status(tooltip, getBlockState().getBlock().getName(), passing > 1 ? "tower_cooling" : "tower_idle");
        Readout.bar(tooltip, "tower_flow", passing, capacity, passing < capacity * 0.98, Component.translatable("goggles.fundamentals.tower.flow",
                Math.round(passing), Math.round(capacity), ReactorBlockEntity.mw(passing * TurbineBlockEntity.WATER_CP * TurbineBlockEntity.RANGE)));
        Readout.bar(tooltip, "tower_pond", pond.getFluidAmount(), pond.getCapacity(), pond.getFluidAmount() > 0,
                Component.translatable("goggles.fundamentals.tower.pond", pond.getFluidAmount() / 1000, pond.getCapacity() / 1000, inlet.getFluidAmount() / 1000));
        tooltip.add(Readout.indent(Component.translatable("goggles.fundamentals.tower.loss", String.format("%.1f", evaporating),
                String.format("%.1f", passing * LOST), Math.round(wetBulb)).withStyle(ChatFormatting.GRAY)));
        if (pond.isEmpty()) Readout.needs(tooltip, "tower_makeup");
        return true;
    }
}
