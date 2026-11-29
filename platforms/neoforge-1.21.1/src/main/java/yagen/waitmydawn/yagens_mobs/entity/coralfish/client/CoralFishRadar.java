package yagen.waitmydawn.yagens_mobs.entity.coralfish.client;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFish;

public final class CoralFishRadar {
    private CoralFishRadar() {}

    /** Xaero resolves this method from the radar icon definition. */
    public static Object radarVariant(ResourceLocation texture, EntityRenderer<?> renderer, Entity entity) {
        return entity instanceof CoralFish fish ? fish.variant().id() : "default";
    }
}
