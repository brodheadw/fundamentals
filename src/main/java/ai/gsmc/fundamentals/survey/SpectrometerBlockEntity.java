package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.heat.ThermometerBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.UUID;

/**
 * An arc emission spectrograph, as assay offices and geological surveys ran them from the 1930s. A loose sample, a lump, dust,
 * nugget or ingot, is packed into the cup of the lower graphite electrode and burnt away in a DC arc; a block is sparked where it
 * stands and handed back, a spark taking only milligrams from its face. Each element's light falls on its own line of the
 * spectrum, and the lines' strength is its share by mass. The result comes out on a printed slip.
 */
public class SpectrometerBlockEntity extends SurveyBlockEntity {

    /** Three seconds in the arc: a real DC arc burns a sample to completion in half a minute or so. */
    public static final int BURN = 60;

    private ItemStack sample = ItemStack.EMPTY, assayed = ItemStack.EMPTY;
    private int burn;
    private UUID operator;

    public SpectrometerBlockEntity(BlockPos pos, BlockState state) {
        super(Survey.spectrometerEntity(), pos, state);
    }

    public ItemStack sample() { return sample; }
    public ItemStack assayed() { return assayed; }
    public boolean burning() { return burn > 0; }

    /** A block is sparked and kept on the stand till taken back; anything else goes into the arc. */
    static boolean sparked(ItemStack stack) {
        return stack.getItem() instanceof BlockItem;
    }

    /** Takes one of what is in hand as the sample, if there is a reference for it and the stand is free. */
    public boolean insert(ItemStack stack, Player player) {
        if (burning() || !sample.isEmpty() || Assay.of(stack) == null) return false;
        sample = stack.copyWithCount(1);
        burn = BURN;
        operator = player == null ? null : player.getUUID();
        changed();
        return true;
    }

    /** Hands back a sparked block left on the stand. */
    public ItemStack takeSample() {
        if (burning()) return ItemStack.EMPTY;
        ItemStack out = sample;
        sample = ItemStack.EMPTY;
        changed();
        return out;
    }

    private void changed() {
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            if (state.getValue(BlockStateProperties.LIT) != burning()) level.setBlock(worldPosition, state = state.setValue(BlockStateProperties.LIT, burning()), Block.UPDATE_ALL);
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    static void tick(Level level, BlockPos pos, BlockState state, SpectrometerBlockEntity spectrometer) {
        if (spectrometer.burn <= 0) return;
        spectrometer.burn--;
        if (level.isClientSide) {
            spectrometer.glow(level);
        } else if (level instanceof ServerLevel server) {
            if (spectrometer.burn % 10 == 0) level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.4F, 1.6F + level.random.nextFloat() * 0.3F);
            if (spectrometer.burn == 0) spectrometer.finish(server);
        }
    }

    /** Where the arc strikes, between the electrodes in the stand at the front left, in block coordinates. */
    public static double[] arc(Direction facing) {
        double x = 12.0 / 16 - 0.5, z = 5.0 / 16 - 0.5;
        return switch (facing) {
            case EAST -> new double[]{0.5 - z, 10.5 / 16, 0.5 + x};
            case SOUTH -> new double[]{0.5 - x, 10.5 / 16, 0.5 - z};
            case WEST -> new double[]{0.5 + z, 10.5 / 16, 0.5 - x};
            default -> new double[]{0.5 + x, 10.5 / 16, 0.5 + z};
        };
    }

    private void glow(Level level) {
        double[] at = arc(facing());
        var random = level.random;
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + at[0] + (random.nextDouble() - 0.5) * 0.1,
                worldPosition.getY() + at[1], worldPosition.getZ() + at[2] + (random.nextDouble() - 0.5) * 0.1,
                (random.nextDouble() - 0.5) * 0.1, random.nextDouble() * 0.05, (random.nextDouble() - 0.5) * 0.1);
        if (random.nextInt(3) == 0) level.addParticle(sparked(sample) ? ParticleTypes.WAX_OFF : ParticleTypes.SMALL_FLAME,
                worldPosition.getX() + at[0], worldPosition.getY() + at[1] + 0.05, worldPosition.getZ() + at[2], 0, 0.01, 0);
        if (random.nextInt(8) == 0) level.addParticle(ParticleTypes.SMOKE, worldPosition.getX() + at[0], worldPosition.getY() + at[1] + 0.25,
                worldPosition.getZ() + at[2], 0, 0.02, 0);
    }

    /** The burn is done: the slip is printed, the reading sent to whoever put the sample in, and a loose sample is gone. */
    public void finish(ServerLevel level) {
        burn = 0;
        assayed = sample.copy();
        if (!sparked(sample)) sample = ItemStack.EMPTY;
        Assay assay = Assay.of(assayed);
        if (assay != null) {
            List<Component> lines = assay.lines(assayed);
            Player player = operator == null ? null : level.getPlayerByUUID(operator);
            if (player != null && player.distanceToSqr(worldPosition.getCenter()) < 64 * 64) lines.forEach(player::sendSystemMessage);
            ItemStack slip = new ItemStack(Survey.assaySlip());
            slip.set(DataComponents.CUSTOM_NAME, Component.translatable("item.fundamentals.assay_slip.of", assayed.getHoverName())
                    .withStyle(s -> s.withItalic(false)));
            slip.set(DataComponents.LORE, new ItemLore(lines.subList(1, lines.size())));
            Direction front = facing();
            ItemEntity out = new ItemEntity(level, worldPosition.getX() + 0.5 + front.getStepX() * 0.6, worldPosition.getY() + 0.3,
                    worldPosition.getZ() + 0.5 + front.getStepZ() * 0.6, slip, front.getStepX() * 0.08, 0.05, front.getStepZ() * 0.08);
            level.addFreshEntity(out);
            level.playSound(null, worldPosition, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        changed();
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    @Override
    public Direction facing() {
        return getBlockState().getValue(ThermometerBlock.FACING);
    }

    @Override
    protected void read(ServerLevel level) {}

    /** The comparator reads the last sample's grade, or failing one its chief element. */
    @Override
    public double fraction() {
        Assay assay = Assay.of(assayed);
        if (assay == null) return 0;
        double grade = assay.grade().isEmpty() ? assay.elements().values().stream().mapToDouble(Double::doubleValue).max().orElse(0) : assay.gradePercent();
        return Math.clamp(grade / 100, 0, 1);
    }

    @Override
    protected void describe(List<Component> lines) {
        String key = "goggles.fundamentals.spectrometer.";
        if (burning()) {
            lines.add(Component.translatable(key + (sparked(sample) ? "sparking" : "burning"), sample.getHoverName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        Assay assay = Assay.of(assayed);
        if (assay == null) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.addAll(assay.lines(assayed));
        if (!sample.isEmpty()) lines.add(Component.translatable(key + "on_stand", sample.getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    protected void save(CompoundTag tag) {
        tag.putInt("burn", burn);
        if (operator != null) tag.putUUID("operator", operator);
    }

    @Override
    protected void load(CompoundTag tag) {
        burn = tag.getInt("burn");
        operator = tag.hasUUID("operator") ? tag.getUUID("operator") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!sample.isEmpty()) tag.put("sample", sample.save(registries));
        if (!assayed.isEmpty()) tag.put("assayed", assayed.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sample = ItemStack.parseOptional(registries, tag.getCompound("sample"));
        assayed = ItemStack.parseOptional(registries, tag.getCompound("assayed"));
    }
}
