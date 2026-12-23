package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.arc.ArcFurnaceBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class ArcFurnaceScenes {

    private ArcFurnaceScenes() {}

    public static void furnace(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("arc_furnace", ArcFurnacePonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos core = util.grid().at(3, 1, 3);
        String[] t = ArcFurnacePonderText.TEXTS;

        scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 2, 4), Direction.DOWN);
        scene.idle(20);
        scene.world().modifyBlocks(util.select().fromTo(2, 1, 2, 4, 2, 4), s -> s.setValue(ArcFurnaceBlock.PART, ArcFurnaceBlock.Part.HIDDEN), false);
        scene.world().modifyBlock(core, s -> s.setValue(ArcFurnaceBlock.PART, ArcFurnaceBlock.Part.CORE), false);
        scene.overlay().showText(100).text(t[0]).pointAt(util.vector().topOf(4, 2, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().position(3, 3, 3), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(3, 3, 2), Direction.DOWN);
        scene.overlay().showText(120).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(3, 3, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.world().showSection(util.select().position(4, 3, 4), Direction.DOWN);
        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().topOf(4, 3, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(5, 1, 3, 6, 1, 3), Direction.WEST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(5, 1, 3), 64);
        scene.overlay().showText(100).text(t[3]).pointAt(util.vector().blockSurface(util.grid().at(6, 1, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().modifyBlock(core, s -> s.setValue(ArcFurnaceBlock.LIT, true), false);
        scene.world().showSection(util.select().position(1, 1, 3), Direction.EAST);
        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(1, 1, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(90).text(t[5]).pointAt(util.vector().topOf(2, 2, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
