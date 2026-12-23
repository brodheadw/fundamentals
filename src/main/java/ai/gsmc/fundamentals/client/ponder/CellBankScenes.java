package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;

public final class CellBankScenes {

    private CellBankScenes() {}

    public static void banks(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cell_bank", CellBankPonderText.HEADER);
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = CellBankPonderText.TEXTS;

        for (int x = 1; x <= 7; x += 2) {
            scene.world().showSection(util.select().position(x, 1, 1), Direction.DOWN);
            scene.idle(5);
        }
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().topOf(3, 1, 1)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(3, 1, 3, 4, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(3, 2, 3, 4, 2, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(120).text(t[1]).pointAt(util.vector().topOf(4, 2, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.world().showSection(util.select().position(5, 1, 4), Direction.WEST);
        scene.idle(10);
        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().topOf(5, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(150).text(t[3]).pointAt(util.vector().topOf(7, 1, 1)).placeNearTarget().attachKeyFrame();
        scene.idle(160);

        scene.world().showSection(util.select().position(2, 1, 3), Direction.EAST);
        scene.world().showSection(util.select().position(3, 1, 5), Direction.NORTH);
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(2, 1, 3));
        scene.effects().indicateRedstone(util.grid().at(2, 1, 3));
        scene.overlay().showText(90).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(2, 1, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(90).text(t[5]).pointAt(util.vector().topOf(4, 2, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110).text(t[6]).pointAt(util.vector().blockSurface(util.grid().at(5, 1, 1), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.markAsFinished();
    }
}
