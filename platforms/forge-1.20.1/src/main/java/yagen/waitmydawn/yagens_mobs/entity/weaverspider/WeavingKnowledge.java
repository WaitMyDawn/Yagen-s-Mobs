package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.function.Supplier;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import yagen.waitmydawn.yagens_mobs.registries.PotionMix;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class WeavingKnowledge extends MobEffect {
    private static final String ID = "weaving_knowledge";
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ModIdentity.ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(ForgeRegistries.POTIONS, ModIdentity.ID);
    static final RegistryObject<WeavingKnowledge> EFFECT = EFFECTS.register(ID, WeavingKnowledge::new);
    static final RegistryObject<Potion> NORMAL = potion(ID, 180, 0);
    static final RegistryObject<Potion> LONG = potion("long_" + ID, 480, 0);
    static final RegistryObject<Potion> STRONG = potion("strong_" + ID, 90, 1);
    private static final ThreadLocal<Integer> TABLE_BONUS = new ThreadLocal<>();

    private WeavingKnowledge() {
        super(MobEffectCategory.BENEFICIAL, 0x9B6DCA);
    }

    private static RegistryObject<Potion> potion(String key, int seconds, int amplifier) {
        return POTIONS.register(key, () -> new Potion(ID, new MobEffectInstance(EFFECT.get(), seconds * 20, amplifier)));
    }

    static void register(IEventBus bus) {
        EFFECTS.register(bus);
        POTIONS.register(bus);
        bus.addListener(WeavingKnowledge::brewing);
        MinecraftForge.EVENT_BUS.addListener(WeavingKnowledge::refreshTable);
    }

    private static void brewing(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            PotionMix.register(Potions.AWKWARD, NORMAL.get(), WeaverSpiders.LIMB.get());
            PotionMix.register(NORMAL.get(), LONG.get(), Items.REDSTONE);
            PotionMix.register(NORMAL.get(), STRONG.get(), Items.GLOWSTONE_DUST);
        });
    }

    private static void refreshTable(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.containerMenu instanceof Menu menu) {
            menu.yagens$refreshWeavingBonus();
        }
    }

    public interface Menu {
        void yagens$refreshWeavingBonus();
    }

    public static int bonus(Player player) {
        var effect = player.getEffect(EFFECT.get());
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
