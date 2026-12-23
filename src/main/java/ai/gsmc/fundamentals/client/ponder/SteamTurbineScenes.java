package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.fission.TurbineBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class SteamTurbineScenes {

    private SteamTurbineScenes() {}

    public static void turbine(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("steam_turbine", SteamTurbinePonderText.HEADER);
        scene.configureBasePlate(0, 0, 15);
        scene.scaleSceneView(0.6f);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos controller = util.grid().at(7, 4, 14);
        String[] t = SteamTurbinePonderText.TEXTS;

        scene.world().showSection(util.select().position(controller), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(100).text(t[0]).pointAt(util.vector().centerOf(7, 3, 8)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(7, 5, 1, 7, 6, 1), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(7, 5, 1), 64);
        scene.overlay().showText(90).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(7, 5, 1), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().modifyBlockEntityNBT(util.select().position(controller), TurbineBlockEntity.class, tag -> tag.putDouble("Output", 24e6));
        scene.overlay().showText(90).text(t[2]).pointAt(util.vector().blockSurface(controller, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110).text(t[3]).pointAt(util.vector().centerOf(7, 4, 8)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(2, 1, 6, 3, 1, 8), Direction.EAST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().fromTo(3, 1, 6, 3, 1, 8), 64);
        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(2, 1, 8), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(11, 1, 7, 12, 1, 7), Direction.WEST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(11, 1, 7), 64);
        scene.overlay().showText(90).text(t[5]).pointAt(util.vector().blockSurface(util.grid().at(12, 1, 7), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().setKineticSpeed(util.select().fromTo(3, 1, 6, 3, 1, 8), 0);
        scene.world().modifyBlockEntityNBT(util.select().position(controller), TurbineBlockEntity.class, tag -> tag.putDouble("Output", 0));
        scene.overlay().showText(110).text(t[6]).pointAt(util.vector().blockSurface(util.grid().at(4, 1, 7), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(90).text(t[7]).pointAt(util.vector().centerOf(9, 3, 10)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
