package yagen.waitmydawn.yagens_mobs.entity.weasel;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.jetbrains.annotations.Nullable;

final class WeaselPorts {
    static final boolean REFINED = installed("refinedstorage", "2.0.9");
    private static final boolean IRON = installed("ironchest", "1.21-neoforge-16.0.7");
    private static final boolean BACKPACKS = installed("sophisticatedbackpacks", "3.26.23")
            && installed("sophisticatedcore", "1.5.41");

    private WeaselPorts() {}

    private static boolean installed(String id, String version) {
        return ModList.get().getModContainerById(id).map(mod ->
                mod.getModInfo().getVersion().compareTo(new DefaultArtifactVersion(version)) >= 0).orElse(false);
    }

    static boolean enabled() { return REFINED; }

    static boolean handles(BlockEntity entity) {
        return (IRON || BACKPACKS) && NeoPhysicalStorage.supports(entity)
                || REFINED && NeoRefinedStorage.supports(entity);
    }

    static @Nullable WeaselChests.Site at(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        var entity = level.getBlockEntity(pos);
        if (entity == null || entity.isRemoved()) return null;
        if ((IRON || BACKPACKS) && NeoPhysicalStorage.supports(entity)) return NeoPhysicalStorage.at(level, entity, owner);
        if (REFINED && NeoRefinedStorage.supports(entity)) return NeoRefinedStorage.at(level, entity, owner);
        return null;
    }

    static @Nullable WeaselChests.Kind kind(BlockEntity entity) {
        if (REFINED && NeoRefinedStorage.supports(entity)) return NeoRefinedStorage.kind(entity);
        return null;
    }

    static boolean isRefined(BlockEntity entity) { return REFINED && NeoRefinedStorage.supports(entity); }
    static boolean isCreate(BlockEntity entity) { return false; }
    static boolean isVaultPort(Level level, BlockEntity entity) {
        return false;
    }

    static boolean physical(BlockEntity entity) {
        return (IRON || BACKPACKS) && NeoPhysicalStorage.supports(entity);
    }

    static @Nullable Object externalGroup(ServerLevel level, BlockPos pos) {
        return REFINED ? NeoRefinedStorage.externalGroup(level, pos) : null;
    }

    static void lid(ServerLevel level, BlockPos pos, ServerPlayer owner, boolean open) {
        if ((IRON || BACKPACKS) && level.hasChunkAt(pos)) NeoPhysicalStorage.lid(level.getBlockEntity(pos), owner, open);
    }

    static @Nullable ResourceHandler<ItemResource> handler(ServerLevel level, BlockPos pos, @Nullable Direction side) {
        return level.hasChunkAt(pos) ? level.getCapability(Capabilities.Item.BLOCK, pos, side) : null;
    }

    record Slots(ResourceHandler<ItemResource> handler, boolean read, boolean write,
                 Predicate<ItemStack> allowed) implements WeaselInventory {
        @Override
        public int size() {
            return handler.size();
        }

        @Override
        public boolean replace(int slot, ItemStack expected, ItemStack replacement, boolean simulate) {
            if (!read || !write || !allowed.test(replacement) || !ItemStack.matches(peek(slot), expected)) return false;
            try (var transaction = Transaction.openRoot()) {
                if (!expected.isEmpty()
                        && handler.extract(slot, ItemResource.of(expected), expected.getCount(), transaction) != expected.getCount()) {
                    return false;
                }
                if (!replacement.isEmpty()
                        && handler.insert(slot, ItemResource.of(replacement), replacement.getCount(), transaction) != replacement.getCount()) {
                    return false;
                }
                if (!simulate) transaction.commit();
                return true;
            }
        }

        @Override
        public ItemStack peek(int slot) {
            ItemStack stack = handler.getResource(slot).toStack(handler.getAmountAsInt(slot));
            return allowed.test(stack) ? stack : ItemStack.EMPTY;
        }

        @Override
        public ItemStack take(int slot, int amount, boolean simulate) {
            if (!read || amount <= 0) return ItemStack.EMPTY;
            var stack = peek(slot);
            if (stack.isEmpty()) return ItemStack.EMPTY;
            try (var transaction = Transaction.openRoot()) {
                int count = handler.extract(slot, ItemResource.of(stack), Math.min(amount, stack.getMaxStackSize()), transaction);
                if (!simulate) transaction.commit();
                return stack.copyWithCount(count);
            }
        }

        @Override
        public int insert(int slot, ItemStack stack, int amount, boolean simulate) {
            if (!write || stack.isEmpty() || amount <= 0 || !allowed.test(stack)) return 0;
            try (var transaction = Transaction.openRoot()) {
                int count = handler.insert(slot, ItemResource.of(stack), amount, transaction);
                if (!simulate) transaction.commit();
                return count;
            }
        }
    }
}
