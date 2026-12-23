package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SpentFuelScenes {

    private SpentFuelScenes() {}

    private static ItemStack stack(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id(name)));
    }

    public static void pool(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("spent_fuel", SpentFuelPonderText.HEADER);
        scene.configureBasePlate(0, 0, 12);
        scene.scaleSceneView(0.6f);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos chest = util.grid().at(3, 11, 5);
        String[] t = SpentFuelPonderText.TEXTS;

        scene.world().showSection(util.select().position(5, 1, 9), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(chest), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[0]).pointAt(util.vector().blockSurface(chest, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(80).text(t[1]).pointAt(util.vector().topOf(chest)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        ElementLink<EntityElement> rod = scene.world().createItemEntity(util.vector().centerOf(9, 2, 10), Vec3.ZERO, stack("spent_fuel_rod"));
        scene.idle(20);
        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().topOf(9, 0, 10)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        scene.world().modifyEntity(rod, e -> ((ItemEntity) e).setItem(stack("cooled_spent_fuel")));
        scene.idle(40);

        scene.overlay().showText(100).text(t[3]).pointAt(util.vector().topOf(9, 0, 10)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(0, 1, 9, 2, 1, 11), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(100).text(t[4]).pointAt(util.vector().topOf(1, 1, 10)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().position(1, 2, 10), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(100).text(t[5]).pointAt(util.vector().topOf(1, 2, 10)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }
}
