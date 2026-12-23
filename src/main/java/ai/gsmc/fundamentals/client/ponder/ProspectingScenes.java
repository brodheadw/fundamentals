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
import net.minecraft.world.item.Items;

public final class ProspectingScenes {

    private ProspectingScenes() {}

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id(id)));
    }

    public static void prospecting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("prospecting", ProspectingPonderText.HEADER);
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = ProspectingPonderText.TEXTS;
        BlockPos needle = util.grid().at(2, 4, 3), gravimeter = util.grid().at(6, 4, 3), telescope = util.grid().at(5, 1, 7),
                spectrometer = util.grid().at(1, 1, 8);

        scene.world().showSection(util.select().fromTo(0, 1, 0, 8, 3, 6), Direction.DOWN);
        scene.idle(20);
        scene.world().hideSection(util.select().fromTo(7, 1, 0, 8, 3, 6), Direction.EAST);
        scene.idle(20);
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().blockSurface(util.grid().at(6, 2, 3), Direction.EAST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.world().showSection(util.select().fromTo(7, 1, 0, 8, 3, 6), Direction.WEST);
        scene.idle(10);

        scene.world().showSection(util.select().position(needle), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(needle), Pointing.DOWN, 40).rightClick();
        scene.overlay().showText(150).text(t[1]).pointAt(util.vector().topOf(needle)).placeNearTarget().attachKeyFrame();
        scene.idle(160);

        scene.world().showSection(util.select().position(gravimeter), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(120).text(t[2]).pointAt(util.vector().topOf(gravimeter)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.world().showSection(util.select().position(telescope), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(110).text(t[3]).pointAt(util.vector().blockSurface(telescope, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.overlay().showControls(util.vector().topOf(telescope), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.PAPER));
        scene.overlay().showText(120).text(t[4]).pointAt(util.vector().topOf(telescope)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.overlay().showControls(util.vector().topOf(3, 3, 1), Pointing.DOWN, 60).rightClick().withItem(item("ground_radar"));
        scene.overlay().showText(140).text(t[5]).pointAt(util.vector().topOf(3, 3, 1)).placeNearTarget().attachKeyFrame();
        scene.idle(150);

        scene.overlay().showControls(util.vector().topOf(4, 3, 5), Pointing.DOWN, 60).withItem(item("geiger_counter"));
        scene.overlay().showText(90).text(t[6]).pointAt(util.vector().topOf(4, 3, 5)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().position(spectrometer), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(spectrometer), Pointing.DOWN, 40).rightClick().withItem(item("magnetite_ore"));
        scene.overlay().showText(130).text(t[7]).pointAt(util.vector().topOf(spectrometer)).placeNearTarget().attachKeyFrame();
        scene.idle(140);
        scene.markAsFinished();
    }
}
