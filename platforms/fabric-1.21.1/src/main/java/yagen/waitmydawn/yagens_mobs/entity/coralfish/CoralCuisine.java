package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

final class CoralCuisine {
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final ResourceKey<MobEffect> NOURISHMENT = ResourceKey.create(Registries.MOB_EFFECT,
            ResourceLocation.fromNamespaceAndPath(FARMERS_DELIGHT, "nourishment"));

    private static final Item FISH_ROLL = item("coral_fish_roll", new Item.Properties().food(food(DishNutrition.KELP_FISH_ROLL).fast().build()));
    private static final Item FISH_SOUP = item("tidal_fish_soup",
            new Item.Properties().stacksTo(16).food(food(DishNutrition.TIDAL_FISH_SOUP).usingConvertsTo(Items.BOWL)
                    .effect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 20 * 20), 1F).build()));
    private static final Item SKEWER = item("surf_and_sand_skewer", new Item.Properties().food(food(DishNutrition.SURF_AND_SAND_SKEWER).build()));
    private static final Item SANDWICH = item("coral_fish_sandwich", new Item.Properties().food(food(DishNutrition.CORAL_FISH_SANDWICH).build()));
    private static final Item TOMATO_RICE = item("desert_skate_tomato_rice",
            new Item.Properties().stacksTo(16).food(tomatoRice().build()));

    private CoralCuisine() {}

    static void register() {
        DefaultItemComponentEvents.MODIFY.register(context -> BuiltInRegistries.MOB_EFFECT.getHolder(NOURISHMENT)
                .ifPresent(effect -> context.modify(TOMATO_RICE, builder -> builder.set(DataComponents.FOOD,
                        tomatoRice().effect(new MobEffectInstance(effect, 3 * 60 * 20), 1F).build()))));
    }

    static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(FISH_ROLL);
        output.accept(FISH_SOUP);
        output.accept(SKEWER);
        if (FabricLoader.getInstance().isModLoaded(FARMERS_DELIGHT)) {
            output.accept(SANDWICH);
            output.accept(TOMATO_RICE);
        }
    }

    private static Item item(String path, Item.Properties properties) {
        return Registry.register(BuiltInRegistries.ITEM, CoralFishes.id(path), new Item(properties));
    }

    private static FoodProperties.Builder food(DishNutrition dish) {
        return new FoodProperties.Builder().nutrition(dish.hunger).saturationModifier(dish.saturationModifier());
    }

    private static FoodProperties.Builder tomatoRice() {
        return food(DishNutrition.DESERT_SKATE_TOMATO_RICE).usingConvertsTo(Items.BOWL);
    }
}
