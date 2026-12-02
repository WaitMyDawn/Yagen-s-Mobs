package yagen.waitmydawn.yagens_mobs.entity.velocipod;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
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
            tag.putUUID(SOURCE, pod.getUUID());
            if (pod.hasCustomName()) tag.putString(NAME, pod.getName().getString());
            else tag.remove(NAME);
        });
    }

    private static CompoundTag identity(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        return player.isCreative() && player.isSecondaryUseActive()
                ? new InteractionResultHolder<>(clearRecord(player, stack), stack)
                : InteractionResultHolder.pass(stack);
    }

    static InteractionResult creativeInteraction(ItemStack stack, Player player, Velocipod pod) {
        if (!player.isCreative() || !(stack.getItem() instanceof VelocipodWingCase || stack.getItem() instanceof Whistle)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) return clearRecord(player, stack);
        if (identity(stack).hasUUID(SOURCE)) return InteractionResult.PASS;
        if (!pod.level().isClientSide()) {
            record(stack, pod);
            player.displayClientMessage(Component.translatable("tooltip.yagens_mobs.velocipod_source", pod.getDisplayName()), true);
        }
        return InteractionResult.sidedSuccess(pod.level().isClientSide());
    }

    private static InteractionResult clearRecord(Player player, ItemStack stack) {
        if (!player.level().isClientSide()) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.remove(SOURCE);
                tag.remove(NAME);
            });
            player.displayClientMessage(Component.translatable("tooltip.yagens_mobs.velocipod_unbound"), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var data = identity(stack);
        if (data.hasUUID(SOURCE)) {
            String id = data.getUUID(SOURCE).toString().substring(0, 8);
            String name = data.getString(NAME);
            Component source = name.isEmpty() ? Component.literal(id) : Component.literal(name + " · " + id);
            tooltip.add(Component.translatable("tooltip.yagens_mobs.velocipod_source", source).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.yagens_mobs.velocipod_unbound").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class Whistle extends Item {
        public Whistle(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            ModItems.VELOCIPOD_WING_CASE.get().appendHoverText(stack, context, tooltip, flag);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (player.isCreative() && player.isSecondaryUseActive()) {
                return new InteractionResultHolder<>(clearRecord(player, stack), stack);
            }
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer owner)) {
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            var data = identity(stack);
            UUID source = data.hasUUID(SOURCE) ? data.getUUID(SOURCE) : null;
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
                    owner.getCooldowns().addCooldown(this, 34);
                    owner.displayClientMessage(Component.translatable(command, pod.getDisplayName()), true);
                    return InteractionResultHolder.consume(stack);
                }
                feedback = "message.yagens_mobs.velocipod_whistle_busy";
            }
            owner.displayClientMessage(Component.translatable(feedback), true);
            return InteractionResultHolder.fail(stack);
        }
    }

    public static final class WhistleRecipe extends ShapelessRecipe {
        public WhistleRecipe(CraftingBookCategory category) {
            super("", category, new ItemStack(ModItems.VELOCIPOD_WHISTLE.get()), NonNullList.of(Ingredient.EMPTY,
                    Ingredient.of(ModItems.VELOCIPOD_WING_CASE.get()), Ingredient.of(Items.IRON_INGOT)));
        }

        private static ItemStack wingCase(CraftingInput input) {
            if (input.ingredientCount() != 2) return ItemStack.EMPTY;
            ItemStack wing = ItemStack.EMPTY;
            boolean iron = false;
            for (var item : input.items()) {
                if (item.is(Items.IRON_INGOT)) iron = true;
                if (item.is(ModItems.VELOCIPOD_WING_CASE.get()) && identity(item).hasUUID(SOURCE)) wing = item;
            }
            return iron ? wing : ItemStack.EMPTY;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return !wingCase(input).isEmpty();
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            var wing = wingCase(input);
            if (wing.isEmpty()) return ItemStack.EMPTY;
            var result = new ItemStack(ModItems.VELOCIPOD_WHISTLE.get());
            result.set(DataComponents.CUSTOM_DATA, wing.get(DataComponents.CUSTOM_DATA));
            return result;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModItems.VELOCIPOD_WHISTLE_RECIPE.get();
        }
    }
}
