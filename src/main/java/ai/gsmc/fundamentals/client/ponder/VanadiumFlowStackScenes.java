package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;

public final class VanadiumFlowStackScenes {

    private VanadiumFlowStackScenes() {}

    public static void battery(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("vanadium_flow_stack", VanadiumFlowStackPonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = VanadiumFlowStackPonderText.TEXTS;

        for (int x = 2; x <= 4; x++) {
            scene.world().showSection(util.select().position(x, 1, 2), Direction.DOWN);
            scene.idle(5);
        }
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(100).text(t[1]).pointAt(util.vector().topOf(4, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().position(1, 1, 2), Direction.EAST);
        scene.world().showSection(util.select().position(5, 1, 2), Direction.WEST);
        scene.idle(10);
        scene.overlay().showText(140).text(t[2]).pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(150);

        scene.overlay().showText(100).text(t[3]).pointAt(util.vector().topOf(5, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().position(3, 2, 2), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().topOf(3, 2, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().position(2, 1, 1), Direction.SOUTH);
        scene.world().showSection(util.select().position(4, 1, 3), Direction.NORTH);
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(2, 1, 1));
        scene.effects().indicateRedstone(util.grid().at(2, 1, 1));
        scene.overlay().showText(100).text(t[5]).pointAt(util.vector().blockSurface(util.grid().at(2, 1, 1), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }
}
