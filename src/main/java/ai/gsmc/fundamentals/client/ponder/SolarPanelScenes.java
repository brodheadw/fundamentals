package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.power.Electricity;
import ai.gsmc.fundamentals.power.PanelRackBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public final class SolarPanelScenes {

    private SolarPanelScenes() {}

    public static void panels(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("solar_panel", SolarPanelPonderText.HEADER);
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = SolarPanelPonderText.TEXTS;

        scene.world().showSection(util.select().fromTo(1, 1, 2, 3, 1, 2), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).text(t[0]).pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        for (int x = 1; x <= 3; x++) {
            BlockPos rack = util.grid().at(x, 1, 2);
            scene.overlay().showControls(util.vector().topOf(rack), Pointing.DOWN, 15).rightClick().withItem(new ItemStack(Electricity.photovoltaicPanel()));
            scene.idle(10);
            scene.world().setBlock(rack, Electricity.solarPanel().defaultBlockState().setValue(PanelRackBlock.FACING, Direction.SOUTH), false);
            scene.idle(15);
        }
        scene.idle(25);

        scene.overlay().showText(110).text(t[1]).pointAt(util.vector().topOf(2, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().showSection(util.select().position(3, 2, 2), Direction.DOWN);
        scene.overlay().showText(80).text(t[2]).pointAt(util.vector().topOf(3, 2, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.world().hideSection(util.select().position(3, 2, 2), Direction.UP);
        scene.idle(15);

        scene.world().showSection(util.select().position(2, 1, 3), Direction.NORTH);
        scene.overlay().showText(130).text(t[3]).pointAt(util.vector().blockSurface(util.grid().at(2, 1, 3), Direction.UP)).placeNearTarget().attachKeyFrame();
        scene.idle(140);

        scene.overlay().showText(80).text(t[4]).pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }
}
