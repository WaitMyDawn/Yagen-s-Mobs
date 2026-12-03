package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;

final class WeaverBrewing {
    private WeaverBrewing() {}

    static void register() {
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.addMix(Potions.AWKWARD, WeaverSpiders.LIMB, WeavingKnowledge.NORMAL);
            builder.addMix(WeavingKnowledge.NORMAL, Items.REDSTONE, WeavingKnowledge.LONG);
            builder.addMix(WeavingKnowledge.NORMAL, Items.GLOWSTONE_DUST, WeavingKnowledge.STRONG);
        });
    }
}
