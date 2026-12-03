package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class WeavingKnowledge extends MobEffect {
    private static final String ID = "weaving_knowledge";
    static final Holder.Reference<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, ID), new WeavingKnowledge());
    static final Holder.Reference<Potion> NORMAL = potion(ID, 180, 0);
    static final Holder.Reference<Potion> LONG = potion("long_" + ID, 480, 0);
    static final Holder.Reference<Potion> STRONG = potion("strong_" + ID, 90, 1);
    private static final ThreadLocal<Integer> TABLE_BONUS = new ThreadLocal<>();

    private WeavingKnowledge() {
        super(MobEffectCategory.BENEFICIAL, 0x9B6DCA);
    }

    private static Holder.Reference<Potion> potion(String key, int seconds, int amplifier) {
        return Registry.registerForHolder(BuiltInRegistries.POTION, ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, key),
                new Potion(ID, new MobEffectInstance(EFFECT, seconds * 20, amplifier)));
    }

    static void register() {
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.addMix(Potions.AWKWARD, WeaverSpiders.LIMB, NORMAL);
            builder.addMix(NORMAL, Items.REDSTONE, LONG);
            builder.addMix(NORMAL, Items.GLOWSTONE_DUST, STRONG);
        });
        ServerTickEvents.END_WORLD_TICK.register(level -> level.players().forEach(player -> {
            if (player.containerMenu instanceof Menu menu) menu.yagens$refreshWeavingBonus();
        }));
    }

    public interface Menu {
        void yagens$refreshWeavingBonus();
    }

    public static int bonus(Player player) {
        var effect = player.getEffect(EFFECT);
        return effect == null ? 0 : 5 * (effect.getAmplifier() + 1);
    }

    public static <T> T fromTable(Player player, Supplier<T> action) {
        var previous = TABLE_BONUS.get();
        TABLE_BONUS.set(bonus(player));
        try {
            return action.get();
        } finally {
            if (previous == null) TABLE_BONUS.remove();
            else TABLE_BONUS.set(previous);
        }
    }

    public static int boostLevel(int level) {
        var bonus = TABLE_BONUS.get();
        return bonus == null ? level : (int) Math.min((long) level + bonus, Integer.MAX_VALUE);
    }
}
