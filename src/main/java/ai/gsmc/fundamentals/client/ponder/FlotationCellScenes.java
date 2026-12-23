package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class FlotationCellScenes {

    private FlotationCellScenes() {}

    public static void bank(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("flotation_cell", FlotationCellPonderText.HEADER);
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        scene.idle(5);
        String[] t = FlotationCellPonderText.TEXTS;

        scene.world().showSection(util.select().fromTo(0, 1, 2, 7, 1, 3), Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 2, 2, 5, 3, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().topOf(3, 3, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        // the mixers mesh like cogwheels: one cogwheel between them, turned by the motor on its shaft, drives both
        scene.world().showSection(util.select().fromTo(2, 4, 3, 4, 5, 3), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().fromTo(3, 4, 3, 3, 5, 3), 32);
        scene.world().setKineticSpeed(util.select().position(2, 4, 3), -32);
        scene.world().setKineticSpeed(util.select().position(4, 4, 3), -32);
        scene.overlay().showText(120).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(2, 4, 3), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.overlay().showText(70).text(t[2]).pointAt(util.vector().blockSurface(util.grid().at(3, 4, 3), Direction.UP)).placeNearTarget();
        scene.idle(80);

        scene.overlay().showText(100).text(t[3]).pointAt(util.vector().blockSurface(util.grid().at(4, 4, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(0, 2, 2, 1, 2, 2), Direction.EAST);
        scene.world().showSection(util.select().fromTo(6, 2, 2, 7, 2, 2), Direction.WEST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(1, 2, 2), 64);
        scene.world().setKineticSpeed(util.select().position(6, 2, 2), 64);
        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().blockSurface(util.grid().at(7, 2, 2), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        ItemStack ore = new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("raw_galena")));
        scene.overlay().showControls(util.vector().topOf(5, 3, 3), Pointing.DOWN, 40).rightClick().withItem(ore);
        scene.idle(10);
        scene.overlay().showText(130).text(t[5]).pointAt(util.vector().blockSurface(util.grid().at(4, 3, 2), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(140);

        scene.world().showSection(util.select().fromTo(5, 1, 0, 5, 2, 1), Direction.SOUTH);
        scene.idle(10);
        scene.world().createItemEntity(util.vector().centerOf(5, 2, 1), Vec3.ZERO, new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("galena_concentrate"))));
        scene.overlay().showText(90).text(t[6]).pointAt(util.vector().blockSurface(util.grid().at(5, 2, 1), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(90).text(t[7]).pointAt(util.vector().topOf(3, 3, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
