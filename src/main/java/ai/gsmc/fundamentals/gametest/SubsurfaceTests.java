package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.heat.ThermometerBlock;
import ai.gsmc.fundamentals.registry.OreBlock;
import ai.gsmc.fundamentals.survey.Disturbances;
import ai.gsmc.fundamentals.survey.Ground;
import ai.gsmc.fundamentals.survey.GroundRadarItem;
import ai.gsmc.fundamentals.survey.HolotableBlockEntity;
import ai.gsmc.fundamentals.survey.MuonTelescopeBlockEntity;
import ai.gsmc.fundamentals.survey.SeismographBlockEntity;
import ai.gsmc.fundamentals.survey.StrikePlateBlock;
import ai.gsmc.fundamentals.survey.Survey;
import ai.gsmc.fundamentals.survey.SurveyRecord;
import ai.gsmc.fundamentals.survey.SurveyRecordItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class SubsurfaceTests {

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) helper.setBlock(pos, state);
    }

    @GameTest(template = "empty", batch = "ground_radar")
    public void theRadarFindsACaveThroughStoneAndNotThroughWetGround(GameTestHelper helper) {
        var level = helper.getLevel();
        fill(helper, new BlockPos(1, 2, 1), new BlockPos(12, 2, 1), Blocks.STONE.defaultBlockState());
        helper.setBlock(new BlockPos(7, 2, 1), Blocks.AIR);
        Vec3 face = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(1, 2, 1))).add(0, 0.5, 0.5);
        Vec3 east = new Vec3(1, 0, 0);
        GroundRadarItem.Scan dry = GroundRadarItem.scan(level, face, east, GroundRadarItem.Band.LOW);
        helper.assertTrue(dry.found() && dry.kind().equals("void") && Math.abs(dry.distance() - 6) < 0.3,
                "six blocks of dry stone to the cave: " + dry);
        helper.assertTrue(dry.uncertainty() > 0.3 && dry.uncertainty() < 1.5, "known to a tenth: " + dry.uncertainty());
        GroundRadarItem.Scan fine = GroundRadarItem.scan(level, face, east, GroundRadarItem.Band.HIGH);
        helper.assertTrue(fine.found() && fine.reach() < dry.reach(), "the high band finds it too but reaches less: " + fine + " vs " + dry);
        GroundRadarItem.Scan stud = GroundRadarItem.scan(level, face, east, GroundRadarItem.Band.STUD);
        helper.assertTrue(!stud.found() || stud.distance() <= 2, "a stud finder feels only a block or two in: " + stud);

        // the same stone with water standing on it is water-saturated
        fill(helper, new BlockPos(1, 3, 1), new BlockPos(6, 3, 1), Blocks.WATER.defaultBlockState());
        GroundRadarItem.Scan wet = GroundRadarItem.scan(level, face, east, GroundRadarItem.Band.LOW);
        helper.assertTrue(!wet.found() && wet.reach() < 6, "wet stone eats the pulse before the cave: " + wet);
        fill(helper, new BlockPos(1, 3, 1), new BlockPos(6, 3, 1), Blocks.AIR.defaultBlockState());
        fill(helper, new BlockPos(1, 2, 1), new BlockPos(6, 2, 1), Blocks.MUD.defaultBlockState());
        GroundRadarItem.Scan clay = GroundRadarItem.scan(level, face, east, GroundRadarItem.Band.LOW);
        helper.assertTrue(!clay.found() && clay.reach() < 1, "a metre of wet clay stops it: " + clay);
        helper.assertTrue(GroundRadarItem.reach(GroundRadarItem.dryMedium(Blocks.STONE.defaultBlockState()), GroundRadarItem.Band.LOW)
                        > 4 * GroundRadarItem.reach(new GroundRadarItem.Medium(80, 0.03, false), GroundRadarItem.Band.LOW),
                "it goes far further through rock than through water");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "muon", timeoutTicks = 200)
    public void theMuonTelescopeSeesAVoidOverheadAsLessMass(GameTestHelper helper) {
        var level = helper.getLevel();
        fill(helper, new BlockPos(0, 4, 0), new BlockPos(16, 11, 16), Blocks.STONE.defaultBlockState());
        fill(helper, new BlockPos(7, 5, 7), new BlockPos(9, 7, 9), Blocks.AIR.defaultBlockState());
        BlockPos at = new BlockPos(8, 1, 8);
        helper.setBlock(at, Survey.muonTelescope().defaultBlockState().setValue(ThermometerBlock.FACING, Direction.UP));
        MuonTelescopeBlockEntity telescope = helper.getBlockEntity(at);
        telescope.expose(level, 60);
        double early = telescope.error(8, 8);
        telescope.expose(level, 3600);
        double centre = (telescope.transmission(7, 7) + telescope.transmission(8, 8) + telescope.transmission(7, 8) + telescope.transmission(8, 7)) / 4;
        double edge = (telescope.transmission(0, 8) + telescope.transmission(15, 8) + telescope.transmission(8, 0) + telescope.transmission(8, 15)) / 4;
        helper.assertTrue(centre > 1.3 && centre > edge + 0.25, "more muons come through the void overhead: " + centre + " against " + edge);
        helper.assertTrue(Math.abs(edge - 1) < 0.15, "plain rock reads as rock: " + edge);
        helper.assertTrue(telescope.error(8, 8) < early / 5, "an hour's exposure is sharper than a minute's: " + early + " to " + telescope.error(8, 8));
        SurveyRecord record = telescope.record();
        helper.assertTrue(record.kind(8, 0, 8) == Ground.VOID && record.kind(8, 0, 0) == Ground.ROCK,
                "the record shows the void overhead and rock at the edge: " + record.kind(8, 0, 8) + ", " + record.kind(8, 0, 0));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "seismic", timeoutTicks = 200)
    public void aSeismicShotMapsTheCaveTheOilAndTheOre(GameTestHelper helper) {
        var level = helper.getLevel();
        fill(helper, new BlockPos(0, 1, 0), new BlockPos(15, 12, 15), Blocks.STONE.defaultBlockState());
        fill(helper, new BlockPos(2, 6, 2), new BlockPos(5, 9, 5), Blocks.AIR.defaultBlockState());
        Block oil = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tfmg:crude_oil"));
        fill(helper, new BlockPos(10, 6, 2), new BlockPos(13, 9, 5), oil.defaultBlockState());
        fill(helper, new BlockPos(2, 6, 10), new BlockPos(5, 9, 13),
                BuiltInRegistries.BLOCK.get(Fundamentals.id("magnetite_ore")).defaultBlockState().setValue(OreBlock.GRADE, OreBlock.Grade.CORE));
        for (int x = 1; x <= 13; x += 3) for (int z = 1; z <= 13; z += 3) helper.setBlock(new BlockPos(x, 13, z), Survey.geophone());
        BlockPos at = new BlockPos(15, 13, 15);
        helper.setBlock(at, Survey.seismograph().defaultBlockState().setValue(ThermometerBlock.FACING, Direction.NORTH));
        SeismographBlockEntity recorder = helper.getBlockEntity(at);
        helper.assertTrue(recorder.shoot(level, helper.absolutePos(new BlockPos(7, 13, 0)), 4), "the spread hears the shot");
        SurveyRecord record = recorder.record();
        helper.assertTrue(record.cell() == 3, "a cell to each three-block geophone interval: " + record.cell());
        int bottom = helper.absolutePos(new BlockPos(0, 12, 0)).getY() - level.getMinBuildHeight() + 1;
        helper.assertTrue(recorder.depth() == Math.min(Math.min(40 * Math.cbrt(4), 2 * Math.hypot(12, 12)), bottom),
                "as deep as the charge, twice the spread or bedrock allow: " + recorder.depth());
        byte cave = record.kindAt(helper.absolutePos(new BlockPos(4, 8, 4))), pocket = record.kindAt(helper.absolutePos(new BlockPos(11, 8, 4))),
                body = record.kindAt(helper.absolutePos(new BlockPos(4, 8, 11))), rock = record.kindAt(helper.absolutePos(new BlockPos(8, 5, 8)));
        helper.assertTrue(cave == Ground.VOID && pocket == Ground.OIL && body == Ground.ORE && rock == Ground.ROCK,
                "the cave, the oil and the ore in the rock: " + cave + " " + pocket + " " + body + " " + rock);
        helper.assertTrue(recorder.traces().length == 25 && recorder.signal() == 15, "a trace a geophone, and the comparator sees a section");
        ItemStack paper = new ItemStack(net.minecraft.world.item.Items.PAPER);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        SurveyRecordItem.print(record, paper, level, player);
        helper.assertTrue(paper.isEmpty() && player.getInventory().contains(stack -> record.equals(stack.get(SurveyRecord.COMPONENT))),
                "paper prints the section as a record");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "survey")
    public void theHolotableScalesToItsFootprintAndTakesARecord(GameTestHelper helper) {
        var level = helper.getLevel();
        fill(helper, new BlockPos(1, 1, 1), new BlockPos(3, 1, 2), Survey.holotable().defaultBlockState());
        HolotableBlockEntity.Footprint small = HolotableBlockEntity.footprint(level, helper.absolutePos(new BlockPos(2, 1, 2)));
        helper.assertTrue(small != null && small.w() == 3 && small.d() == 2 && small.corner().equals(helper.absolutePos(new BlockPos(1, 1, 1))),
                "three by two tiles make one table: " + small);
        SurveyRecord record = new SurveyRecord(level.dimension(), BlockPos.ZERO, 16, 8, 16, 2, SurveyRecord.SEISMIC, new byte[16 * 8 * 16]);
        record.cells()[record.index(3, 3, 3)] = SurveyRecord.pack(Ground.OIL, 3, 0);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, SurveyRecordItem.of(record));
        BlockPos clicked = helper.absolutePos(new BlockPos(3, 1, 2));
        level.getBlockState(clicked).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false));
        HolotableBlockEntity corner = helper.getBlockEntity(new BlockPos(1, 1, 1));
        helper.assertTrue(record.equals(corner.record()) && player.getMainHandItem().isEmpty(), "the table's corner holds the record set on it");
        corner.stepCut();
        corner.stepTurn();
        helper.assertTrue(corner.cut() == 1 && corner.turn() == 1, "the cut steps in and the hologram turns");

        double three = HolotableBlockEntity.scale(record, small.w(), small.d());
        fill(helper, new BlockPos(1, 1, 1), new BlockPos(5, 1, 5), Survey.holotable().defaultBlockState());
        HolotableBlockEntity.Footprint big = HolotableBlockEntity.footprint(level, helper.absolutePos(new BlockPos(1, 1, 1)));
        double five = HolotableBlockEntity.scale(record, big.w(), big.d());
        helper.assertTrue(big.w() == 5 && big.d() == 5 && Math.abs(five / three - 2.5) < 1e-9,
                "five tiles a side show it two and a half times as large as two: " + three + ", " + five);
        helper.assertTrue(five * 32 * Math.sqrt(2) <= 5 && five * 16 <= 1.5 * 5, "and it fits the table as it turns");
        helper.setBlock(new BlockPos(5, 1, 5), Blocks.AIR);
        helper.assertTrue(HolotableBlockEntity.footprint(level, helper.absolutePos(new BlockPos(1, 1, 1))) == null, "a table with a corner missing is no rectangle");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void aHammerOnTheStrikePlateIsAShallowShot(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos plate = helper.absolutePos(new BlockPos(1, 1, 1));
        StrikePlateBlock.strike(level, plate);
        var shots = Disturbances.since(level, Disturbances.Kind.QUAKE, 1).stream().filter(e -> e.pos().equals(plate)).toList();
        helper.assertTrue(shots.size() == 1, "the blow is logged as a shot");
        double kg = Disturbances.tonnes(shots.get(0).size()) * 1000;
        helper.assertTrue(Math.abs(kg - 0.1) < 0.001 && SeismographBlockEntity.DEPTH_PER_KG * Math.cbrt(kg) < 20,
                "a tenth of a kilogram, imaging under twenty blocks: " + kg);
        helper.succeed();
    }

    /** Every survey item can be made (the record is printed by the seismograph, not crafted). */
    @GameTest(template = "empty")
    public void everySurveyItemHasARecipe(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager().getRecipes();
        var access = helper.getLevel().registryAccess();
        for (var item : Survey.items()) {
            if (item instanceof SurveyRecordItem) continue;
            boolean made = recipes.stream().anyMatch(holder -> holder.value().getResultItem(access).is(item)
                    || holder.value() instanceof com.simibubi.create.content.processing.recipe.ProcessingRecipe<?, ?> processing
                    && processing.getRollableResults().stream().anyMatch(r -> r.getStack().is(item)));
            helper.assertTrue(made, item + " has no recipe");
        }
        helper.succeed();
    }
}
