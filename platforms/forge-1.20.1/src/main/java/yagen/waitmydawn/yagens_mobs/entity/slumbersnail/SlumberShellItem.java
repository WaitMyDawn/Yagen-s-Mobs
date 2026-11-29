package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import org.joml.Vector3f;

public final class SlumberShellItem extends Item {
    private static final DustParticleOptions SPORES = new DustParticleOptions(new Vector3f(.71F, .46F, .83F), .82F);
    private static final Map<ServerPlayer, SlumberShellSpray> USES = new WeakHashMap<>();
    private final boolean living;

    SlumberShellItem(Properties properties, boolean living) {
        super(properties);
        this.living = living;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return SlumberShellSpray.USE_TICKS;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) return;
        var spray = USES.computeIfAbsent(player, owner -> new SlumberShellSpray());
        spray.tick(server, player, living, SPORES, pos -> canEdit(server, player, pos));
        if (spray.elapsed() >= SlumberShellSpray.USE_TICKS && remaining > 1) {
            player.stopUsingItem();
        }
    }

    public static void stopSpraying(ServerPlayer player, ItemStack usedShell) {
        var use = USES.remove(player);
        if (use == null) return;
        player.getCooldowns().addCooldown(usedShell.getItem(), 2 * use.elapsed());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flags) {
        lines.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
    private static boolean canEdit(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return player.getAbilities().mayBuild && level.mayInteract(player, pos)
                && !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player));
    }

}
