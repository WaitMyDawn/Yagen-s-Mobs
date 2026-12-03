package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class CoralCuisine {
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final Identifier NOURISHMENT = Identifier.fromNamespaceAndPath(FARMERS_DELIGHT, "nourishment");

    private static final Item FISH_ROLL = item("coral_fish_roll", new Item.Properties().food(food(5, 3),
            Consumables.defaultFood().consumeSeconds(.8F).build()));
    private static final Item FISH_SOUP = item("tidal_fish_soup", new Item.Properties().stacksTo(16)
            .usingConvertsTo(Items.BOWL).food(food(7, 6), Consumables.defaultFood()
                    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 400))).build()));
    private static final Item SKEWER = item("surf_and_sand_skewer", new Item.Properties().food(food(9, 8)));
    private static final Item SANDWICH = item("coral_fish_sandwich", new Item.Properties().food(food(10, 8)));
    private static final Item TOMATO_RICE = item("desert_skate_tomato_rice", new Item.Properties().stacksTo(16)
            .usingConvertsTo(Items.BOWL).food(food(12, 10)));

    private CoralCuisine() {}

    private static Item item(String name, Item.Properties properties) {
        var id = CoralFishes.id(name);
        return Registry.register(BuiltInRegistries.ITEM, id,
                new Item(properties.setId(ResourceKey.create(Registries.ITEM, id))));
    }

    private static FoodProperties food(int hunger, float saturation) {
        return new FoodProperties.Builder().nutrition(hunger).saturationModifier(saturation / (2 * hunger)).build();
    }

    static void register() {
        // The default-component event runs after entrypoints, so Nourishment is available regardless of mod initialization order.
        DefaultItemComponentEvents.MODIFY.register(context ->
                BuiltInRegistries.MOB_EFFECT.get(NOURISHMENT).ifPresent(effect ->
                        context.modify(TOMATO_RICE, builder -> builder.set(DataComponents.CONSUMABLE,
                                Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(
                                        new MobEffectInstance(effect, 3600))).build()))));
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(FISH_ROLL);
        output.accept(FISH_SOUP);
        output.accept(SKEWER);
        if (FabricLoader.getInstance().isModLoaded(FARMERS_DELIGHT)) {
            output.accept(SANDWICH);
            output.accept(TOMATO_RICE);
        }
    }
}
