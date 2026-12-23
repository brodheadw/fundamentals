package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.worldgen.DepositFeature;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class MineralTests {

    private static Optional<Recipe<?>> recipe(GameTestHelper helper, String id) {
        return helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).map(holder -> holder.value());
    }

    private static ProcessingRecipe<?, ?> processing(GameTestHelper helper, String id) {
        return (ProcessingRecipe<?, ?>) recipe(helper, id).orElseThrow(() -> new AssertionError("no recipe " + id));
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    private static Fluid fluid(String id) {
        return BuiltInRegistries.FLUID.get(ResourceLocation.parse(id));
    }

    private static boolean takes(Recipe<?> recipe, String item) {
        return recipe.getIngredients().stream().anyMatch(i -> i.test(stack(item)));
    }

    private static boolean takesFluid(ProcessingRecipe<?, ?> recipe, String id) {
        return recipe.getFluidIngredients().stream().anyMatch(i -> i.test(new FluidStack(fluid(id), 1000)));
    }

    private static boolean gives(ProcessingRecipe<?, ?> recipe, String item) {
        return recipe.getRollableResults().stream().anyMatch(r -> r.getStack().is(stack(item).getItem()));
    }

    private static void step(GameTestHelper helper, String id, String from, String to) {
        var recipe = processing(helper, id);
        helper.assertTrue(takes(recipe, from) && gives(recipe, to), id + " should take " + from + " to " + to);
    }

    private record Case(String deposit, String mineral, ResourceKey<Biome> biome) {}

    private static final List<Case> DEPOSITS = List.of(
            new Case("graphite_schist", "graphite", Biomes.PLAINS),
            new Case("antimony_vein", "stibnite", Biomes.JAGGED_PEAKS),
            new Case("gold_quartz_vein", "native_gold", Biomes.JAGGED_PEAKS),
            new Case("carbonatite_plug", "pyrochlore", Biomes.BADLANDS),
            new Case("spodumene_pegmatite", "columbite", Biomes.BADLANDS),
            new Case("spodumene_pegmatite", "lepidolite", Biomes.BADLANDS),
            new Case("alaskite_body", "garnet", Biomes.JAGGED_PEAKS),
            new Case("evaporite_bed", "sylvite", Biomes.DESERT));

    private static boolean generates(ServerLevel level, ResourceKey<Biome> biome, String feature) {
        ResourceKey<PlacedFeature> placed = ResourceKey.create(Registries.PLACED_FEATURE, Fundamentals.id(feature));
        return level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getGenerationSettings().features()
                .stream().anyMatch(step -> step.stream().anyMatch(f -> f.is(placed)));
    }

    @GameTest(template = "empty")
    public void goldComesFromNativeGoldNotFromVanillaGoldOre(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String id : new String[] {"ore_gold", "ore_gold_lower", "ore_gold_extra"}) {
            ResourceKey<PlacedFeature> vanilla = ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.withDefaultNamespace(id));
            for (ResourceKey<Biome> biome : List.of(Biomes.PLAINS, Biomes.BADLANDS)) {
                helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getGenerationSettings().features()
                        .stream().noneMatch(step -> step.stream().anyMatch(f -> f.is(vanilla))), biome.location() + " should no longer place " + id);
            }
        }
        helper.assertTrue(generates(level, Biomes.RIVER, "placer_native_gold"), "rivers should still carry native gold placers");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void copperComesFromItsOresNotFromVanillaCopperOre(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResourceKey<PlacedFeature> vanilla = ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.withDefaultNamespace("ore_copper"));
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).getGenerationSettings().features()
                .stream().noneMatch(step -> step.stream().anyMatch(f -> f.is(vanilla))), "plains should no longer place vanilla copper ore");
        helper.assertTrue(generates(level, Biomes.DESERT, "oxide_cap"), "deserts should still carry copper oxide caps");
        helper.assertTrue(recipe(helper, "fundamentals:bloomery/copper_from_tenorite").isPresent(), "tenorite should smelt to copper in the bloomery");
        helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(Fundamentals.id("tenorite_ore")) && BuiltInRegistries.BLOCK.containsKey(Fundamentals.id("native_copper_ore")),
                "tenorite and native copper should be ores of their own");
        // a sulfide roasting gives off sulfur dioxide, so none roasts in the open
        for (String open : new String[] {"copper_calcine_from_bornite_campfire_cooking", "copper_calcine_from_chalcocite_smoking",
                "roasted_cobaltite_smoking", "nickel_oxide_campfire_cooking", "antimony_oxide_smoking", "bismuth_oxide_campfire_cooking"}) {
            helper.assertTrue(recipe(helper, "fundamentals:roasting/" + open).isEmpty(), open + " should roast only in a basin that catches its gas");
        }
        helper.assertTrue(recipe(helper, "fundamentals:roaster/copper_calcine_from_bornite").isPresent(), "bornite should roast in the fluid-bed roaster");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public void eachNewMineralFormsInItsDeposit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(new BlockPos(1, 8, 1));
        Iterable<BlockPos> box = BlockPos.betweenClosed(centre.offset(-7, -6, -7), centre.offset(7, 6, 7));
        for (Case each : DEPOSITS) {
            helper.assertTrue(generates(level, each.biome(), each.deposit()), each.deposit() + " should generate in " + each.biome().location());
            DepositFeature.Config shipped = (DepositFeature.Config) level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                    .get(Fundamentals.id(each.deposit())).config();
            DepositFeature.Config small = new DepositFeature.Config(shipped.shape(), shipped.host(), shipped.ores(), new DepositFeature.Range(6, 6),
                    shipped.thickness(), shipped.height().equals(DepositFeature.Range.NONE) ? shipped.height() : new DepositFeature.Range(10, 10),
                    shipped.replaceable());
            Block ore = BuiltInRegistries.BLOCK.get(Fundamentals.id(each.mineral() + "_ore"));
            int found = 0;
            for (int attempt = 0; attempt < 27 && found == 0; attempt++) {
                box.forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
                // The body's noise is seeded by where it stands, so each attempt stands a little elsewhere.
                BlockPos at = centre.offset(attempt % 3 - 1, attempt / 3 % 3 - 1, attempt / 9 % 3 - 1);
                DepositFeature.INSTANCE.place(small, level, level.getChunkSource().getGenerator(), level.getRandom(), at);
                for (BlockPos pos : box) {
                    found += level.getBlockState(pos).is(ore) ? 1 : 0;
                }
            }
            box.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            helper.assertTrue(found > 0, each.deposit() + " placed in stone should carry " + each.mineral());
        }
        helper.assertTrue(generates(level, Biomes.RIVER, "placer_native_gold") && generates(level, Biomes.BEACH, "placer_native_gold"),
                "gold should wash into river and beach sand");
        helper.assertTrue(generates(level, Biomes.BASALT_DELTAS, "fumarole_sulfur") && !generates(level, Biomes.PLAINS, "fumarole_sulfur"),
                "native sulfur should crust the basalt deltas and nowhere in the overworld");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void vanillaGoldAndIronOreMineAsOurMinerals(GameTestHelper helper) {
        Map<Block, String> minerals = Map.of(Blocks.GOLD_ORE, "minecraft:raw_gold", Blocks.DEEPSLATE_GOLD_ORE, "minecraft:raw_gold",
                Blocks.IRON_ORE, "fundamentals:raw_hematite", Blocks.DEEPSLATE_IRON_ORE, "fundamentals:raw_magnetite");
        minerals.forEach((block, raw) -> {
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(BlockPos.ZERO), null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(stack(raw).getItem()), block + " dropped " + drops);
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void nativeGoldRunsToGold(GameTestHelper helper) {
        step(helper, "fundamentals:uses/gold_from_panning", "minecraft:raw_gold", "fundamentals:electrum_nugget");
        step(helper, "fundamentals:uses/gold_amalgam", "minecraft:raw_gold", "fundamentals:gold_amalgam");
        helper.assertTrue(takes(processing(helper, "fundamentals:uses/gold_amalgam"), "fundamentals:mercury"), "amalgamation takes mercury");
        step(helper, "fundamentals:uses/electrum_from_amalgam", "fundamentals:gold_amalgam", "fundamentals:electrum_ingot");
        for (var type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
            for (String feed : new String[] {"minecraft:raw_gold", "create:crushed_raw_gold"}) {
                ItemStack melted = helper.getLevel().getRecipeManager().getRecipeFor(type, new SingleRecipeInput(stack(feed)), helper.getLevel())
                        .map(holder -> holder.value().getResultItem(helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
                helper.assertTrue(melted.is(stack("fundamentals:electrum_ingot").getItem()), feed + " should melt to electrum, not gold, got " + melted);
            }
        }
        var miller = processing(helper, "fundamentals:uses/gold_from_electrum");
        helper.assertTrue(takes(miller, "fundamentals:electrum_ingot") && takesFluid(miller, "fundamentals:chlorine") && gives(miller, "minecraft:gold_nugget")
                && gives(miller, "fundamentals:silver_nugget"), "chlorine should part electrum to gold and silver");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void crushingLiberatesAndDoesNotMultiply(GameTestHelper helper) {
        for (String ore : new String[] {"deepslate_iron_ore", "zinc_ore", "aluminum_ore"}) {
            double crushed = processing(helper, "create:crushing/" + ore).getRollableResults().stream()
                    .filter(r -> BuiltInRegistries.ITEM.getKey(r.getStack().getItem()).getPath().startsWith("crushed_raw_"))
                    .mapToDouble(r -> r.getStack().getCount() * r.getChance()).sum();
            helper.assertTrue(crushed == 1, ore + " should crush to one crushed ore, got " + crushed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void spodumeneIsMinedAsRockAndCrushed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block ore = BuiltInRegistries.BLOCK.get(Fundamentals.id("spodumene_ore"));
        var core = ore.defaultBlockState().setValue(ai.gsmc.fundamentals.registry.OreBlock.GRADE, ai.gsmc.fundamentals.registry.OreBlock.Grade.CORE);
        List<ItemStack> drops = Block.getDrops(core, level, helper.absolutePos(BlockPos.ZERO), null, null, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(drops.stream().noneMatch(d -> d.is(BuiltInRegistries.ITEM.get(Fundamentals.id("raw_spodumene")))), "no one picks spodumene out by hand");
        int lumps = drops.stream().filter(d -> d.is(BuiltInRegistries.ITEM.get(Fundamentals.id("spodumene_pegmatite")))).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(lumps >= 2 && lumps <= 3, "core ore should break into two or three lumps of pegmatite, got " + lumps);
        ProcessingRecipe<?, ?> crushing = processing(helper, "fundamentals:crushing/spodumene_pegmatite");
        for (String freed : new String[] {"fundamentals:raw_spodumene", "fundamentals:plagioclase_feldspar", "minecraft:quartz", "fundamentals:muscovite"}) {
            helper.assertTrue(gives(crushing, freed), "crushed pegmatite should free " + freed);
        }
        helper.assertTrue(gives(processing(helper, "fundamentals:milling/spodumene_pegmatite"), "fundamentals:raw_spodumene"), "a millstone should grind it too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void graphiteRunsToAnElectrode(GameTestHelper helper) {
        helper.assertTrue(recipe(helper, "fundamentals:flotation/graphite_concentrate").isPresent(), "graphite should float to concentrate");
        step(helper, "fundamentals:uses/graphite", "fundamentals:graphite_concentrate", "fundamentals:graphite");
        step(helper, "fundamentals:uses/wolframite_concentrate", "fundamentals:raw_wolframite", "fundamentals:wolframite_concentrate");
        helper.assertTrue(takes(processing(helper, "fundamentals:uses/sodium_tungstate_liquor_from_soda_ash"), "fundamentals:wolframite_concentrate"),
                "the soda ash digest takes concentrate, not raw ore");
        step(helper, "fundamentals:platinum/nickel_matte", "fundamentals:roasted_pentlandite", "fundamentals:nickel_matte_dust");
        helper.assertTrue(recipe(helper, "fundamentals:bloomery/nickel_matte_from_pentlandite").isEmpty(), "a bloomery never made nickel matte");
        step(helper, "fundamentals:uses/graphite_thermal", "fundamentals:graphite_concentrate", "fundamentals:graphite");
        step(helper, "fundamentals:uses/graphite_acheson", "tfmg:coal_coke", "fundamentals:graphite");
        step(helper, "fundamentals:uses/graphite_electrode", "fundamentals:graphite", "tfmg:graphite_electrode");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void stibniteRunsToTheBatteryGrid(GameTestHelper helper) {
        helper.assertTrue(takes(recipe(helper, "fundamentals:uses/antimony_oxide_from_stibnite_with_sulfur_dioxide").orElseThrow(), "fundamentals:raw_stibnite"),
                "stibnite should roast to the oxide");
        step(helper, "fundamentals:uses/antimony_ingot", "fundamentals:antimony_oxide", "fundamentals:antimony_ingot");
        step(helper, "fundamentals:uses/antimonial_lead", "fundamentals:antimony_nugget", "fundamentals:antimonial_lead_ingot");
        helper.assertTrue(takes(recipe(helper, "fundamentals:uses/lead_grid").orElseThrow(), "fundamentals:antimonial_lead_plate"),
                "the lead-acid cell's grids should be antimonial lead");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void niobiumAndTantalumReachTheirMetals(GameTestHelper helper) {
        step(helper, "fundamentals:uses/ferroniobium_from_pyrochlore_concentrate", "fundamentals:pyrochlore_concentrate", "fundamentals:ferroniobium_ingot");
        step(helper, "fundamentals:uses/hsla_steel", "fundamentals:ferroniobium_nugget", "fundamentals:hsla_steel_ingot");
        var digest = processing(helper, "fundamentals:uses/potassium_fluorotantalate");
        helper.assertTrue(takes(digest, "fundamentals:columbite_dust") && takes(digest, "fundamentals:potash") && gives(digest, "fundamentals:potassium_fluorotantalate")
                && gives(digest, "fundamentals:niobium_oxide"), "columbite should digest to K2TaF7 and niobium oxide");
        step(helper, "fundamentals:uses/niobium_oxide_from_euxenite", "fundamentals:euxenite_dust", "fundamentals:niobium_oxide");
        step(helper, "fundamentals:uses/ferroniobium_from_niobium_oxide", "fundamentals:niobium_oxide", "fundamentals:ferroniobium_ingot");
        step(helper, "fundamentals:uses/sodium_ingot", "fundamentals:salt", "fundamentals:sodium_ingot");
        var reduction = processing(helper, "fundamentals:uses/tantalum_ingot");
        helper.assertTrue(takes(reduction, "fundamentals:sodium_ingot") && gives(reduction, "fundamentals:tantalum_ingot"), "sodium should reduce K2TaF7 to tantalum");
        helper.assertTrue(recipe(helper, "fundamentals:uses/tantalum_capacitor").isPresent(), "tantalum should make capacitors");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void sylviteRunsToPotash(GameTestHelper helper) {
        step(helper, "fundamentals:uses/potash", "fundamentals:raw_sylvite", "fundamentals:potash");
        helper.assertTrue(stack("fundamentals:potash").is(net.minecraft.tags.TagKey.create(Registries.ITEM, ResourceLocation.parse("c:dusts/potassium_chloride"))),
                "potash should be #c:dusts/potassium_chloride");
        helper.assertTrue(takes(processing(helper, "fundamentals:lithium/lithium_ingot"), "fundamentals:potash"), "lithium is electrolysed from LiCl-KCl");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void lepidoliteGivesLithiumPotashRubidiumAndCaesium(GameTestHelper helper) {
        step(helper, "fundamentals:crushing/lepidolite_ore", "fundamentals:lepidolite_ore", "fundamentals:raw_lepidolite");
        var leach = processing(helper, "fundamentals:lithium/lepidolite_leach_liquor");
        helper.assertTrue(takes(leach, "fundamentals:raw_lepidolite") && takesFluid(leach, "tfmg:sulfuric_acid") && gives(leach, "fundamentals:leached_silica")
                && leach.getFluidResults().stream().anyMatch(f -> f.is(fluid("fundamentals:hydrofluoric_acid"))),
                "lepidolite should leach uncalcined in sulfuric acid, leaving silica and giving off HF");
        var cooled = processing(helper, "fundamentals:lithium/lithium_sulfate_liquor_from_lepidolite");
        helper.assertTrue(takesFluid(cooled, "fundamentals:lepidolite_leach_liquor") && gives(cooled, "fundamentals:mixed_alum")
                && cooled.getFluidResults().stream().anyMatch(f -> f.is(fluid("fundamentals:lithium_sulfate_liquor"))),
                "the cooled leach should drop its alum and keep the lithium");
        var alums = processing(helper, "fundamentals:uses/alkali_alums");
        for (String alum : new String[] {"potassium", "rubidium", "caesium"}) {
            helper.assertTrue(gives(alums, "fundamentals:" + alum + "_alum"), "the mixed alum should part into " + alum + " alum");
        }
        step(helper, "fundamentals:uses/potassium_sulfate", "fundamentals:potassium_alum", "fundamentals:potassium_sulfate");
        helper.assertTrue(takes(processing(helper, "fundamentals:uses/npk_fertiliser"), "fundamentals:potassium_sulfate"), "potassium sulfate is a potash fertiliser");
        for (String metal : new String[] {"rubidium", "caesium"}) {
            step(helper, "fundamentals:uses/" + metal + "_chloride", "fundamentals:" + metal + "_alum", "fundamentals:" + metal + "_chloride");
            var reduction = processing(helper, "fundamentals:uses/" + metal + "_ampoule");
            helper.assertTrue(takes(reduction, "fundamentals:calcium_ingot") && gives(reduction, "fundamentals:" + metal + "_ampoule")
                    && gives(reduction, "fundamentals:calcium_chloride"), metal + " should be won from its chloride by calcium, the chloride returned");
            helper.assertTrue(stack("fundamentals:" + metal + "_ampoule").is(net.minecraft.tags.TagKey.create(Registries.ITEM, Fundamentals.id("photocathode_alkalis"))),
                    metal + " should make a photocathode");
        }
        step(helper, "fundamentals:uses/sodium_silicate_from_leached_silica", "fundamentals:leached_silica", "fundamentals:sodium_silicate");
        helper.assertTrue(recipe(helper, "fundamentals:survey/photomultiplier_tube_alkali_antimonide").isPresent(), "an alkali antimonide photocathode makes photomultipliers");
        helper.succeed();
    }
}
