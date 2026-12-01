package ai.gsmc.fundamentals.automaton;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;

import java.util.List;

/** A battery pack in hand or on your back. Worn, it tops up your cell-charged gear: each cell it gives restores a quarter. */
public class BatteryPackItem extends BlockItem implements Equipable {

    public BatteryPackItem(BatteryPackBlock block, Properties properties) {
        super(block, properties);
    }

    public static boolean isCell(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(Fundamentals.id("lead_acid_cell"));
    }

    public int capacity() {
        return ((BatteryPackBlock) getBlock()).capacity();
    }

    public static int cells(ItemStack stack) {
        Integer cells = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(BatteryPackBlock.CELLS);
        return cells == null ? 0 : cells;
    }

    public static void setCells(ItemStack stack, int cells) {
        stack.set(DataComponents.BLOCK_STATE, stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).with(BatteryPackBlock.CELLS, cells));
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.CHEST;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player) || player.tickCount % 20 != 0) return;
        if (player.getItemBySlot(EquipmentSlot.CHEST) != stack) return;
        topUp(player, stack);
    }

    /** Spends one cell on the first piece of cell-charged gear down by a quarter or more; false if there was nothing to do. */
    public static boolean topUp(Player player, ItemStack pack) {
        int cells = cells(pack);
        if (cells == 0) return false;
        var inventory = player.getInventory();
        for (List<ItemStack> compartment : List.of(inventory.items, inventory.offhand)) {
            for (ItemStack gear : compartment) {
                int quarter = gear.getMaxDamage() / 4;
                if (!gear.is(Automata.CELL_CHARGED) || quarter == 0 || gear.getDamageValue() < quarter) continue;
                gear.setDamageValue(gear.getDamageValue() - quarter);
                setCells(pack, cells - 1);
                player.level().playSound(null, player.blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 0.6F, 1.5F);
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.fundamentals.battery_pack.cells", cells(stack), capacity()));
        tooltip.add(Component.translatable("item.fundamentals.battery_pack.worn"));
    }
}
