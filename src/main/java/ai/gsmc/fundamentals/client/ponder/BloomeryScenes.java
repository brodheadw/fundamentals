package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.ironworking.BloomeryBlock;
import ai.gsmc.fundamentals.ironworking.IronWorking;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class BloomeryScenes {

    private BloomeryScenes() {}

    public static void bloomery(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("bloomery", BloomeryPonderText.HEADER);
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = BloomeryPonderText.TEXTS;
        BlockPos bloomery = util.grid().at(2, 1, 2);
        Vec3 top = util.vector().topOf(bloomery);

        scene.world().showSection(util.select().position(bloomery), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(100).text(t[0]).pointAt(util.vector().blockSurface(bloomery, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick().withItem(new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id("raw_hematite"))));
        scene.overlay().showText(100).text(t[1]).pointAt(top).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.CHARCOAL));
        scene.overlay().showText(80).text(t[2]).pointAt(top).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.overlay().showControls(top, Pointing.DOWN, 30).rightClick().withItem(new ItemStack(Items.FLINT_AND_STEEL));
        scene.idle(30);
        scene.world().modifyBlock(bloomery, s -> s.setValue(BloomeryBlock.LIT, true), false);
        scene.overlay().showText(90).text(t[3]).pointAt(top).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110).text(t[4]).pointAt(top).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.world().modifyBlock(bloomery, s -> s.setValue(BloomeryBlock.LIT, false), false);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(bloomery, Direction.SOUTH), Pointing.DOWN, 30).rightClick();
        scene.idle(30);
        Vec3 front = util.vector().centerOf(2, 1, 3);
        scene.world().createItemEntity(front, new Vec3(0, 0.1, 0.05), new ItemStack(IronWorking.ironBloom()));
        scene.world().createItemEntity(front, new Vec3(0.03, 0.1, 0.05), new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("tfmg", "slag"))));
        scene.overlay().showText(80).text(t[5]).pointAt(front).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.overlay().showText(90).text(t[6]).pointAt(front).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(90).text(t[7]).pointAt(top).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
