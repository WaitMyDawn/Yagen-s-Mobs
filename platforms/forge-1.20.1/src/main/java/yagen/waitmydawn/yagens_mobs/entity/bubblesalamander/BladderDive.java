package yagen.waitmydawn.yagens_mobs.entity.bubblesalamander;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

public final class BladderDive {
    private static final int MIN_CELLS = 8;
    private static final Map<ServerPlayer, Dive> DIVES = new WeakHashMap<>();

    private static final class Dive {
        final ServerLevel level;
        final ArrayList<BlockPos> path = new ArrayList<>();
        final Map<BlockPos, Integer> indices = new HashMap<>();
        @Nullable BlockPos water;
        boolean neededAir;
        boolean recoveredAir;

        Dive(ServerLevel level) {
            this.level = level;
        }

        void clearRoute() {
            path.clear();
            indices.clear();
            recoveredAir = false;
        }

        boolean enter(BlockPos pos) {
            if (path.isEmpty()) {
                if (water == null || water.distManhattan(pos) != 1) return false;
            } else if (path.get(path.size() - 1).equals(pos)) {
                return true;
            } else if (path.get(path.size() - 1).distManhattan(pos) != 1) {
                return false;
            }
            int index = indices.getOrDefault(pos, path.size());
            if (index == path.size()) {
                indices.put(pos, index);
                path.add(pos);
            } else {
                // Return trips shorten the traversed route, so a loop back to the inlet cannot count.
                while (path.size() > index + 1) indices.remove(path.remove(path.size() - 1));
            }
            return true;
        }
    }

    private BladderDive() {}

    public static void observe(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.getAbilities().flying
                || !player.isEyeInFluid(FluidTags.WATER)) {
            DIVES.remove(player);
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos cell = BlockPos.containing(player.getEyePosition());
        Dive dive = DIVES.get(player);
        if (dive == null || dive.level != level) {
            dive = new Dive(level);
            DIVES.put(player, dive);
        }
        if (AirBladderBlock.connects(level.getBlockState(cell))) {
            if (!dive.enter(cell)) {
                DIVES.remove(player);
                return;
            }
            boolean fullAir = player.getAirSupply() >= player.getMaxAirSupply();
            dive.neededAir |= !fullAir;
            dive.recoveredAir |= dive.neededAir && fullAir;
        } else {
            if (dive.path.size() >= MIN_CELLS && dive.recoveredAir && !cell.equals(dive.water)
                    && dive.path.get(dive.path.size() - 1).distManhattan(cell) == 1) {
                CreatureAdvancements.BLADDER_DIVE.award(player);
            }
            dive.water = cell;
            dive.clearRoute();
            dive.neededAir = player.getAirSupply() < player.getMaxAirSupply();
        }
    }
}
