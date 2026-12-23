package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class AcidPlantScenes {

    private AcidPlantScenes() {}

    public static void plant(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("acid_plant", AcidPlantPonderText.HEADER);
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        scene.idle(5);
        String[] t = AcidPlantPonderText.TEXTS;

        scene.world().showSection(util.select().fromTo(2, 2, 3, 2, 4, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 3), Direction.NORTH), Pointing.DOWN, 60).rightClick()
                .withItem(new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("vanadium_pentoxide"))));
        scene.overlay().showText(90).text(t[0]).pointAt(util.vector().blockSurface(util.grid().at(2, 3, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(2, 4, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().position(2, 1, 3), Direction.UP);
        scene.idle(10);
        scene.overlay().showText(90).text(t[2]).pointAt(util.vector().blockSurface(util.grid().at(2, 1, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(2, 5, 3, 2, 6, 3), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(0, 1, 3, 1, 4, 3), Direction.EAST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(2, 5, 3), 64);
        scene.world().setKineticSpeed(util.select().position(1, 4, 3), 64);
        scene.overlay().showText(90).text(t[3]).pointAt(util.vector().blockSurface(util.grid().at(2, 5, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(3, 2, 3, 4, 2, 3), Direction.WEST);
        scene.world().showSection(util.select().position(4, 1, 3), Direction.WEST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(3, 2, 3), 64);
        scene.overlay().showText(80).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(3, 2, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.overlay().showText(120).text(t[5]).pointAt(util.vector().blockSurface(util.grid().at(4, 2, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.world().showSection(util.select().fromTo(5, 1, 3, 6, 1, 3), Direction.WEST);
        scene.world().showSection(util.select().fromTo(4, 1, 4, 4, 1, 5), Direction.NORTH);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(5, 1, 3), 64);
        scene.world().setKineticSpeed(util.select().position(4, 1, 4), 64);
        scene.overlay().showText(110).text(t[6]).pointAt(util.vector().blockSurface(util.grid().at(4, 1, 5), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(110).text(t[7]).pointAt(util.vector().blockSurface(util.grid().at(2, 3, 3), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.markAsFinished();
    }
}
