package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import java.util.UUID;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemEntity.class)
public interface WeaverMealAccess {
    @Accessor("target")
    UUID yagens$getPickupTarget();
}
