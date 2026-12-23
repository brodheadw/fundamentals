package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.LiquidBlock;

public final class AcidHandlingScenes {

    private AcidHandlingScenes() {}

    public static void walls(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("acid_handling", AcidHandlingPonderText.HEADER);
        scene.configureBasePlate(0, 0, 8);
        scene.showBasePlate();
        scene.idle(5);
        String[] t = AcidHandlingPonderText.TEXTS;

        scene.world().showSection(util.select().fromTo(1, 1, 1, 6, 1, 1), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(2, 1, 1), 64);
        scene.overlay().showText(130).text(t[0]).pointAt(util.vector().topOf(4, 1, 1)).placeNearTarget().attachKeyFrame();
        scene.idle(140);

        // the bursting pipe and the pool it leaves, as Hazards.burst does it
        BlockPos burst = util.grid().at(4, 1, 1);
        scene.world().setBlock(burst, BuiltInRegistries.BLOCK.get(Fundamentals.id("hydrochloric_acid")).defaultBlockState().setValue(LiquidBlock.LEVEL, 6), true);
        scene.world().setKineticSpeed(util.select().position(2, 1, 1), 0);
        scene.idle(10);
        scene.overlay().showText(90).text(t[1]).pointAt(util.vector().centerOf(burst)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().topOf(burst)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(1, 1, 3, 6, 1, 3), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(2, 1, 3), 64);
        scene.overlay().showText(100).text(t[3]).pointAt(util.vector().topOf(4, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(1, 1, 5, 6, 1, 5), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(2, 1, 5), 64);
        scene.overlay().showText(100).text(t[4]).pointAt(util.vector().topOf(4, 1, 5)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(90).text(t[5]).pointAt(util.vector().topOf(4, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
