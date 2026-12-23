package ai.gsmc.fundamentals.client.ponder;

import ai.gsmc.fundamentals.Fundamentals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class SeismicSurveyScenes {

    private SeismicSurveyScenes() {}

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Fundamentals.id(id)));
    }

    public static void survey(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("seismic_survey", SeismicSurveyPonderText.HEADER);
        scene.configureBasePlate(0, 0, 9);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = SeismicSurveyPonderText.TEXTS;
        BlockPos seismograph = util.grid().at(7, 1, 7), plate = util.grid().at(4, 1, 2), shot = util.grid().at(6, 1, 1);

        scene.world().showSection(util.select().position(seismograph), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(0, 1, 4, 8, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(100).text(t[0]).pointAt(util.vector().topOf(seismograph)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(80).text(t[1]).pointAt(util.vector().topOf(2, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(util.select().position(shot), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).text(t[2]).pointAt(util.vector().topOf(shot)).placeNearTarget().attachKeyFrame();
        scene.idle(60);
        scene.world().destroyBlock(shot);
        scene.effects().emitParticles(util.vector().centerOf(shot), scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION, Vec3.ZERO), 1, 1);
        scene.idle(60);

        scene.world().showSection(util.select().position(plate), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(plate), Pointing.DOWN, 40).rightClick().withItem(item("smithing_hammer"));
        scene.overlay().showText(100).text(t[3]).pointAt(util.vector().topOf(plate)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(110).text(t[4]).pointAt(util.vector().topOf(seismograph)).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showControls(util.vector().topOf(seismograph), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.PAPER));
        scene.overlay().showText(90).text(t[5]).pointAt(util.vector().topOf(seismograph)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(0, 1, 7, 2, 1, 8), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(1, 1, 7), Pointing.DOWN, 40).rightClick().withItem(item("survey_record"));
        scene.overlay().showText(100).text(t[6]).pointAt(util.vector().topOf(1, 1, 7)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(1, 1, 8), Direction.SOUTH), Pointing.DOWN, 40).rightClick();
        scene.overlay().showText(90).text(t[7]).pointAt(util.vector().topOf(1, 1, 8)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
