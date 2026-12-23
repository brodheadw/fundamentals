package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class FaradayCageScenes {

    private FaradayCageScenes() {}

    public static void cage(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("faraday_cage", FaradayCagePonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = FaradayCagePonderText.TEXTS;
        BlockPos lower = util.grid().at(3, 2, 5), upper = lower.above();

        scene.world().showSection(util.select().fromTo(1, 1, 1, 5, 5, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().blockSurface(util.grid().at(5, 3, 3), Direction.EAST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(1, 1, 5, 5, 5, 5), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(100).text(t[1]).pointAt(util.vector().topOf(3, 5, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().modifyBlock(lower, s -> s.setValue(BlockStateProperties.OPEN, true), false);
        scene.world().modifyBlock(upper, s -> s.setValue(BlockStateProperties.OPEN, true), false);
        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().blockSurface(lower, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.world().modifyBlock(lower, s -> s.setValue(BlockStateProperties.OPEN, false), false);
        scene.world().modifyBlock(upper, s -> s.setValue(BlockStateProperties.OPEN, false), false);
        scene.idle(10);

        scene.overlay().showText(70).text(t[3]).pointAt(util.vector().centerOf(3, 2, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.markAsFinished();
    }
}
