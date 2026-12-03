package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class WeavingKnowledge extends MobEffect {
    private static final String ID = "weaving_knowledge";
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ModIdentity.ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, ModIdentity.ID);
    static final DeferredHolder<MobEffect, WeavingKnowledge> EFFECT = EFFECTS.register(ID, WeavingKnowledge::new);
    static final DeferredHolder<Potion, Potion> NORMAL = potion(ID, 180, 0);
    static final DeferredHolder<Potion, Potion> LONG = potion("long_" + ID, 480, 0);
    static final DeferredHolder<Potion, Potion> STRONG = potion("strong_" + ID, 90, 1);
    private static final ThreadLocal<Integer> TABLE_BONUS = new ThreadLocal<>();

    private WeavingKnowledge() {
        super(MobEffectCategory.BENEFICIAL, 0x9B6DCA);
    }

    private static DeferredHolder<Potion, Potion> potion(String key, int seconds, int amplifier) {
        return POTIONS.register(key, () -> new Potion(ID, new MobEffectInstance(EFFECT, seconds * 20, amplifier)));
    }

    static void register(IEventBus bus) {
        EFFECTS.register(bus);
        POTIONS.register(bus);
        NeoForge.EVENT_BUS.addListener(WeavingKnowledge::brewing);
        NeoForge.EVENT_BUS.addListener(WeavingKnowledge::refreshTable);
    }

    private static void brewing(RegisterBrewingRecipesEvent event) {
        var builder = event.getBuilder();
        builder.addMix(Potions.AWKWARD, WeaverSpiders.LIMB.get(), NORMAL);
        builder.addMix(NORMAL, Items.REDSTONE, LONG);
        builder.addMix(NORMAL, Items.GLOWSTONE_DUST, STRONG);
    }

    private static void refreshTable(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.containerMenu instanceof Menu menu) {
            menu.yagens$refreshWeavingBonus();
        }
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
