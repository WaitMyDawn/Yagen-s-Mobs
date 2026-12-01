package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

final class SporeHarvest {
    private SporeHarvest() {}

    static InteractionResultHolder<ItemStack> useItem(Player player, Level level, InteractionHand hand) {
        var result = useBlock(player, level, hand);
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    static InteractionResult useBlock(Player player, Level level, InteractionHand hand) {
        return fill(player, level, hand)
                ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    private static boolean fill(Player player, Level level, InteractionHand hand) {
        var bottle = player.getItemInHand(hand);
        if (player.isSpectator() || !bottle.is(Items.GLASS_BOTTLE)) return false;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        Vec3 visibleEnd = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getLocation();
        Vec3 ray = visibleEnd.subtract(eye);
        var search = new AABB(eye, visibleEnd).inflate(SporeCloud.MAX_RADIUS);
        SporeCloud selected = null;
        double best = Double.POSITIVE_INFINITY;
        for (SporeCloud cloud : level.getEntitiesOfClass(SporeCloud.class, search, SporeCloud::isAlive)) {
            int stage = cloud.remainingStages();
            if (stage == 0) continue;
            double fraction = cloud.rayFraction(eye, ray, stage);
            if (fraction < best && level.clip(new ClipContext(cloud.position(), eye.add(ray.scale(fraction)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                best = fraction;
                selected = cloud;
            }
        }
        if (selected == null) return false;
        if (level.isClientSide) return true;
        if (!selected.bottle()) return false;
        player.setItemInHand(hand, ItemUtils.createFilledResult(bottle, player,
                SlumberSnails.SPORE_BOTTLE.getDefaultInstance(), false));
        player.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
        CreatureAdvancements.SPORE_BOTTLE.award(player);
        level.playSound(null, player, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1, 1);
        return true;
    }
}
