package ai.gsmc.fundamentals.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

public final class TeslaCoilScenes {

    private TeslaCoilScenes() {}

    public static void coil(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("tesla_coil", TeslaCoilPonderText.HEADER);
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(5);

        String[] t = TeslaCoilPonderText.TEXTS;

        scene.world().showSection(util.select().position(3, 1, 4), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(4, 1, 4), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).text(t[0]).pointAt(util.vector().blockSurface(util.grid().at(3, 1, 4), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(80).text(t[1]).pointAt(util.vector().topOf(4, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.overlay().showText(90).text(t[2]).pointAt(util.vector().topOf(3, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        Vec3 top = util.vector().topOf(3, 1, 4);
        Vec3 target = util.vector().of(3.5, 2.0, 1.5);
        scene.world().createEntity(level -> {
            Zombie zombie = EntityType.ZOMBIE.create(level);
            zombie.setPos(3.5, 1, 1.5);
            return zombie;
        });
        scene.idle(15);
        for (int strike = 0; strike < 3; strike++) {
            for (int i = 0; i <= 12; i++) {
                scene.effects().emitParticles(top.lerp(target, i / 12.0), scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, Vec3.ZERO), 2, 1);
            }
            if (strike == 0) scene.overlay().showText(120).text(t[3]).pointAt(target).placeNearTarget().attachKeyFrame();
            scene.idle(25);
        }
        scene.idle(55);

        scene.overlay().showText(80).text(t[4]).pointAt(util.vector().topOf(3, 1, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }
}
