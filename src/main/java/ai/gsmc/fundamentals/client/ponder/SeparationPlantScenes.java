package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;

public final class SeparationPlantScenes {

    private SeparationPlantScenes() {}

    public static void plant(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("separation_plant", SeparationPlantPonderText.HEADER);
        scene.configureBasePlate(0, 0, 26);
        scene.scaleSceneView(0.45f);
        scene.showBasePlate();
        scene.idle(10);
        String[] t = SeparationPlantPonderText.TEXTS;

        for (int s = 0; s < 8; s++) {
            int x0 = 1 + 3 * s;
            scene.world().showSection(util.select().fromTo(x0, 1, 10, x0 + 2, 2, 12), Direction.DOWN);
            scene.idle(4);
            scene.world().setKineticSpeed(util.select().fromTo(x0, 2, 11, x0, 2, 12), 64);
        }
        scene.world().showSection(util.select().position(0, 1, 11), Direction.EAST);
        scene.world().showSection(util.select().position(25, 1, 11), Direction.WEST);
        scene.idle(10);
        scene.overlay().showText(130).text(t[0]).pointAt(util.vector().topOf(1, 2, 11)).placeNearTarget().attachKeyFrame();
        scene.idle(140);
        scene.overlay().showText(130).text(t[1]).pointAt(util.vector().topOf(13, 2, 11)).placeNearTarget().attachKeyFrame();
        scene.idle(140);
        scene.overlay().showText(120).text(t[2]).pointAt(util.vector().topOf(24, 1, 11)).placeNearTarget().attachKeyFrame();
        scene.idle(130);
        scene.overlay().showText(160).text(t[3]).pointAt(util.vector().topOf(12, 2, 11)).placeNearTarget().attachKeyFrame();
        scene.idle(170);
        scene.markAsFinished();
    }
}
