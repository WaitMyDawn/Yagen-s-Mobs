package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlates;

@Mixin(ItemRenderer.class)
abstract class ServingPlateItemRender {
    @Unique private boolean yagensMobs$renderingPlateFood;

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void yagensMobs$renderPlateFood(ItemStack plate, ItemDisplayContext context, boolean leftHand,
                                           PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                           BakedModel model, CallbackInfo ci) {
        if (yagensMobs$renderingPlateFood || !plate.is(ServingPlates.ITEM.get())) return;
        ItemStack food = yagensMobs$topPortion(plate);
        if (food.isEmpty() || food.is(ServingPlates.ITEM.get())) return;

        // The vanilla renderer has already applied the plate's display transform and block-space origin.
        yagensMobs$renderingPlateFood = true;
        pose.pushPose();
        try {
            pose.translate(.5F, .185F, .5F);
            pose.mulPose(Axis.XP.rotationDegrees(-67));
            pose.scale(.60F, .60F, .60F);
            ((ItemRenderer) (Object) this).renderStatic(food, ItemDisplayContext.GUI, light, overlay,
                    pose, buffers, Minecraft.getInstance().level, 0);
        } finally {
            pose.popPose();
            yagensMobs$renderingPlateFood = false;
        }
    }

    @Unique
    private static ItemStack yagensMobs$topPortion(ItemStack plate) {
        CompoundTag contents = BlockItem.getBlockEntityData(plate);
        if (contents == null) return ItemStack.EMPTY;
        var saved = contents.getList("Items", Tag.TAG_COMPOUND);
        CompoundTag top = null;
        int highestSlot = -1;
        for (int index = 0; index < saved.size(); index++) {
            CompoundTag entry = saved.getCompound(index);
            int slot = entry.getByte("Slot");
            if (slot > highestSlot && slot < 9) {
                highestSlot = slot;
                top = entry;
            }
        }
        return top == null ? ItemStack.EMPTY : ItemStack.of(top);
    }
}
