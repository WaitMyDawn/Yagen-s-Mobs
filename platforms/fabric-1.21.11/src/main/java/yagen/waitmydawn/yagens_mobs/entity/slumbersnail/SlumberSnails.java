package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.List;
import java.util.stream.LongStream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class SlumberSnails {
    public static final int SLUMBER_TICKS = 30 * 20;
    public static final EntityType<SlumberSnail> TYPE =
            Registry.register(BuiltInRegistries.ENTITY_TYPE, id("slumber_snail"),
                    EntityType.Builder.of(SlumberSnail::new, MobCategory.CREATURE)
                            .sized(.94F, .79F).eyeHeight(.34F).clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, id("slumber_snail"))));
    public static final EntityType<SporeCloud> CLOUD =
            Registry.register(BuiltInRegistries.ENTITY_TYPE, id("slumber_spore_cloud"),
                    EntityType.Builder.<SporeCloud>of(SporeCloud::new, MobCategory.MISC)
                            .sized(.12F, .12F).clientTrackingRange(8).updateInterval(10).build(ResourceKey.create(Registries.ENTITY_TYPE, id("slumber_spore_cloud"))));
    public static final Holder.Reference<MobEffect> SLUMBER =
            Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("slumber"), new SlumberStatus());
    public static final Holder.Reference<Potion> NORMAL_POTION = registerPotion("slumber", SLUMBER_TICKS);
    public static final Holder.Reference<Potion> LONG_POTION = registerPotion("long_slumber", 2 * SLUMBER_TICKS);
    public static final Item SPORE_BOTTLE = Registry.register(BuiltInRegistries.ITEM, id("slumber_spore_bottle"),
            new Item(new Item.Properties().stacksTo(16).setId(ResourceKey.create(Registries.ITEM, id("slumber_spore_bottle")))));
    public static final SlumberShellItem SHELL = Registry.register(BuiltInRegistries.ITEM, id("slumber_snail_shell"),
            new SlumberShellItem(new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("slumber_snail_shell"))), true));
    public static final SlumberShellItem INACTIVE_SHELL = Registry.register(BuiltInRegistries.ITEM, id("inactive_slumber_snail_shell"),
            new SlumberShellItem(new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("inactive_slumber_snail_shell"))), false));
    public static final Item COOKED_SHELL = Registry.register(BuiltInRegistries.ITEM, id("cooked_slumber_snail_shell"),
            new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("cooked_slumber_snail_shell"))).food(new FoodProperties.Builder().nutrition(8).saturationModifier(.5F).build())));
    static final AttachmentType<SlumberShellSpray> SHELL_USE = AttachmentRegistry.create(id("slumber_shell_use"));
    static final AttachmentType<long[]> RESISTANCE = AttachmentRegistry.create(id("slumber_resistance"),
            builder -> builder.persistent(Codec.LONG_STREAM.xmap(LongStream::toArray, Arrays::stream)));

    private SlumberSnails() {}

    private static Holder.Reference<Potion> registerPotion(String name, int duration) {
        return Registry.registerForHolder(BuiltInRegistries.POTION, id(name),
                new Potion("slumber", new MobEffectInstance(SLUMBER, duration)));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TYPE, SlumberSnail.attributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SlumberSnail::canSpawn);
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.addMix(Potions.AWKWARD, SPORE_BOTTLE, NORMAL_POTION);
            builder.addMix(NORMAL_POTION, Items.REDSTONE, LONG_POTION);
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((target, source, amount) -> SlumberStatus.allowsDamage(source));
        UseItemCallback.EVENT.register(SporeHarvest::useBlock);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> SporeHarvest.useBlock(player, level, hand));
    }

    static boolean canExtinguishBlocks(ServerLevel level, SlumberSnail snail) {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(SHELL);
        output.accept(INACTIVE_SHELL);
        output.accept(COOKED_SHELL);
        output.accept(SPORE_BOTTLE);
        for (var bottle : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
            output.accept(PotionContents.createItemStack(bottle, NORMAL_POTION));
            output.accept(PotionContents.createItemStack(bottle, LONG_POTION));
        }
    }
}
