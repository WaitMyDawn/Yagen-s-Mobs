package yagen.waitmydawn.yagens_mobs.entity.peacock;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import org.jetbrains.annotations.Nullable;

public final class SpringMood extends MobEffect {
    private static final TagKey<EntityType<?>> SPECIAL_BREEDING =
            TagKey.create(Registries.ENTITY_TYPE, Peacocks.id("spring_mood_special_breeding"));

    SpringMood() {
        super(MobEffectCategory.BENEFICIAL, 0xF2A5BE);
    }

    static boolean canUseVanillaLove(Animal animal) {
        return animal.isAlive() && !animal.isBaby() && !animal.getType().is(SPECIAL_BREEDING)
                && (!(animal instanceof TamableAnimal tame) || tame.isTame())
                && (!(animal instanceof AbstractHorse horse) || horse.isTamed());
    }

    public static boolean ready(Animal animal) {
        return canUseVanillaLove(animal) && animal.getAge() == 0 && animal.canFallInLove();
    }

    public static boolean isSpringMood(MobEffectInstance effect) {
        return effect.getEffect().is(Peacocks.SPRING_MOOD.key());
    }

    public static void beginLove(Animal animal, MobEffectInstance addition, @Nullable Entity source) {
        if (source instanceof Projectile projectile) source = projectile.getOwner();
        if (source instanceof AreaEffectCloud cloud) source = cloud.getOwner();
        FanBreedingAdvancement.forgetParent(animal);
        animal.setInLove(source instanceof Player player ? player : null);
        animal.setInLoveTime(addition.isInfiniteDuration() ? 600 : addition.getDuration());
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity target, int amplifier) {
        return target instanceof Animal animal && animal.isInLove();
    }
}
