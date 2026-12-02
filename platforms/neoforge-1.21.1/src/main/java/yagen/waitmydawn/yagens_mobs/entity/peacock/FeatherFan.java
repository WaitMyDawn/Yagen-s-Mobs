package yagen.waitmydawn.yagens_mobs.entity.peacock;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FeatherFan extends Item {
    static final int MOOD_TICKS = 200;

    FeatherFan(Properties properties) {
        super(properties);
    }

    @Override
    public int getEnchantmentValue() {
        return 14;
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.UNBREAKING) || enchantment.is(Enchantments.MENDING)
                || Peacocks.isWindEnchantment(enchantment);
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.UNBREAKING) || Peacocks.isWindEnchantment(enchantment);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return material.is(Peacocks.FEATHER.get());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack fan = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            blow(server, player, hand, fan);
        }
        return InteractionResultHolder.sidedSuccess(fan, level.isClientSide());
    }

    private static void blow(ServerLevel level, Player player, InteractionHand hand, ItemStack fan) {
        int reach = rank(level, fan, Peacocks.REACH_WIND, 5);
        int gale = rank(level, fan, Peacocks.GALE, 5);
        int warm = rank(level, fan, Peacocks.WARM_WIND, 3);
        int dry = rank(level, fan, Peacocks.DRY_WIND, 5);
        double range = 5.0 + reach;
        Vec3 origin = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        int cooldown = 20 - 4 * rank(level, fan, Peacocks.SWIFT_WIND, 5);
        if (cooldown > 0) player.getCooldowns().addCooldown(fan.getItem(), cooldown);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, player.getSoundSource(), .75F, .8F);
        FanGust.show(level, origin, look, range, Peacocks.GUST.get());

        if (gale > 0 && brakeFall(level, player, origin, look, range, gale)) wear(fan, player, hand);
        if (fan.isEmpty()) return;
        var targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(range),
                target -> target != player && target.isAlive() && !target.isSpectator()
                        && (gale > 0 || target instanceof Animal || warm > 0 && canReceiveWarmth(target)));
        targets.sort(Comparator.comparingDouble(player::distanceToSqr));
        List<Animal> newParents = new ArrayList<>();
        for (LivingEntity target : targets) {
            Vec3 middle = target.getBoundingBox().getCenter();
            if (!FanGust.exposed(level, player, origin, look, range, middle)
                    && !FanGust.exposed(level, player, origin, look, range, target.getEyePosition())) {
                continue;
            }
            boolean affected = gale > 0;
            if (affected) push(origin, look, target, gale);
            if (target instanceof Animal animal && SpringMood.canUseVanillaLove(animal)) {
                affected |= applyBreedingWind(player, animal, dry, newParents);
            }
            if (warm > 0 && canReceiveWarmth(target)) affected |= applyWarmWind(player, target, warm);
            if (affected) {
                wear(fan, player, hand);
                if (fan.isEmpty()) break;
            }
        }
        FanBreedingAdvancement.recordGust(level, player, newParents);
    }

    private static int rank(ServerLevel level, ItemStack fan, ResourceKey<Enchantment> key, int max) {
        return level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key)
                .map(holder -> Math.min(max, EnchantmentHelper.getItemEnchantmentLevel(holder, fan))).orElse(0);
    }

    private static boolean applyBreedingWind(Player player, Animal animal, int dry, List<Animal> newParents) {
        if (animal.getAge() > 0 && dry > 0) {
            animal.setAge(Math.max(0, animal.getAge() - dry * 1200));
            return true;
        }
        if (!SpringMood.ready(animal) || !animal.addEffect(new MobEffectInstance(Peacocks.SPRING_MOOD, MOOD_TICKS), player)) {
            return false;
        }
        if (animal.isInLove()) newParents.add(animal);
        return true;
    }

    private static boolean canReceiveWarmth(LivingEntity target) {
        return target instanceof Player || target instanceof Mob && target.getType().getCategory() != MobCategory.MONSTER;
    }

    private static boolean applyWarmWind(Player player, LivingEntity target, int warm) {
        boolean added = target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, warm - 1), player);
        // Regeneration I normally waits 50 ticks. Give its first pulse inside the 40-tick gust.
        if (added && warm == 1) {
            var active = target.getEffect(MobEffects.REGENERATION);
            if (active != null && active.getAmplifier() == 0) target.heal(1.0F);
        }
        return added;
    }

    private static void push(Vec3 origin, Vec3 look, LivingEntity target, int gale) {
        FanGust.push(origin, look, target, gale);
        target.hurtMarked = true;
    }

    private static boolean brakeFall(ServerLevel level, Player player, Vec3 origin, Vec3 look, double range, int gale) {
        Vec3 velocity = player.getDeltaMovement();
        // Dedicated servers may receive descending positions without a populated vertical delta.
        double descent = Math.min(velocity.y, player.getY() - player.yOld);
        if (player.onGround() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying
                || player.isInWaterOrBubble() || descent >= 0 && player.fallDistance <= 0 || look.y >= 0) {
            return false;
        }
        BlockHitResult surface = FanGust.hit(level, player, origin, origin.add(look.scale(range)));
        if (surface.getType() == HitResult.Type.MISS || surface.getDirection() != Direction.UP
                || surface.getLocation().y > player.getY() + .05) {
            return false;
        }
        player.setDeltaMovement(velocity.x, Math.max(Math.min(0, descent), -.25 + .04 * gale), velocity.z);
        player.resetFallDistance();
        player.hurtMarked = true;
        return true;
    }

    private static void wear(ItemStack fan, Player player, InteractionHand hand) {
        fan.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
    }
}
