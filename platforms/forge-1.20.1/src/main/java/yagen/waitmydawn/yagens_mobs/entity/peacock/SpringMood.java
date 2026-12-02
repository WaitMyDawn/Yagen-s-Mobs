package yagen.waitmydawn.yagens_mobs.entity.peacock;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;

final class SpringMood extends MobEffect {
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

    static boolean ready(Animal animal) {
        return canUseVanillaLove(animal) && animal.getAge() == 0 && animal.canFallInLove();
    }

    static void canApply(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() == Peacocks.SPRING_MOOD.get()
                && (!(event.getEntity() instanceof Animal animal) || !ready(animal))) {
            event.setResult(Event.Result.DENY);
        }
    }

    static void beginLove(MobEffectEvent.Added event) {
        var addition = event.getEffectInstance();
        if (addition.getEffect() != Peacocks.SPRING_MOOD.get()
                || !(event.getEntity() instanceof Animal animal) || animal.level().isClientSide || !ready(animal)) {
            return;
        }
        Entity source = event.getEffectSource();
        if (source instanceof Projectile projectile) source = projectile.getOwner();
        if (source instanceof AreaEffectCloud cloud) source = cloud.getOwner();
        FanBreedingAdvancement.forgetParent(animal);
        animal.setInLove(source instanceof Player player ? player : null);
        animal.setInLoveTime(addition.isInfiniteDuration() ? 600 : addition.getDuration());
    }

    static void clearInactiveLove(LivingEvent.LivingTickEvent event) {
        // The 1.20.1 effect tick cannot expire itself while the active effects are being iterated.
        if (event.getEntity() instanceof Animal animal && !animal.level().isClientSide && !animal.isInLove()
                && animal.hasEffect(Peacocks.SPRING_MOOD.get())) {
            animal.removeEffect(Peacocks.SPRING_MOOD.get());
        }
    }
}
