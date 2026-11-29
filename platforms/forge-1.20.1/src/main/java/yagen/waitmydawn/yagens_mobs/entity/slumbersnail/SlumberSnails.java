package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class SlumberSnails {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ModIdentity.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ModIdentity.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ModIdentity.ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(ForgeRegistries.POTIONS, ModIdentity.ID);
    public static final int SLUMBER_TICKS = 30 * 20;
    public static final RegistryObject<EntityType<SlumberSnail>> TYPE =
            ENTITIES.register("slumber_snail", () -> EntityType.Builder.of(SlumberSnail::new, MobCategory.CREATURE)
                    .sized(.94F, .79F).clientTrackingRange(8).build(id("slumber_snail").toString()));
    public static final RegistryObject<EntityType<SporeCloud>> CLOUD =
            ENTITIES.register("slumber_spore_cloud", () -> EntityType.Builder.<SporeCloud>of(SporeCloud::new, MobCategory.MISC)
                    .sized(.12F, .12F).clientTrackingRange(8).updateInterval(10).build(id("slumber_spore_cloud").toString()));
    public static final RegistryObject<SlumberStatus> SLUMBER = EFFECTS.register("slumber", SlumberStatus::new);
    public static final RegistryObject<Potion> NORMAL_POTION =
            POTIONS.register("slumber", () -> new Potion("slumber", new MobEffectInstance(SLUMBER.get(), SLUMBER_TICKS)));
    public static final RegistryObject<Potion> LONG_POTION =
            POTIONS.register("long_slumber", () -> new Potion("slumber", new MobEffectInstance(SLUMBER.get(), 2 * SLUMBER_TICKS)));
    public static final RegistryObject<SlumberShellItem> SHELL = ITEMS.register("slumber_snail_shell",
            () -> new SlumberShellItem(new Item.Properties().stacksTo(1), true));
    public static final RegistryObject<SlumberShellItem> INACTIVE_SHELL = ITEMS.register("inactive_slumber_snail_shell",
            () -> new SlumberShellItem(new Item.Properties().stacksTo(1), false));
    public static final RegistryObject<Item> COOKED_SHELL = ITEMS.register("cooked_slumber_snail_shell",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationMod(.5F).build())));
    private static final List<Item> POTION_BOTTLES = List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);

    private SlumberSnails() {}

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ModIdentity.ID, path);
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        POTIONS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), SlumberSnail.attributes().build()));
        modBus.addListener((SpawnPlacementRegisterEvent event) -> event.register(TYPE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SlumberSnail::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE));
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            BrewingRecipeRegistry.addRecipe(new PotionMix(Potions.AWKWARD, ModItems.SLUMBER_SPORE_BOTTLE.get(), NORMAL_POTION.get()));
            BrewingRecipeRegistry.addRecipe(new PotionMix(NORMAL_POTION.get(), Items.REDSTONE, LONG_POTION.get()));
        }));
        MinecraftForge.EVENT_BUS.addListener((LivingAttackEvent event) -> {
            if (!SlumberStatus.allowsDamage(event.getSource())) event.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener(SporeHarvest::useItem);
        MinecraftForge.EVENT_BUS.addListener(SporeHarvest::useBlock);
    }

    static boolean canExtinguishBlocks(ServerLevel level, SlumberSnail snail) {
        return ForgeEventFactory.getMobGriefingEvent(level, snail);
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(SHELL.get());
        output.accept(INACTIVE_SHELL.get());
        output.accept(COOKED_SHELL.get());
        for (Item bottle : POTION_BOTTLES) {
            output.accept(PotionUtils.setPotion(new ItemStack(bottle), NORMAL_POTION.get()));
            output.accept(PotionUtils.setPotion(new ItemStack(bottle), LONG_POTION.get()));
        }
    }

    private record PotionMix(Potion input, Item reagent, Potion result) implements IBrewingRecipe {
        @Override
        public boolean isInput(ItemStack stack) {
            return POTION_BOTTLES.contains(stack.getItem()) && PotionUtils.getPotion(stack) == input;
        }

        @Override
        public boolean isIngredient(ItemStack stack) {
            return stack.is(reagent);
        }

        @Override
        public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
            return isInput(input) && isIngredient(ingredient)
                    ? PotionUtils.setPotion(new ItemStack(input.getItem()), result) : ItemStack.EMPTY;
        }
    }
}

