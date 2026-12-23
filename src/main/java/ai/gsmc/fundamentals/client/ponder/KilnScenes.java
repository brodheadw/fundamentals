package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.kiln.Kiln;
import ai.gsmc.fundamentals.kiln.KilnDrumBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class KilnScenes {

    private KilnScenes() {}

    public static void kiln(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("kiln", KilnPonderText.HEADER);
        scene.configureBasePlate(0, 0, 10);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = KilnPonderText.TEXTS;
        BlockPos feed = util.grid().at(6, 2, 3);
        BlockPos hot = util.grid().at(3, 2, 3);

        scene.world().showSection(util.select().fromTo(3, 2, 3, 6, 2, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(100).text(t[0]).pointAt(util.vector().topOf(5, 2, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().position(4, 1, 3), Direction.UP);
        scene.world().showSection(util.select().position(6, 1, 3), Direction.UP);
        scene.idle(5);
        scene.overlay().showText(90).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(4, 1, 3), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(7, 2, 3, 8, 2, 3), Direction.WEST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().fromTo(3, 2, 3, 8, 2, 3), 32);
        scene.overlay().showText(90).text(t[2]).pointAt(util.vector().blockSurface(util.grid().at(7, 2, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        BlockPos geared = util.grid().at(5, 2, 3);
        scene.overlay().showControls(util.vector().blockSurface(geared, Direction.NORTH), Pointing.DOWN, 40).rightClick()
                .withItem(new ItemStack(Kiln.girthGear()));
        scene.idle(45);
        scene.world().modifyBlock(geared, s -> s.setValue(KilnDrumBlock.GEARED, true), false);
        scene.idle(10);
        scene.world().showSection(util.select().position(5, 3, 4), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(5, 3, 4), -64);
        scene.overlay().showText(150).text(t[3]).pointAt(util.vector().blockSurface(util.grid().at(5, 3, 4), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(160);

        scene.world().showSection(util.select().position(3, 1, 3), Direction.UP);
        scene.idle(5);
        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showControls(util.vector().blockSurface(feed, Direction.NORTH), Pointing.DOWN, 40).rightClick()
                .withItem(new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("bastnasite_concentrate"))));
        scene.idle(45);
        scene.world().showSection(util.select().position(6, 3, 3), Direction.DOWN);
        scene.idle(5);
        scene.overlay().showText(100).text(t[5]).pointAt(util.vector().topOf(6, 3, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(120).text(t[6]).pointAt(util.vector().topOf(4, 2, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.world().showSection(util.select().fromTo(2, 1, 3, 2, 2, 3), Direction.EAST);
        scene.idle(5);
        scene.overlay().showText(100).text(t[7]).pointAt(util.vector().blockSurface(util.grid().at(2, 2, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(90).text(t[8]).pointAt(util.vector().topOf(hot)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
