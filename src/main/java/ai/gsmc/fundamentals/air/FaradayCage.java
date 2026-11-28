package ai.gsmc.fundamentals.air;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Faraday's cage of 1836: a closed shell of conductor carries a lightning stroke's current over its outside, and the field inside
 * stays at nothing. A shell is any closed surface of the blocks in {@code fundamentals:faraday_shield}: copper mesh and its pane,
 * copper blocks, grates, shut copper doors and trapdoors. A stroke aimed inside, at a lightning rod in there or by a trident or a
 * command, strikes the shell's roof instead, and nothing inside is struck. Wiring and redstone inside work as ever; the cage
 * stops only the stroke.
 */
public final class FaradayCage {

    public static final TagKey<Block> SHIELD = TagKey.create(Registries.BLOCK, Fundamentals.id("faraday_shield"));
    /** The most air a cage may hold, and how far its walls may stand from a place inside: a big room, not a valley. */
    public static final int VOLUME = 4096, REACH = 24;
    private static final int TTL = 20;

    private static Block mesh, pane;
    private static Item meshItem, paneItem;
    private static final Map<Level, Map<BlockPos, long[]>> CACHE = new WeakHashMap<>();

    private FaradayCage() {}

    public static Block mesh() { return mesh; }
    public static Block pane() { return pane; }

    public static List<Item> items() {
        return List.of(meshItem, paneItem);
    }

    public static boolean shields(BlockState state) {
        return state.is(SHIELD) && !(state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN));
    }

    /**
     * Whether a place is inside a closed shell: a flood from it, through anything that is not shield, that runs out before it
     * reaches {@link #REACH} blocks away or fills {@link #VOLUME}. A shield block itself is the shell, not inside it.
     */
    public static boolean enclosed(Level level, BlockPos pos) {
        // shortcut: a reading may be up to a second stale after the shell is opened or closed; fine for strokes and charge
        Map<BlockPos, long[]> cache = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        long now = level.getGameTime();
        long[] hit = cache.get(pos);
        if (hit != null && now - hit[0] < TTL) return hit[1] == 1;
        if (cache.size() > 1024) cache.clear();
        boolean inside = flood(level, pos.immutable());
        cache.put(pos.immutable(), new long[]{now, inside ? 1 : 0});
        return inside;
    }

    private static boolean flood(Level level, BlockPos start) {
        if (shields(level.getBlockState(start)) || !roofed(level, start)) return false;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (seen.contains(next) || shields(level.getBlockState(next))) continue;
                if (Math.abs(next.getX() - start.getX()) > REACH || Math.abs(next.getY() - start.getY()) > REACH
                        || Math.abs(next.getZ() - start.getZ()) > REACH || seen.size() >= VOLUME || level.isOutsideBuildHeight(next)) return false;
                seen.add(next);
                queue.add(next);
            }
        }
        return true;
    }

    /** The cheap test first: a closed shell has shield straight overhead. */
    private static boolean roofed(Level level, BlockPos start) {
        BlockPos.MutableBlockPos at = start.mutable();
        for (int i = 0; i < REACH; i++) if (shields(level.getBlockState(at.move(Direction.UP)))) return true;
        return false;
    }

    /** A stroke that would land inside a cage lands on its roof. */
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof LightningBolt bolt) || !enclosed(event.getLevel(), bolt.blockPosition())) return;
        BlockPos.MutableBlockPos at = bolt.blockPosition().mutable();
        for (int i = 0; i < REACH; i++) {
            if (shields(event.getLevel().getBlockState(at.move(Direction.UP)))) {
                bolt.moveTo(Vec3.atBottomCenterOf(at.above()));
                return;
            }
        }
    }

    /** And whatever is inside is not struck by one landing close outside. */
    public static void onStruck(EntityStruckByLightningEvent event) {
        if (enclosed(event.getEntity().level(), event.getEntity().blockPosition())) event.setCanceled(true);
    }

    public static void registerBlocks(BiConsumer<ResourceLocation, Block> registry) {
        BlockBehaviour.Properties copper = BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F)
                .sound(SoundType.COPPER_GRATE).requiresCorrectToolForDrops().noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
        registry.accept(Fundamentals.id("copper_mesh"), mesh = new TransparentBlock(copper));
        registry.accept(Fundamentals.id("copper_mesh_pane"), pane = new IronBarsBlock(copper));
    }

    public static void registerItems(BiConsumer<ResourceLocation, Item> registry) {
        registry.accept(Fundamentals.id("copper_mesh"), meshItem = new BlockItem(mesh, new Item.Properties()));
        registry.accept(Fundamentals.id("copper_mesh_pane"), paneItem = new BlockItem(pane, new Item.Properties()));
    }
}
