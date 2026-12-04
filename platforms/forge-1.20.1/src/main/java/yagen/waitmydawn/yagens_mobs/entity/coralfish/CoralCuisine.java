package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class CoralCuisine {
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final ResourceLocation NOURISHMENT = new ResourceLocation(FARMERS_DELIGHT, "nourishment");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ModIdentity.ID);

    private static final RegistryObject<Item> FISH_ROLL = ITEMS.register("coral_fish_roll",
            () -> new Item(new Item.Properties().food(food(DishNutrition.KELP_FISH_ROLL).fast().build())));
    private static final RegistryObject<Item> FISH_SOUP = ITEMS.register("tidal_fish_soup",
            () -> new BowlMealItem(food(DishNutrition.TIDAL_FISH_SOUP).effect(() -> new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 20 * 20), 1F).build()));
    private static final RegistryObject<Item> SKEWER = ITEMS.register("surf_and_sand_skewer",
            () -> new Item(new Item.Properties().food(food(DishNutrition.SURF_AND_SAND_SKEWER).build())));
    private static final RegistryObject<Item> SANDWICH = ITEMS.register("coral_fish_sandwich",
            () -> new Item(new Item.Properties().food(food(DishNutrition.CORAL_FISH_SANDWICH).build())));
    private static final RegistryObject<Item> TOMATO_RICE = ITEMS.register("desert_skate_tomato_rice",
            () -> new BowlMealItem(tomatoRice()));

    private CoralCuisine() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(FISH_ROLL.get());
        output.accept(FISH_SOUP.get());
        output.accept(SKEWER.get());
        if (ModList.get().isLoaded(FARMERS_DELIGHT)) {
            output.accept(SANDWICH.get());
            output.accept(TOMATO_RICE.get());
        }
    }

    private static FoodProperties.Builder food(DishNutrition dish) {
        return new FoodProperties.Builder().nutrition(dish.hunger).saturationMod(dish.saturationModifier());
    }

    private static FoodProperties tomatoRice() {
        var food = food(DishNutrition.DESERT_SKATE_TOMATO_RICE);
        if (ModList.get().isLoaded(FARMERS_DELIGHT)) {
            // The effect registry may still be loading while the item is being registered.
            food.effect(() -> new MobEffectInstance(ForgeRegistries.MOB_EFFECTS.getValue(NOURISHMENT), 3 * 60 * 20), 1F);
        }
        return food.build();
    }

    private static final class BowlMealItem extends Item {
        private BowlMealItem(FoodProperties food) {
            super(new Item.Properties().stacksTo(16).food(food));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            int originalCount = stack.getCount();
            ItemStack remaining = super.finishUsingItem(stack, level, eater);
            if (remaining.getCount() >= originalCount) return remaining;
            ItemStack bowl = new ItemStack(Items.BOWL);
            if (remaining.isEmpty()) return bowl;
            if (level.isClientSide) return remaining;
            // A surviving stack stays in hand, so the consumed serving's bowl goes to inventory or the ground.
            if (eater instanceof Player player) {
                if (!player.getInventory().add(bowl)) player.drop(bowl, false);
            } else {
                eater.spawnAtLocation(bowl);
            }
            return remaining;
        }
    }
}
