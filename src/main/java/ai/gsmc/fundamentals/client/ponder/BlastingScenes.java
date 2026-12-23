package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class BlastingScenes {

    private BlastingScenes() {}

    private static void blow(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos) {
        scene.world().destroyBlock(pos);
        scene.effects().emitParticles(util.vector().centerOf(pos), scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION, Vec3.ZERO), 1, 1);
    }

    public static void blasting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("blasting", BlastingPonderText.HEADER);
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = BlastingPonderText.TEXTS;
        BlockPos dynamite = util.grid().at(2, 1, 3), tnt = util.grid().at(4, 1, 3), lever = util.grid().at(4, 1, 4), c4 = util.grid().at(5, 2, 2),
                anfo = util.grid().at(6, 1, 3), booster = util.grid().at(7, 1, 3);

        scene.world().showSection(util.select().fromTo(1, 1, 1, 7, 3, 1), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(1, 1, 3, 2, 1, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(dynamite), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.FLINT_AND_STEEL));
        scene.overlay().showText(120).text(t[0]).pointAt(util.vector().topOf(dynamite)).placeNearTarget().attachKeyFrame();
        scene.idle(130);

        scene.world().showSection(util.select().fromTo(4, 1, 3, 4, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).text(t[1]).pointAt(util.vector().topOf(tnt)).placeNearTarget().attachKeyFrame();
        scene.idle(40);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        scene.idle(30);
        blow(scene, util, tnt);
        scene.idle(30);

        scene.world().showSection(util.select().position(c4), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(80).text(t[2]).pointAt(util.vector().blockSurface(c4, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(6, 1, 3, 7, 1, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[3]).pointAt(util.vector().topOf(anfo)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showText(80).text(t[4]).pointAt(util.vector().topOf(booster)).placeNearTarget().attachKeyFrame();
        scene.idle(30);
        blow(scene, util, booster);
        scene.idle(10);
        blow(scene, util, anfo);
        scene.idle(50);

        scene.world().showSection(util.select().position(2, 1, 7), Direction.DOWN);
        scene.world().showSection(util.select().position(6, 1, 7), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(140).text(t[5]).pointAt(util.vector().topOf(2, 1, 7)).placeNearTarget().attachKeyFrame();
        scene.idle(150);

        scene.overlay().showText(80).text(t[6]).pointAt(util.vector().topOf(4, 3, 1)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }
}
