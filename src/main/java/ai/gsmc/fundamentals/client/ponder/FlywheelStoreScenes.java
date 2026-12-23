package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.storage.FlywheelStoreBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.Direction;

public final class FlywheelStoreScenes {

    private FlywheelStoreScenes() {}

    public static void flywheel(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("flywheel_store", FlywheelStorePonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = FlywheelStorePonderText.TEXTS;
        Selection wheel = util.select().position(3, 1, 2);
        Selection line = util.select().fromTo(1, 1, 2, 5, 1, 2);

        scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 1, 2), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).text(t[0]).pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().position(1, 1, 2), Direction.EAST);
        scene.world().showSection(util.select().position(5, 1, 2), Direction.WEST);
        scene.idle(10);
        scene.world().setKineticSpeed(line, 64);
        scene.world().modifyBlockEntityNBT(wheel, FlywheelStoreBlockEntity.class, tag -> tag.putDouble("Rpm", 16));
        scene.overlay().showText(120).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(60);
        scene.world().modifyBlockEntityNBT(wheel, FlywheelStoreBlockEntity.class, tag -> tag.putDouble("Rpm", 40));
        scene.idle(70);

        scene.world().modifyBlockEntityNBT(wheel, FlywheelStoreBlockEntity.class, tag -> tag.putDouble("Rpm", 64));
        scene.overlay().showText(80).text(t[2]).pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().hideSection(util.select().position(1, 1, 2), Direction.UP);
        scene.idle(10);
        scene.overlay().showText(110).text(t[3]).pointAt(util.vector().topOf(5, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(40);
        scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 5, 1, 2), 48);
        scene.world().modifyBlockEntityNBT(wheel, FlywheelStoreBlockEntity.class, tag -> tag.putDouble("Rpm", 48));
        scene.idle(40);
        scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 5, 1, 2), 32);
        scene.world().modifyBlockEntityNBT(wheel, FlywheelStoreBlockEntity.class, tag -> tag.putDouble("Rpm", 32));
        scene.idle(40);

        scene.overlay().showText(90).text(t[4]).pointAt(util.vector().topOf(3, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().position(3, 1, 3), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(90).text(t[5]).pointAt(util.vector().topOf(3, 1, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
