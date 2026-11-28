package ai.gsmc.fundamentals.survey;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;

/**
 * A ground-penetrating radar, as GSSI and Mala build them: a bow-tie antenna pressed to a surface sends a nanosecond pulse in and
 * times its echoes off whatever changes the ground's permittivity, a cave's air, water, a metal pipe, clay under sand. The pulse
 * fades as the ground conducts, 1,640·σ/√ε dB a metre in a low-loss medium, so it runs tens of metres into dry rock, sand or ice,
 * a metre into wet clay, and not at all past metal. The low band (100 MHz) reaches farthest, the high band (1 GHz) resolves to a
 * few centimetres but loses more; the velocity, c/√ε, is only known to a tenth, so a depth is only good to a tenth. The third mode
 * is a stud finder's capacitive plate, which feels any change of material a block or two behind a wall.
 */
public class GroundRadarItem extends Item {

    public enum Band {
        LOW(100e6, 70, 64), HIGH(1e9, 50, 32), STUD(0, 0, 2);

        public final double hertz, budget;
        public final int reach;

        Band(double hertz, double budget, int reach) {
            this.hertz = hertz;
            this.budget = budget;
            this.reach = reach;
        }
    }

    /** The relative permittivity, conductivity in S/m, and whether a pulse stops there, as a conductor stops it. */
    public record Medium(double permittivity, double conductivity, boolean metal) {
        static final Medium AIR = new Medium(1, 0, false);

        /** The one-way loss in dB a metre: the conductive loss of a low-loss medium, and the scattering that grows with frequency. */
        double loss(Band band) {
            return 1640 * conductivity / Math.sqrt(permittivity) + 0.1 * band.hertz / 100e6;
        }

        /** The size of the complex permittivity at the band's frequency, which sets how strongly an interface reflects. */
        double magnitude(Band band) {
            double loss = conductivity / (2 * Math.PI * Math.max(band.hertz, 1e6) * 8.854e-12);
            return Math.sqrt(permittivity * permittivity + loss * loss);
        }
    }

    /** What a pulse found: the distance from the face to the echo, give or take; what it was; how far the pulse could reach. */
    public record Scan(boolean found, double distance, double uncertainty, String kind, double reach, String trace) {}

    /** The weakest echo worth reporting, and within one kind of ground, the contrast that counts as a change of material. */
    static final double STEP = 0.1, MIN_REFLECTION = 0.15, STRONG = 0.25;
    private static final String BARS = " ▁▂▃▄▅▆▇█";

    public GroundRadarItem(Properties properties) {
        super(properties);
    }

    public static Band band(ItemStack stack) {
        Integer i = stack.get(Survey.radarBand());
        return Band.values()[i == null ? 0 : Math.floorMod(i, Band.values().length)];
    }

    public static Medium medium(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) {
            if (state.getFluidState().is(FluidTags.LAVA)) return new Medium(10, 5, false);
            if (Ground.oil(state)) return new Medium(2.2, 1e-4, false);
            return new Medium(80, 0.03, false);
        }
        if (state.isAir() || !state.blocksMotion()) return Medium.AIR;
        Medium dry = dryMedium(state);
        if (dry.metal) return dry;
        boolean wet = state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
        for (Direction side : Direction.values()) wet |= level.getFluidState(pos.relative(side)).is(FluidTags.WATER);
        // water in the pores: the permittivity climbs toward water's and the conductivity tenfold
        return wet ? new Medium(Math.min(dry.permittivity + 10, 30), dry.conductivity * 10 + 0.01, false) : dry;
    }

    public static Medium dryMedium(BlockState state) {
        if (Ground.oil(state)) return new Medium(5, 5e-4, false);
        byte kind = Ground.kind(state);
        if (kind == Ground.ORE) return new Medium(10, 0.01 * Math.pow(10, Ground.band(state)), false);
        if (kind == Ground.STRUCTURE && Densities.contrast(state) > 0 || state.is(Blocks.IRON_BARS) || state.is(BlockTags.RAILS)) return new Medium(1, 1e7, true);
        if (state.is(Blocks.CLAY) || state.is(Blocks.MUD) || state.is(Blocks.PACKED_MUD) || state.is(Blocks.MUD_BRICKS)) return new Medium(25, 0.2, false);
        if (state.is(BlockTags.SNOW)) return new Medium(1.5, 1e-6, false);
        if (state.is(BlockTags.ICE)) return new Medium(3.2, 1e-5, false);
        if (state.is(BlockTags.SAND)) return new Medium(4, 1e-4, false);
        if (state.is(Tags.Blocks.SANDSTONE_BLOCKS) || state.is(Tags.Blocks.GRAVELS)) return new Medium(5, 1e-3, false);
        if (state.is(BlockTags.DIRT)) return new Medium(12, 0.01, false);
        if (state.is(Blocks.DEEPSLATE)) return new Medium(7, 1e-4, false);
        if (state.is(Blocks.CALCITE) || state.is(Blocks.DRIPSTONE_BLOCK)) return new Medium(7, 5e-4, false);
        if (state.is(Blocks.TUFF)) return new Medium(8, 2e-3, false);
        if (state.is(BlockTags.BASE_STONE_NETHER)) return new Medium(8, 0.01, false);
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)) return new Medium(2, 1e-5, false);
        if (state.is(Tags.Blocks.GLASS_BLOCKS)) return new Medium(6, 1e-9, false);
        if (kind == Ground.STRUCTURE) return new Medium(7, 5e-3, false);
        return new Medium(6, 1e-3, false);
    }

    static String name(Medium medium, BlockState state) {
        if (medium.metal) return "metal";
        byte kind = Ground.kind(state);
        return switch (kind) {
            case Ground.VOID -> "void";
            case Ground.WATER -> "water";
            case Ground.LAVA -> "lava";
            case Ground.OIL -> "oil";
            case Ground.ORE -> "ore";
            case Ground.STRUCTURE -> "structure";
            default -> "change";
        };
    }

    /** How far a pulse can go into a material, there and back inside the band's dynamic range. */
    public static double reach(Medium medium, Band band) {
        if (band == Band.STUD) return band.reach;
        return Math.min(band.reach, band.budget / (2 * medium.loss(band)));
    }

    /** Sends a pulse in from where {@code face} meets the surface, along {@code direction}. */
    public static Scan scan(Level level, Vec3 face, Vec3 direction, Band band) {
        Vec3 dir = direction.normalize();
        BlockPos start = BlockPos.containing(face.add(dir.scale(0.01)));
        Medium last = medium(level, start);
        BlockState lastState = level.getBlockState(start);
        BlockPos at = start;
        double loss = 0;
        int samples = 24;
        double window = band == Band.STUD ? band.reach : Math.min(band.reach, Math.max(8, reach(last, band)));
        double[] trace = new double[samples];
        Scan first = null;
        for (double t = STEP; t <= band.reach; t += STEP) {
            BlockPos pos = BlockPos.containing(face.add(dir.scale(t)));
            if (pos.equals(at)) {
                loss += 2 * last.loss(band) * STEP;
                if (band != Band.STUD && loss > band.budget) break;
                continue;
            }
            at = pos;
            Medium next = medium(level, pos);
            BlockState state = level.getBlockState(pos);
            double reflection;
            if (band == Band.STUD) {
                reflection = state.getBlock() != lastState.getBlock() ? 1 : 0;
            } else {
                double a = Math.sqrt(last.magnitude(band)), b = Math.sqrt(next.magnitude(band));
                reflection = next.metal ? 1 : Math.abs(a - b) / (a + b);
            }
            // the echo comes back over the noise if what it lost there and back, and at the interface, leaves it inside the budget
            double echo = band == Band.STUD ? reflection : loss + 20 * Math.log10(1 / Math.max(reflection, 1e-6)) <= band.budget ? reflection : 0;
            if (t < window) trace[Math.min(samples - 1, (int) (t / window * samples))] += echo * (band == Band.STUD ? 1 : Math.pow(10, -loss / 40));
            boolean distinct = Ground.kind(state) != Ground.kind(lastState) || next.metal || band == Band.STUD || reflection >= STRONG;
            if (first == null && echo >= MIN_REFLECTION && distinct) {
                double resolution = band == Band.STUD ? 0.5 : 3e8 / Math.sqrt(last.permittivity) / band.hertz / 4;
                first = new Scan(true, t, Math.max(resolution, 0.1 * t), name(next, state), reach(last, band), "");
            }
            if (next.metal) break;
            last = next;
            lastState = state;
        }
        String drawn = draw(trace);
        return first == null ? new Scan(false, 0, 0, "", reach(medium(level, start), band), drawn)
                : new Scan(true, first.distance(), first.uncertainty(), first.kind(), first.reach(), drawn);
    }

    /** An A-scan as a row of bars, the echo's strength at each depth, the surface at the left. */
    static String draw(double[] trace) {
        double max = 0;
        for (double v : trace) max = Math.max(max, v);
        StringBuilder out = new StringBuilder();
        for (double v : trace) out.append(BARS.charAt(max == 0 ? 0 : (int) Math.round(Math.sqrt(v / max) * (BARS.length() - 1))));
        return out.toString();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            Band next = Band.values()[(band(stack).ordinal() + 1) % Band.values().length];
            stack.set(Survey.radarBand(), next.ordinal());
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.fundamentals.ground_radar.band." + next.name().toLowerCase(Locale.ROOT))
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        Band band = band(stack);
        String key = "message.fundamentals.ground_radar.";
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(player.blockInteractionRange())), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            player.displayClientMessage(Component.translatable(key + "no_surface").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.consume(stack);
        }
        Scan scan = scan(level, hit.getLocation(), look, band);
        String bandName = Component.translatable(key + "band." + band.name().toLowerCase(Locale.ROOT)).getString();
        if (scan.found()) {
            player.displayClientMessage(Component.translatable(key + "found", bandName, Component.translatable(key + "kind." + scan.kind()),
                    String.format(Locale.ROOT, "%.1f", scan.distance()), String.format(Locale.ROOT, "%.1f", scan.uncertainty()), scan.trace())
                    .withStyle(ChatFormatting.YELLOW), true);
            Vec3 mark = hit.getLocation().add(look.normalize().scale(scan.distance()));
            server.sendParticles(serverPlayer, new DustParticleOptions(new Vector3f(0.3F, 1F, 0.9F), 1.2F), true, mark.x, mark.y, mark.z, 12, 0.15, 0.15, 0.15, 0);
        } else {
            player.displayClientMessage(Component.translatable(key + "nothing", bandName, String.format(Locale.ROOT, "%.0f", scan.reach()), scan.trace())
                    .withStyle(ChatFormatting.GRAY), true);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.4F, 1.8F);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("message.fundamentals.ground_radar.band." + band(stack).name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.fundamentals.ground_radar").withStyle(ChatFormatting.GRAY));
    }
}
