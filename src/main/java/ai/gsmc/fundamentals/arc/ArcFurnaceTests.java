package ai.gsmc.fundamentals.arc;

import ai.gsmc.fundamentals.Fundamentals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArcFurnaceTests {

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** A whole furnace from (1, 1, 1) to (3, 2, 3); returns its core. */
    private static BlockPos furnace(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 2; y++) for (int z = 1; z <= 3; z++) helper.setBlock(new BlockPos(x, y, z), ArcFurnace.shell());
        return new BlockPos(2, 1, 2);
    }

    private static void ferrochromeCharge(ArcFurnaceBlockEntity core) {
        Item flux = BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse("tfmg:flux"))).orElseThrow().get(0).value();
        for (ItemStack stack : new ItemStack[] {new ItemStack(item("fundamentals:chromite_concentrate"), 2), new ItemStack(item("tfmg:coal_coke")), new ItemStack(flux)}) {
            core.insert(stack, false);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public void aFedFurnaceMeltsFerrochromeAndTapsSlag(GameTestHelper helper) {
        BlockPos core = furnace(helper);
        helper.setBlock(core.above(2), ArcFurnace.electrodes());
        helper.setBlock(core.above(2).north(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tfmg:creative_generator")));
        ArcFurnaceBlockEntity furnace = helper.getBlockEntity(core);
        ferrochromeCharge(furnace);
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(core, ArcFurnaceBlock.PART, ArcFurnaceBlock.Part.CORE);
            helper.assertBlockProperty(new BlockPos(1, 2, 1), ArcFurnaceBlock.PART, ArcFurnaceBlock.Part.HIDDEN);
            var tapped = furnace.tapped;
            boolean metal = false, slag = false;
            for (int slot = 0; slot < tapped.getSlots(); slot++) {
                metal |= tapped.getStackInSlot(slot).is(item("fundamentals:ferrochrome_ingot"));
                slag |= tapped.getStackInSlot(slot).is(item("tfmg:slag"));
            }
            helper.assertTrue(metal && slag, "the furnace taps ferrochrome and slag");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 140)
    public void aFurnaceWithoutPowerOrWholeShellMeltsNothing(GameTestHelper helper) {
        BlockPos core = furnace(helper);
        helper.setBlock(core.above(2), ArcFurnace.electrodes());
        helper.setBlock(new BlockPos(6, 1, 1), ArcFurnace.shell());
        ArcFurnaceBlockEntity furnace = helper.getBlockEntity(core);
        ferrochromeCharge(furnace);
        helper.runAfterDelay(130, () -> {
            helper.assertBlockProperty(new BlockPos(6, 1, 1), ArcFurnaceBlock.PART, ArcFurnaceBlock.Part.LOOSE);
            helper.assertBlockProperty(core, ArcFurnaceBlock.LIT, false);
            helper.assertTrue(furnace.tapped.getStackInSlot(0).isEmpty(), "no arc without the grid");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public void theFurnaceMeltsMetalsAndLeavesGlassToTheMixer(GameTestHelper helper) {
        var ids = ArcFurnaceBlockEntity.recipes(helper.getLevel()).stream().map(h -> h.id().getPath()).toList();
        for (String metal : new String[] {"ferrochrome", "stainless_steel", "superalloy", "neodymium_iron_boron", "titania_slag"}) {
            helper.assertTrue(ids.stream().anyMatch(id -> id.endsWith(metal)), "it melts " + metal + ": " + ids);
        }
        helper.assertFalse(ids.stream().anyMatch(id -> id.endsWith("borosilicate_glass") || id.endsWith("sodium_silicate")), "glass stays in the mixer");
        helper.assertTrue(ids.size() >= 30, "about 40 metal recipes: " + ids.size());
        helper.succeed();
    }
}
