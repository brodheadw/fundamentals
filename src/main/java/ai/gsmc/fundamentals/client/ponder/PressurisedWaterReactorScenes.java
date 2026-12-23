package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class PressurisedWaterReactorScenes {

    private PressurisedWaterReactorScenes() {}

    public static void reactor(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pressurised_water_reactor", PressurisedWaterReactorPonderText.HEADER);
        scene.configureBasePlate(0, 0, 10);
        scene.scaleSceneView(0.6f);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos controller = util.grid().at(4, 1, 8);
        String[] t = PressurisedWaterReactorPonderText.TEXTS;

        scene.world().showSection(util.select().position(controller), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().centerOf(4, 8, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(100).text(t[1]).pointAt(util.vector().blockSurface(controller, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showControls(util.vector().blockSurface(controller, Direction.UP), Pointing.DOWN, 40).rightClick()
                .withItem(new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("boron_carbide_control_rod"))));
        scene.idle(45);
        scene.overlay().showControls(util.vector().blockSurface(controller, Direction.UP), Pointing.DOWN, 40).rightClick()
                .withItem(new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("fuel_assembly"))));
        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().blockSurface(controller, Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        BlockPos lever = util.grid().at(4, 1, 9);
        scene.world().showSection(util.select().position(lever), Direction.DOWN);
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.overlay().showText(110).text(t[3]).pointAt(util.vector().blockSurface(lever, Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(8, 12, 4), Direction.EAST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.overlay().showText(120).text(t[5]).pointAt(util.vector().centerOf(2, 6, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.overlay().showText(100).text(t[6]).pointAt(util.vector().centerOf(5, 4, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().hideSection(util.select().position(controller), Direction.UP);
        scene.world().hideSection(util.select().position(lever), Direction.UP);
        scene.idle(15);
        scene.world().showSection(util.select().fromTo(1, 1, 3, 3, 1, 5), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(130).text(t[7]).pointAt(util.vector().topOf(2, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(140);
        scene.markAsFinished();
    }
}
