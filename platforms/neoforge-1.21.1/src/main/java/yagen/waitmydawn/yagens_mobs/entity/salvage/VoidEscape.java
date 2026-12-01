package yagen.waitmydawn.yagens_mobs.entity.salvage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import yagen.waitmydawn.yagens_mobs.registries.ModBlocks;

public final class VoidEscape {
    private static final Map<ServerPlayer, Rescue> RESCUES = new WeakHashMap<>();

    private record Rescue(ServerLevel level, BlockPos center, List<BlockPos> clouds, Map<BlockPos, Block> footholds) {
        boolean cloudsRemain() {
            return clouds.stream().anyMatch(pos -> level.getBlockState(pos).is(ModBlocks.VOID_CLOUD.get()));
        }

        boolean near(BlockPos pos) {
            return Math.abs(pos.getX() - center.getX()) <= 6 && Math.abs(pos.getZ() - center.getZ()) <= 6
                    && pos.getY() >= center.getY() && pos.getY() <= center.getY() + 6;
        }
    }

    private VoidEscape() {}

    static void begin(ServerPlayer player, BlockPos center, List<BlockPos> clouds) {
        RESCUES.put(player, new Rescue(player.serverLevel(), center, List.copyOf(clouds), new HashMap<>()));
    }

    public static void placed(ServerPlayer player, BlockPos pos, Block block) {
        Rescue rescue = RESCUES.get(player);
        if (rescue != null && player.serverLevel() == rescue.level() && rescue.near(pos) && rescue.cloudsRemain()
                && block != ModBlocks.VOID_CLOUD.get())
            rescue.footholds().put(pos.immutable(), block);
    }

    static void observe(ServerPlayer player) {
        Rescue rescue = RESCUES.get(player);
        if (rescue == null) return;
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.getAbilities().flying
                || player.serverLevel() != rescue.level() || !rescue.near(player.blockPosition())) {
            RESCUES.remove(player);
            return;
        }
        rescue.footholds().entrySet().removeIf(entry -> !rescue.level().getBlockState(entry.getKey()).is(entry.getValue()));
        if (rescue.cloudsRemain()) return;
        if (player.onGround()) {
            var support = player.getOnPos();
            var state = rescue.level().getBlockState(support);
            if (state.getBlock() == rescue.footholds().get(support)
                    && !state.getCollisionShape(rescue.level(), support).isEmpty()) {
                CreatureAdvancements.VOID_ESCAPE.award(player);
                RESCUES.remove(player);
                return;
            }
        }
        if (rescue.footholds().isEmpty()) RESCUES.remove(player);
    }
}
