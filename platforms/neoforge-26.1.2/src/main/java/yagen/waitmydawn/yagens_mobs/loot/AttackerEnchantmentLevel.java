package yagen.waitmydawn.yagens_mobs.loot;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.LumenLootContext;

public record AttackerEnchantmentLevel(Holder<Enchantment> enchantment) implements NumberProvider {
    private static final MapCodec<AttackerEnchantmentLevel> CODEC = Enchantment.CODEC.fieldOf("enchantment")
            .xmap(AttackerEnchantmentLevel::new, AttackerEnchantmentLevel::enchantment);
    private static final DeferredRegister<MapCodec<? extends NumberProvider>> PROVIDERS =
            DeferredRegister.create(Registries.LOOT_NUMBER_PROVIDER_TYPE, ModIdentity.ID);

    static {
        PROVIDERS.register("attacker_enchantment_level", () -> CODEC);
    }

    public static void register(IEventBus modBus) {
        PROVIDERS.register(modBus);
    }

    @Override
    public float getFloat(LootContext context) {
        return getInt(context);
    }

    @Override
    public int getInt(LootContext context) {
        return context.getOptionalParameter(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity attacker
                ? EnchantmentHelper.getEnchantmentLevel(enchantment, attacker) + LumenLootContext.looting(context, enchantment)
                : 0;
    }

    @Override
    public MapCodec<? extends NumberProvider> codec() {
        return CODEC;
    }

    @Override
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.ATTACKING_ENTITY);
    }
}
