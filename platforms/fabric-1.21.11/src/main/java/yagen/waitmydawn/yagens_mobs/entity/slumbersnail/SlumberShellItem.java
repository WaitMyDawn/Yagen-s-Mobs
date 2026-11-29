package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;


public final class SlumberShellItem extends Item {
    private static final DustParticleOptions SPORES = new DustParticleOptions(0xB575D4, .82F);
    private final boolean living;

    SlumberShellItem(Properties properties, boolean living) {
        super(properties);
        this.living = living;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return SlumberShellSpray.USE_TICKS;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) return;
        var spray = player.getAttachedOrCreate(SlumberSnails.SHELL_USE, SlumberShellSpray::new);
        spray.tick(server, player, living, SPORES, pos -> canEdit(server, player, pos));
        if (spray.elapsed() >= SlumberShellSpray.USE_TICKS && remaining > 1) {
            player.stopUsingItem();
        }
    }

    public static void stopSpraying(ServerPlayer player, ItemStack usedShell) {
        var use = player.removeAttached(SlumberSnails.SHELL_USE);
        if (use == null) return;
        player.getCooldowns().addCooldown(usedShell, 2 * use.elapsed());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flags) {
        lines.accept(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
    private static boolean canEdit(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return player.getAbilities().mayBuild && level.mayInteract(player, pos)
                && PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, level.getBlockState(pos), level.getBlockEntity(pos));
    }

}
