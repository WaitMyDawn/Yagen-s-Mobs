package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class CoralCuisine {
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final ResourceKey<MobEffect> NOURISHMENT = ResourceKey.create(Registries.MOB_EFFECT,
            ResourceLocation.fromNamespaceAndPath(FARMERS_DELIGHT, "nourishment"));
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);

    private static final DeferredItem<Item> FISH_ROLL = ITEMS.registerSimpleItem("coral_fish_roll",
            new Item.Properties().food(food(DishNutrition.KELP_FISH_ROLL).fast().build()));
    private static final DeferredItem<Item> FISH_SOUP = ITEMS.registerSimpleItem("tidal_fish_soup",
            new Item.Properties().stacksTo(16).food(food(DishNutrition.TIDAL_FISH_SOUP).usingConvertsTo(Items.BOWL)
                    .effect(() -> new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 20 * 20), 1F).build()));
    private static final DeferredItem<Item> SKEWER = ITEMS.registerSimpleItem("surf_and_sand_skewer",
            new Item.Properties().food(food(DishNutrition.SURF_AND_SAND_SKEWER).build()));
    private static final DeferredItem<Item> SANDWICH = ITEMS.registerSimpleItem("coral_fish_sandwich",
            new Item.Properties().food(food(DishNutrition.CORAL_FISH_SANDWICH).build()));
    private static final DeferredItem<Item> TOMATO_RICE = ITEMS.registerSimpleItem("desert_skate_tomato_rice",
            new Item.Properties().stacksTo(16).food(tomatoRice().build()));

    private CoralCuisine() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(CoralCuisine::addCreativeItems);
        bus.addListener(CoralCuisine::addNourishment);
    }

    private static FoodProperties.Builder food(DishNutrition dish) {
        return new FoodProperties.Builder().nutrition(dish.hunger).saturationModifier(dish.saturationModifier());
    }

    private static FoodProperties.Builder tomatoRice() {
        return food(DishNutrition.DESERT_SKATE_TOMATO_RICE).usingConvertsTo(Items.BOWL);
    }

    private static void addNourishment(ModifyDefaultComponentsEvent event) {
        BuiltInRegistries.MOB_EFFECT.getHolder(NOURISHMENT).ifPresent(effect ->
                event.modify(TOMATO_RICE, patch -> patch.set(DataComponents.FOOD, tomatoRice()
                        .effect(() -> new MobEffectInstance(effect, 3 * 60 * 20), 1F).build())));
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(ModItems.YAGENS_MOBS.getKey())) return;
        event.accept(FISH_ROLL.get());
        event.accept(FISH_SOUP.get());
        event.accept(SKEWER.get());
        if (ModList.get().isLoaded(FARMERS_DELIGHT)) {
            event.accept(SANDWICH.get());
            event.accept(TOMATO_RICE.get());
        }
    }
}
