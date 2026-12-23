package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class FluidBedRoasterScenes {

    private FluidBedRoasterScenes() {}

    public static void roaster(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fluid_bed_roaster", FluidBedRoasterPonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);
        String[] t = FluidBedRoasterPonderText.TEXTS;

        scene.world().showSection(util.select().fromTo(3, 2, 3, 3, 4, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().blockSurface(util.grid().at(3, 2, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().position(3, 1, 3), Direction.UP);
        scene.idle(10);
        scene.overlay().showText(110).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(1, 1, 3, 2, 2, 3), Direction.EAST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(2, 2, 3), 64);
        scene.overlay().showText(90).text(t[2]).pointAt(util.vector().blockSurface(util.grid().at(2, 2, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(3, 4, 3), Direction.NORTH), Pointing.DOWN, 60).rightClick()
                .withItem(new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("raw_sphalerite"))));
        scene.overlay().showText(80).text(t[3]).pointAt(util.vector().blockSurface(util.grid().at(3, 4, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(util.select().position(4, 2, 3), Direction.WEST);
        scene.idle(10);
        scene.overlay().showText(100).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(4, 2, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(3, 5, 3, 3, 6, 3), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(3, 5, 3), 64);
        scene.overlay().showText(100).text(t[5]).pointAt(util.vector().blockSurface(util.grid().at(3, 5, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(100).text(t[6]).pointAt(util.vector().blockSurface(util.grid().at(3, 2, 3), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(90).text(t[7]).pointAt(util.vector().blockSurface(util.grid().at(3, 3, 3), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
