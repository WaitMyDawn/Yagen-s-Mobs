package yagen.waitmydawn.yagens_mobs.entity.weasel;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jetbrains.annotations.Nullable;
import java.util.Objects;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.StationData;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.VulturePostBlock;
import yagen.waitmydawn.yagens_mobs.compat.SaveTag;

public final class SnowcacheFur extends Item {
    private static final String LABEL = "yagens_mobs:weasel_sort_label";
    private static final String WORKER = "yagens_mobs:weasel_post_worker";
    private static final String MESSAGE = "message.yagens_mobs.snowcache_fur.";

    private static final AttachmentType<CompoundTag> BOX_LABEL = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath("yagens_mobs", "weasel_sort_label"), builder -> builder.persistent(CompoundTag.CODEC));

    public SnowcacheFur(Properties properties) {
        super(properties);
    }

    public static void install() {
        WeaselChests.installPhysicalLabels(SnowcacheFur::readLabel, mob -> {
            if (mob.getRandom().nextInt(50) == 0) {
                if (mob.level() instanceof ServerLevel level) {
                    mob.spawnAtLocation(level, new ItemStack(ModItems.SNOWCACHE_FUR.get()));
                }
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
                                java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        var useKey = Component.keybind("key.use");
        var sneakKey = Component.keybind("key.sneak");
        lines.accept(Component.translatable(MESSAGE + "hint", useKey, sneakKey));
        lines.accept(Component.translatable(MESSAGE + "inspect_hint", useKey, sneakKey));
        if (data(stack).getCompound(WORKER).isPresent()) lines.accept(Component.translatable(MESSAGE + "post_hint", useKey));
    }

    static void selectWorker(ItemStack fur, ServerPlayer owner, SnowcacheWeasel worker) {
        var selected = new CompoundTag();
        SaveTag.putId(selected, "Owner", owner.getUUID());
        SaveTag.putId(selected, "Weasel", worker.getUUID());
        selected.putString("Dimension", worker.level().dimension().identifier().toString());
        selected.putLong("Center", worker.workCenter().asLong());
        CustomData.update(DataComponents.CUSTOM_DATA, fur, tag -> tag.put(WORKER, selected));
        WeaselPlatform.sendStatus(owner, Component.translatable(MESSAGE + "post_worker", worker.getDisplayName(), Component.keybind("key.use")));
    }

    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        var selected = data(stack).getCompoundOrEmpty(WORKER);
        if (state.getBlock() instanceof VulturePostBlock && !selected.isEmpty()) {
            if (context.getPlayer() instanceof ServerPlayer owner && level instanceof ServerLevel server) {
                bindPost(stack, selected, server, owner, state.getValue(VulturePostBlock.UPPER) ? pos.below() : pos);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        var block = level.getBlockEntity(context.getClickedPos());
        if (context.getPlayer() == null || context.getPlayer().isSpectator() || !(level.getBlockState(context.getClickedPos()).getBlock() instanceof ChestBlock)
                && (block == null || !FabricPhysicalStorage.supports(block))) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        var site = WeaselChests.at(server, context.getClickedPos(), player);
        if (site == null || site.routed()) {
            WeaselPlatform.sendStatus(player, Component.translatable(MESSAGE + "unavailable"));
            return InteractionResult.CONSUME;
        }
        InteractionHand other = context.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack sample = player.getItemInHand(other);
        if (sample.isEmpty()) {
            if (player.isShiftKeyDown() && site.label() != null) {
                write(server, site, null);
                WeaselPlatform.sendStatus(player, Component.translatable(MESSAGE + "cleared"));
            } else {
                WeaselPlatform.sendStatus(player, inspect(server, site));
            }
            return InteractionResult.CONSUME;
        }
        WeaselTabs.prepare(server);
        var label = player.isShiftKeyDown()
                ? new WeaselChests.Label(null, WeaselTabs.of(sample))
                : new WeaselChests.Label(sample.getItem(), null);
        if (!Objects.equals(site.label(), label)) {
            write(server, site, label);
            stack.consume(1, player);
        }
        WeaselPlatform.sendStatus(player, Component.translatable(MESSAGE + "set", description(label)));
        return InteractionResult.CONSUME;
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static void bindPost(ItemStack fur, CompoundTag selected, ServerLevel level, ServerPlayer owner, BlockPos column) {
        var data = StationData.get(level);
        var station = data.station(column);
        var id = data.postId(column);
        if (owner.isSpectator() || SaveTag.id(selected, "Owner").filter(owner.getUUID()::equals).isEmpty()
                || SaveTag.id(selected, "Weasel").isEmpty() || selected.getLong("Center").isEmpty()
                || !selected.getStringOr("Dimension", "").equals(level.dimension().identifier().toString())
                || station == null || id == null || !station.isOwnedBy(owner) || !level.mayInteract(owner, column)) {
            WeaselPlatform.sendStatus(owner, Component.translatable(MESSAGE + "post_unavailable"));
            return;
        }
        var workerId = SaveTag.id(selected, "Weasel").orElseThrow();
        var loaded = level.getEntity(workerId);
        if (loaded != null && (!(loaded instanceof SnowcacheWeasel worker) || !worker.isAlive()
                || worker.isBaby() || !worker.isOwnedBy(owner))) {
            WeaselPlatform.sendStatus(owner, Component.translatable(MESSAGE + "post_unavailable"));
            return;
        }
        BlockPos center = loaded instanceof SnowcacheWeasel worker ? worker.workCenter() : BlockPos.of(selected.getLongOr("Center", 0L));
        if (!WeaselPostRun.inRange(center, column)) {
            WeaselPlatform.sendStatus(owner, Component.translatable(MESSAGE + "post_range", ServerConfigs.WEASEL_POST_RANGE.get()));
            return;
        }
        boolean changed = WeaselPostLinks.get(level).bind(owner.getUUID(), workerId, column, id);
        CustomData.update(DataComponents.CUSTOM_DATA, fur, tag -> tag.remove(WORKER));
        if (changed) fur.consume(1, owner);
        if (loaded instanceof SnowcacheWeasel worker) worker.postRun().recheckBinding();
        WeaselPlatform.sendStatus(owner, Component.translatable(MESSAGE + "post_linked", station.label()));
    }

    private static Component description(WeaselChests.Label label) {
        if (label.item() != null) return new ItemStack(label.item()).getHoverName();
        return tabDescription(label.tab());
    }

    private static Component inspect(ServerLevel level, WeaselChests.Site site) {
        if (site.label() != null) return Component.translatable(MESSAGE + "set", description(site.label()));
        WeaselTabs.prepare(level);
        var tab = site.category();
        return tab == null ? Component.translatable(MESSAGE + "empty")
                : Component.translatable(MESSAGE + "automatic", tabDescription(tab));
    }

    private static Component tabDescription(Identifier id) {
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(id);
        return tab == null ? Component.translatable(MESSAGE + "uncategorized") : tab.getDisplayName();
    }

    private static @Nullable WeaselChests.Label readLabel(ServerLevel level, WeaselChests.Site site) {
        BlockEntity entity = level.getBlockEntity(site.pos());
        if (entity == null) return null;
        ItemStack backpack = FabricPhysicalStorage.backpackStack(entity);
        if (!backpack.isEmpty()) {
            return decode(backpack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(LABEL));
        }
        CompoundTag label = entity.getAttached(BOX_LABEL);
        if (label == null) {
            BlockEntity other = otherHalf(level, site.pos());
            if (other != null) label = other.getAttached(BOX_LABEL);
        }
        return label == null ? null : decode(label);
    }

    private static @Nullable WeaselChests.Label decode(CompoundTag tag) {
        String itemName = tag.getStringOr("Item", "");
        if (!itemName.isEmpty()) {
            var id = Identifier.tryParse(itemName);
            return id == null ? null : BuiltInRegistries.ITEM.get(id)
                    .map(item -> new WeaselChests.Label(item.value(), null)).orElse(null);
        }
        String tabName = tag.getStringOr("Tab", "");
        var tab = tabName.isEmpty() ? null : Identifier.tryParse(tabName);
        return tab == null ? null : new WeaselChests.Label(null, tab);
    }

    private static void write(ServerLevel level, WeaselChests.Site site, @Nullable WeaselChests.Label label) {
        BlockEntity entity = level.getBlockEntity(site.pos());
        if (entity == null) return;
        CompoundTag encoded = new CompoundTag();
        if (label != null) {
            if (label.item() != null) encoded.putString("Item", BuiltInRegistries.ITEM.getKey(label.item()).toString());
            else encoded.putString("Tab", label.tab().toString());
        }
        ItemStack backpack = FabricPhysicalStorage.backpackStack(entity);
        if (!backpack.isEmpty()) {
            // The wrapped stack follows a backpack when it is picked up and placed elsewhere.
            CustomData.update(DataComponents.CUSTOM_DATA, backpack, tag -> setLabel(tag, encoded));
            entity.setChanged();
            return;
        }
        setBoxLabel(entity, encoded);
        entity.setChanged();
        BlockEntity other = otherHalf(level, site.pos());
        if (other != null) {
            setBoxLabel(other, encoded);
            other.setChanged();
        }
    }

    private static void setBoxLabel(BlockEntity entity, CompoundTag encoded) {
        if (encoded.isEmpty()) entity.removeAttached(BOX_LABEL);
        else entity.setAttached(BOX_LABEL, encoded.copy());
    }

    private static void setLabel(CompoundTag data, CompoundTag encoded) {
        if (encoded.isEmpty()) data.remove(LABEL);
        else data.put(LABEL, encoded.copy());
    }

    private static @Nullable BlockEntity otherHalf(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            return level.getBlockEntity(pos.relative(ChestBlock.getConnectedDirection(state)));
        }
        return null;
    }
}
