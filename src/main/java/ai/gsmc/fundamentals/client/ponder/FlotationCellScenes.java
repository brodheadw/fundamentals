package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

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

        scene.world().showSection(util.select().fromTo(2, 4, 1, 4, 4, 2), Direction.DOWN);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(2, 4, 1), 32);
        scene.world().setKineticSpeed(util.select().position(4, 4, 1), 32);
        scene.world().setKineticSpeed(util.select().position(2, 4, 2), -32);
        scene.world().setKineticSpeed(util.select().position(4, 4, 2), -32);
        scene.overlay().showText(110).text(t[1]).pointAt(util.vector().blockSurface(util.grid().at(2, 4, 2), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(100).text(t[2]).pointAt(util.vector().blockSurface(util.grid().at(4, 4, 2), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(0, 2, 2, 1, 2, 2), Direction.EAST);
        scene.world().showSection(util.select().fromTo(6, 2, 2, 7, 2, 2), Direction.WEST);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(1, 2, 2), 64);
        scene.world().setKineticSpeed(util.select().position(6, 2, 2), 64);
        scene.overlay().showText(110).text(t[3]).pointAt(util.vector().blockSurface(util.grid().at(7, 2, 2), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        ItemStack ore = new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("raw_galena")));
        scene.overlay().showControls(util.vector().topOf(5, 3, 3), Pointing.DOWN, 40).rightClick().withItem(ore);
        scene.idle(10);
        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().topOf(5, 3, 3)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().fromTo(5, 1, 3, 5, 1, 4), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(90).text(t[5]).pointAt(util.vector().blockSurface(util.grid().at(5, 1, 3), Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(90).text(t[6]).pointAt(util.vector().topOf(3, 3, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
