package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class CoolingTowerScenes {

    private CoolingTowerScenes() {}

    public static void tower(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cooling_tower", CoolingTowerPonderText.HEADER);
        scene.configureBasePlate(0, 0, 31);
        scene.scaleSceneView(0.25f);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos controller = util.grid().at(15, 1, 30);
        String[] t = CoolingTowerPonderText.TEXTS;

        scene.world().showSection(util.select().position(controller), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(100).text(t[0]).pointAt(util.vector().centerOf(15, 20, 15)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(17, 2, 29, 17, 3, 29), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(17, 2, 29), 64);
        scene.overlay().showText(100).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(17, 3, 29), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(13, 1, 30, 14, 1, 30), Direction.EAST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(14, 1, 30), 64);
        scene.overlay().showText(80).text(t[2]).pointAt(util.vector().blockSurface(controller, Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.overlay().showText(110).text(t[3]).pointAt(util.vector().centerOf(15, 10, 15)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(17, 3, 29), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(100).text(t[5]).pointAt(util.vector().centerOf(15, 36, 15)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }
}
