package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class BlastDoorScenes {

    private BlastDoorScenes() {}

    public static void door(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("blast_door", BlastDoorPonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = BlastDoorPonderText.TEXTS;
        BlockPos drive = util.grid().at(3, 1, 3), tube = util.grid().at(5, 3, 4);

        scene.world().showSection(util.select().fromTo(1, 1, 3, 5, 4, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).text(t[0]).pointAt(util.vector().blockSurface(util.grid().at(3, 2, 3), Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(130).text(t[1]).pointAt(util.vector().blockSurface(drive, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(140);

        scene.overlay().showText(90).text(t[2]).pointAt(util.vector().blockSurface(util.grid().at(3, 2, 3), Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(5, 3, 4, 5, 4, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).text(t[3]).pointAt(util.vector().centerOf(tube)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 6; i++) {
            scene.world().modifyBlock(tube, s -> s.setValue(BlockStateProperties.LIT, !s.getValue(BlockStateProperties.LIT)), false);
            scene.idle(8);
        }
        scene.world().modifyBlock(tube, s -> s.setValue(BlockStateProperties.LIT, false), false);
        scene.idle(52);

        scene.overlay().showText(80).text(t[4]).pointAt(util.vector().blockSurface(drive, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }
}
