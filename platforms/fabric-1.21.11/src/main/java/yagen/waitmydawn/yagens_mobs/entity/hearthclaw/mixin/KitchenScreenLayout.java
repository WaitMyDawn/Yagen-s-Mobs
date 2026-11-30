package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface KitchenScreenLayout {
    @Accessor("leftPos") int yagens$leftPos();
    @Accessor("topPos") int yagens$topPos();
    @Accessor("imageWidth") int yagens$imageWidth();
    @Accessor("imageHeight") int yagens$imageHeight();
}
