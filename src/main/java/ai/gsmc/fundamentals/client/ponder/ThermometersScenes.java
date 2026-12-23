package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class ThermometersScenes {

    private ThermometersScenes() {}

    public static void thermometers(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("thermometers", ThermometersPonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = ThermometersPonderText.TEXTS;
        BlockPos spirit = util.grid().at(1, 1, 3), mercury = util.grid().at(2, 1, 3), typeS = util.grid().at(5, 1, 3);

        scene.world().showSection(util.select().fromTo(1, 1, 2, 5, 1, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(spirit), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(90).text(t[0]).pointAt(util.vector().blockSurface(spirit, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(2, 1, 3, 5, 1, 3), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(130).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(4, 1, 3), Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(140);

        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().blockSurface(mercury, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(30);
        scene.world().destroyBlock(mercury);
        scene.idle(90);
        scene.world().restoreBlocks(util.select().position(mercury));
        scene.idle(10);

        scene.world().showSection(util.select().position(5, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80).text(t[3]).pointAt(util.vector().topOf(5, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.overlay().showText(80).text(t[4]).pointAt(util.vector().blockSurface(typeS, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }
}
