package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;

public final class MagnetomigrationCellScenes {

    private MagnetomigrationCellScenes() {}

    public static void line(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("magnetomigration_cell", MagnetomigrationCellPonderText.HEADER);
        scene.configureBasePlate(0, 0, 8);
        scene.showBasePlate();
        scene.idle(5);
        String[] t = MagnetomigrationCellPonderText.TEXTS;

        for (int x = 3; x <= 5; x++) {
            scene.world().showSection(util.select().position(x, 1, 3), Direction.DOWN);
            scene.idle(5);
        }
        scene.overlay().showText(120).text(t[0]).pointAt(util.vector().topOf(4, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.overlay().showText(90).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(4, 1, 3), Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(1, 1, 3, 2, 1, 3), Direction.EAST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(2, 1, 3), 64);
        scene.overlay().showText(100).text(t[2]).pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(120).text(t[3]).pointAt(util.vector().topOf(5, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.world().showSection(util.select().fromTo(5, 1, 4, 5, 1, 5), Direction.NORTH);
        scene.world().showSection(util.select().fromTo(5, 1, 1, 5, 1, 2), Direction.SOUTH);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(5, 1, 4), 64);
        scene.world().setKineticSpeed(util.select().position(5, 1, 2), 64);
        scene.overlay().showText(90).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(5, 1, 5), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110).text(t[5]).pointAt(util.vector().topOf(3, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(90).text(t[6]).pointAt(util.vector().topOf(4, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
