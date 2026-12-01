package ai.gsmc.fundamentals.automaton;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * The bronze golem, the brass golem's big sibling: three blocks of brass and copper built round a large battery pack. It does
 * everything the brass golem does, and it also walks up to what threatens its maker and strikes it with a heavy charged blow.
 */
public class BronzeGolem extends Automaton {

    public BronzeGolem(EntityType<? extends BronzeGolem> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Automaton.attributes().add(Attributes.MAX_HEALTH, 70).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.ATTACK_DAMAGE, 9);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                return steam() > 0 && super.canUse();
            }
        });
        // creepers are left alone: a blow would only set them off
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                target -> target instanceof Enemy && !(target instanceof Creeper)));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.knockback(1.2, Mth.sin(getYRot() * Mth.DEG_TO_RAD), -Mth.cos(getYRot() * Mth.DEG_TO_RAD));
            playSound(SoundEvents.ANVIL_LAND, 0.6F, 1.4F);
            setSteam(steam() - BLAST_COST);
        }
        return hit;
    }

    @Override
    public Item pickupItem() {
        return Automata.bronzeItem();
    }
}
