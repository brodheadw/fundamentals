package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class WeatherScenes {

    private WeatherScenes() {}

    public static void weather(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("weather", WeatherPonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = WeatherPonderText.TEXTS;
        BlockPos wheel = util.grid().at(2, 2, 2), fortin = util.grid().at(1, 1, 4);

        scene.world().showSection(util.select().fromTo(1, 1, 1, 5, 2, 1), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(wheel), Direction.NORTH);
        scene.world().showSection(util.select().position(fortin), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().blockSurface(wheel, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showControls(util.vector().blockSurface(wheel, Direction.SOUTH), Pointing.DOWN, 40).rightClick();
        scene.overlay().showText(140).text(t[1]).pointAt(util.vector().blockSurface(wheel, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(150);

        scene.overlay().showText(80).text(t[2]).pointAt(util.vector().topOf(fortin)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(util.select().position(2, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80).text(t[3]).pointAt(util.vector().topOf(2, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(4, 1, 4, 5, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().topOf(4, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        BlockPos hygrometer = util.grid().at(4, 2, 2);
        scene.world().showSection(util.select().position(hygrometer), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(110).text(t[5]).pointAt(util.vector().blockSurface(hygrometer, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().position(5, 1, 6), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(130).text(t[6]).pointAt(util.vector().topOf(5, 1, 6)).placeNearTarget().attachKeyFrame();
        scene.idle(140);

        scene.world().showSection(util.select().position(1, 1, 6), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).text(t[7]).pointAt(util.vector().topOf(1, 1, 6)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
