package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeavingKnowledge;

@Mixin(EnchantmentMenu.class)
abstract class WeavingKnowledgeTable implements WeavingKnowledge.Menu {
    @Shadow @Final private Container enchantSlots;
    @Unique private Player yagens$enchanter;
    @Unique private int yagens$displayedBonus;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"))
    private void yagens$rememberEnchanter(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        yagens$enchanter = inventory.player;
    }

    @Inject(method = "slotsChanged", at = @At("HEAD"))
    private void yagens$rememberPreviewBonus(Container inventory, CallbackInfo ci) {
        if (inventory == enchantSlots && yagens$enchanter != null) yagens$displayedBonus = WeavingKnowledge.bonus(yagens$enchanter);
    }

    @Override
    public void yagens$refreshWeavingBonus() {
        if (yagens$enchanter != null && yagens$displayedBonus != WeavingKnowledge.bonus(yagens$enchanter)) {
            ((EnchantmentMenu) (Object) this).slotsChanged(enchantSlots);
        }
    }

    // Preview and commit both enter this call. Loot and other users of selectEnchantment have no table context.
    @WrapOperation(method = "getEnchantmentList", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;selectEnchantment(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;ILjava/util/stream/Stream;)Ljava/util/List;"))
    private List<EnchantmentInstance> yagens$applyTableBonus(RandomSource random, ItemStack stack, int level,
                                                            Stream<Holder<Enchantment>> pool,
                                                            Operation<List<EnchantmentInstance>> original) {
        return WeavingKnowledge.fromTable(yagens$enchanter, () -> original.call(random, stack, level, pool));
    }
}
