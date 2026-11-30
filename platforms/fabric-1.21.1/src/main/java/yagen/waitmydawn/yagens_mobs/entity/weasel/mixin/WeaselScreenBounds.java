package yagen.waitmydawn.yagens_mobs.entity.weasel.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface WeaselScreenBounds {
    @Accessor("leftPos") int yagensMobs$left();
    @Accessor("topPos") int yagensMobs$top();
    @Accessor("imageWidth") int yagensMobs$width();
    @Accessor("imageHeight") int yagensMobs$height();
}
