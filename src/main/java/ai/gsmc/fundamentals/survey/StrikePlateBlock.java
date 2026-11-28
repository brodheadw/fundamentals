package ai.gsmc.fundamentals.survey;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A steel strike plate: the shallow seismic survey's source. A crew lays a heavy plate on the ground and strikes it with a
 * sledgehammer, and the geophones hear the blow; no charge in a shot hole, nothing blown up. A blow carries little energy, so it
 * images only the ground near the surface, as a hammer survey does. Strike it with a smithing hammer.
 */
public class StrikePlateBlock extends Block {
    public static final MapCodec<StrikePlateBlock> CODEC = simpleCodec(StrikePlateBlock::new);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 2, 14);
    /** A hammer blow, taken as a tenth of a kilogram of explosive: it images about eighteen blocks down. */
    public static final double BLOW_TONNES = 1.0E-4;

    public StrikePlateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(ai.gsmc.fundamentals.ironworking.IronWorking.smithingHammer())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (player.getCooldowns().isOnCooldown(held.getItem())) return ItemInteractionResult.CONSUME;
        if (level instanceof ServerLevel server) {
            strike(server, pos);
            held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            player.getCooldowns().addCooldown(held.getItem(), 20);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** One blow on the plate: a small shot for any seismograph whose spread is near. */
    public static void strike(ServerLevel level, BlockPos pos) {
        Disturbances.add(level, Disturbances.Kind.QUAKE, pos, Disturbances.magnitude(BLOW_TONNES));
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8F, 0.6F);
    }
}
