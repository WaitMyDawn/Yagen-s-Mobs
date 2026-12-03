package yagen.waitmydawn.yagens_mobs.entity.velocipod;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import yagen.waitmydawn.yagens_mobs.compat.SaveTag;
import yagen.waitmydawn.yagens_mobs.registries.CreatureCue;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class VelocipodWingCase extends Item {
    private static final String SOURCE = "VelocipodSource";
    private static final String NAME = "VelocipodName";

    public VelocipodWingCase(Properties properties) {
        super(properties);
    }

    static ItemStack from(Velocipod pod) {
        var wing = new ItemStack(ModItems.VELOCIPOD_WING_CASE.get());
        record(wing, pod);
        return wing;
    }

    private static void record(ItemStack stack, Velocipod pod) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            SaveTag.putId(tag, SOURCE, pod.getUUID());
            if (pod.hasCustomName()) tag.putString(NAME, pod.getName().getString());
            else tag.remove(NAME);
        });
    }

    private static CompoundTag identity(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return player.isCreative() && player.isSecondaryUseActive()
                ? clearRecord(player, player.getItemInHand(hand)) : InteractionResult.PASS;
    }

    static InteractionResult creativeInteraction(ItemStack stack, Player player, Velocipod pod) {
        if (!player.isCreative() || !(stack.getItem() instanceof VelocipodWingCase || stack.getItem() instanceof Whistle)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) return clearRecord(player, stack);
        if (SaveTag.id(identity(stack), SOURCE).isPresent()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            record(stack, pod);
            overlay(serverPlayer, Component.translatable("tooltip.yagens_mobs.velocipod_source", pod.getDisplayName()));
        }
        return player.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    private static InteractionResult clearRecord(Player player, ItemStack stack) {
        if (player instanceof ServerPlayer serverPlayer) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.remove(SOURCE);
                tag.remove(NAME);
            });
            overlay(serverPlayer, Component.translatable("tooltip.yagens_mobs.velocipod_unbound"));
        }
        return player.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    static void overlay(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        appendSource(stack, lines);
    }

    private static void appendSource(ItemStack stack, Consumer<Component> lines) {
        var data = identity(stack);
        var sourceId = SaveTag.id(data, SOURCE);
        if (sourceId.isPresent()) {
            String id = sourceId.orElseThrow().toString().substring(0, 8);
            String name = data.getStringOr(NAME, "");
            Component source = Component.literal(name.isEmpty() ? id : name + " · " + id);
            lines.accept(Component.translatable("tooltip.yagens_mobs.velocipod_source", source).withStyle(ChatFormatting.GRAY));
        } else {
            lines.accept(Component.translatable("tooltip.yagens_mobs.velocipod_unbound").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class Whistle extends Item {
        public Whistle(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                    Consumer<Component> lines, TooltipFlag flag) {
            appendSource(stack, lines);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (player.isCreative() && player.isSecondaryUseActive()) return clearRecord(player, stack);
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer owner)) {
                return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
            }

            var source = SaveTag.id(identity(stack), SOURCE).orElse(null);
            String feedback;
            if (source == null) {
                feedback = "tooltip.yagens_mobs.velocipod_unbound";
            } else if (!(server.getEntity(source) instanceof Velocipod pod) || !pod.isAlive()
                    || pod.distanceToSqr(owner) > Velocipod.RECALL_RANGE_SQUARED
                    || !server.isPositionEntityTicking(pod.blockPosition())) {
                feedback = "message.yagens_mobs.velocipod_whistle_unavailable";
            } else if (!pod.isOwnedBy(owner)) {
                feedback = "message.yagens_mobs.velocipod_whistle_owner";
            } else {
                String command = null;
                if (owner.getVehicle() == pod || pod.hasWhistleHover()) {
                    command = pod.toggleWhistleHover() ? "message.yagens_mobs.velocipod_hover_armed"
                            : "message.yagens_mobs.velocipod_hover_released";
                } else if (pod.recallTo(owner)) {
                    command = "message.yagens_mobs.velocipod_whistle_called";
                }
                if (command != null) {
                    server.playSound(null, owner, CreatureCue.VELOCIPOD_WHISTLE.orElse(SoundEvents.NOTE_BLOCK_FLUTE.value()),
                            SoundSource.PLAYERS, .85F, 1F);
                    owner.getCooldowns().addCooldown(stack, 34);
                    overlay(owner, Component.translatable(command, pod.getDisplayName()));
                    return InteractionResult.CONSUME;
                }
                feedback = "message.yagens_mobs.velocipod_whistle_busy";
            }
            overlay(owner, Component.translatable(feedback));
            return InteractionResult.FAIL;
        }
    }

    static ItemStack boundWingCase(CraftingInput input) {
        if (input.ingredientCount() != 2) return ItemStack.EMPTY;
        ItemStack wing = ItemStack.EMPTY;
        boolean iron = false;
        for (var item : input.items()) {
            if (item.is(Items.IRON_INGOT)) iron = true;
            if (item.is(ModItems.VELOCIPOD_WING_CASE.get()) && SaveTag.id(identity(item), SOURCE).isPresent()) wing = item;
        }
        return iron ? wing : ItemStack.EMPTY;
    }

    static ItemStack assembleWhistle(CraftingInput input) {
        var wing = boundWingCase(input);
        if (wing.isEmpty()) return ItemStack.EMPTY;
        var result = new ItemStack(ModItems.VELOCIPOD_WHISTLE.get());
        result.set(DataComponents.CUSTOM_DATA, wing.get(DataComponents.CUSTOM_DATA));
        return result;
    }
}
