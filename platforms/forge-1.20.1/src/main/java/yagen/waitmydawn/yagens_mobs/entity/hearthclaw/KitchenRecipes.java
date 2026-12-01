package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.Container;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import org.jetbrains.annotations.Nullable;

public final class KitchenRecipes {
    static final int POT_INPUTS = 6;
    private static final TagKey<Item> INGREDIENTS = TagKey.create(Registries.ITEM, HearthclawCrabs.id("hearthclaw_ingredients"));
    private static final TagKey<Item> SERVING_SUPPLIES = TagKey.create(Registries.ITEM, HearthclawCrabs.id("hearthclaw_serving_supplies"));
    private static final TagKey<Item> PLACEABLE_FOODS = TagKey.create(Registries.ITEM, HearthclawCrabs.id("hearthclaw_placeable_foods"));
    private static final ResourceLocation COOKING = new ResourceLocation("farmersdelight", "cooking");
    private static final Map<RecipeManager, Catalog> CATALOGS = Collections.synchronizedMap(new WeakHashMap<>());

    // Only the two pot-specific properties require an external API. Recipe lookup and matching use Minecraft's recipe registry.
    private static final ClassValue<PotAccess> POT_ACCESS = new ClassValue<>() {
        @Override
        protected PotAccess computeValue(Class<?> type) {
            try {
                return new PotAccess(type.getMethod("getOutputContainer"), type.getMethod("getCookTime"));
            } catch (NoSuchMethodException ignored) {
                return new PotAccess(null, null);
            }
        }
    };

    private KitchenRecipes() {}

    static boolean isFood(ItemStack stack, @Nullable Level level) {
        return isBaseFood(stack) || (!stack.isEmpty() && level != null && catalog(level).materials().contains(stack.getItem()));
    }

    private static boolean isBaseFood(ItemStack stack) {
        return isDish(stack) || stack.is(INGREDIENTS);
    }

    public static void invalidate(RecipeManager manager) {
        CATALOGS.remove(manager);
    }

    static void invalidateAll() {
        CATALOGS.clear();
    }

    public static boolean isDish(ItemStack stack) {
        return !stack.isEmpty() && (stack.getFoodProperties(null) != null || stack.is(PLACEABLE_FOODS));
    }

    static boolean isSupply(ItemStack stack) {
        return isVessel(stack) || KitchenPreparation.isKnife(stack);
    }

    private static boolean isVessel(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SERVING_SUPPLIES);
    }

    @SuppressWarnings("unchecked")
    static @Nullable RecipeType<Recipe<RecipeWrapper>> potType() {
        return (RecipeType<Recipe<RecipeWrapper>>) BuiltInRegistries.RECIPE_TYPE.getOptional(COOKING).orElse(null);
    }

    static boolean hasPot() {
        return potType() != null;
    }

    private record PotAccess(@Nullable Method container, @Nullable Method time) {}

    record PotDetails(ItemStack container, int time) {}

    static @Nullable PotDetails potDetails(Recipe<?> recipe) {
        PotAccess access = POT_ACCESS.get(recipe.getClass());
        if (access.container() == null || access.time() == null) return null;
        try {
            return new PotDetails(((ItemStack) access.container().invoke(recipe)).copy(),
                    Math.max(1, (int) access.time().invoke(recipe)));
        } catch (ReflectiveOperationException | ClassCastException ignored) {
            return null;
        }
    }

    record Plan(ResourceLocation id, ItemStack dish, ItemStack contribution, int provided, int foodSlots) {
        CompoundTag save() {
            var tag = new CompoundTag();
            tag.putString("Recipe", id.toString());
            tag.put("Dish", dish.save(new CompoundTag()));
            tag.put("Contribution", contribution.save(new CompoundTag()));
            tag.putInt("ProvidedSlots", provided);
            tag.putInt("FoodSlots", foodSlots);
            return tag;
        }

        static @Nullable Plan load(CompoundTag tag) {
            var id = ResourceLocation.tryParse(tag.getString("Recipe"));
            ItemStack dish = ItemStack.of(tag.getCompound("Dish"));
            ItemStack contribution = ItemStack.of(tag.getCompound("Contribution"));
            int provided = tag.getInt("ProvidedSlots");
            int foodSlots = tag.getInt("FoodSlots");
            if (id == null || dish.isEmpty() || contribution.isEmpty() || provided <= 0
                    || Integer.bitCount(provided) != contribution.getCount() || (provided & ~foodSlots) != 0
                    || (foodSlots & ~511) != 0 || (foodSlots & ~provided) == 0) return null;
            return new Plan(id, dish, contribution, provided, foodSlots);
        }
    }

    record Entry(Recipe<?> holder, ItemStack dish, List<Ingredient> ingredients,
                 int width, int height, @Nullable PotDetails pot) {
        boolean isPot() {
            return pot != null;
        }

        @SuppressWarnings("unchecked")
        @Nullable Batch bake(List<ItemStack> ingredients, ServerLevel level) {
            if (isPot()) {
                var recipe = (Recipe<RecipeWrapper>) holder;
                var input = new ItemStackHandler(POT_INPUTS);
                for (int i = 0; i < ingredients.size(); i++) input.setStackInSlot(i, ingredients.get(i));
                var wrapper = new RecipeWrapper(input);
                return recipe.matches(wrapper, level) ? batch(recipe, wrapper, level) : null;
            }
            if (holder instanceof AbstractCookingRecipe recipe) {
                var input = new SimpleContainer(ingredients.get(0));
                return recipe.matches(input, level) ? batch(recipe, input, level) : null;
            }
            var recipe = (CraftingRecipe) holder;
            var slots = NonNullList.withSize(9, ItemStack.EMPTY);
            for (int i = 0; i < ingredients.size(); i++) slots.set(i % width + 3 * (i / width), ingredients.get(i));
            var input = new TransientCraftingContainer(null, 3, 3, slots);
            if (!recipe.matches(input, level)) return null;
            Batch batch = batch(recipe, input, level);
            return new Batch(batch.output(), batch.remainders().stream().filter(stack -> !stack.isEmpty()).toList());
        }
    }

    record Batch(ItemStack output, List<ItemStack> remainders) {}

    static <I extends Container> Batch batch(Recipe<I> recipe, I input, ServerLevel level) {
        return new Batch(recipe.assemble(input, level.registryAccess()), recipe.getRemainingItems(input));
    }

    private record Candidate(Entry entry, List<List<ItemStack>> options, int foods, boolean daily) {
        Plan choose(RandomSource random) {
            List<ItemStack> selected = new ArrayList<>(options.size());
            List<Item> distinct = new ArrayList<>();
            for (int i = 0; i < options.size(); i++) {
                List<ItemStack> row = options.get(i);
                var culinary = row.stream().filter(KitchenRecipes::isBaseFood).toList();
                var choices = culinary.isEmpty() ? row : culinary;
                ItemStack stack = choices.isEmpty() ? ItemStack.EMPTY : choices.get(random.nextInt(choices.size()));
                selected.add(stack);
                if (isBaseFood(stack) && !distinct.contains(stack.getItem())) distinct.add(stack.getItem());
            }
            if (distinct.size() == 1) {
                // If random alternatives collapsed to one type, replace a single slot with a feasible second type.
                Item only = distinct.get(0);
                List<Integer> flexible = new ArrayList<>();
                for (int i = 0; i < options.size(); i++) {
                    if (options.get(i).stream().anyMatch(stack -> isBaseFood(stack) && !stack.is(only))) flexible.add(i);
                }
                int slot = flexible.get(random.nextInt(flexible.size()));
                var choices = options.get(slot).stream().filter(stack -> isBaseFood(stack) && !stack.is(only)).toList();
                var alternative = choices.get(random.nextInt(choices.size()));
                selected.set(slot, alternative);
                distinct.add(alternative.getItem());
            }
            Item selectedFood = distinct.get(random.nextInt(distinct.size()));
            int supplied = 0;
            ItemStack display = ItemStack.EMPTY;
            for (int i = 0; i < selected.size(); i++) {
                if ((foods & (1 << i)) == 0 || !selected.get(i).is(selectedFood)) continue;
                supplied |= 1 << i;
                if (display.isEmpty()) display = selected.get(i);
            }
            return new Plan(entry.holder().getId(), entry.dish().copy(), display.copyWithCount(Integer.bitCount(supplied)), supplied, foods);
        }
    }

    private record Catalog(Map<ResourceLocation, Candidate> entries, List<List<Candidate>> dishes, Set<Item> materials,
                           List<Choice> choices, Map<Item, List<Choice>> orders,
                           KitchenPreparation.Index preparation) {
        static Catalog collect(Level level) {
            var entries = new LinkedHashMap<ResourceLocation, Candidate>();
            var byDish = new LinkedHashMap<Item, List<Candidate>>();
            var recipes = level.getRecipeManager().getRecipes();
            Set<Item> materials = new HashSet<>();
            for (Recipe<?> holder : recipes) {
                Recipe<?> recipe = holder;
                if (!(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe || recipe instanceof AbstractCookingRecipe
                        || recipe.getType() == potType()) || recipe.isSpecial() || !isDish(recipe.getResultItem(level.registryAccess()))) continue;
                for (Ingredient ingredient : recipe.getIngredients()) {
                    for (ItemStack stack : ingredient.getItems()) {
                        if (!stack.isEmpty() && !isSupply(stack)) materials.add(stack.getItem());
                    }
                }
            }
            for (Recipe<?> holder : recipes) {
                Entry entry = entry(holder, level.registryAccess());
                if (entry == null) continue;
                Candidate candidate = candidate(entry, materials);
                if (candidate == null) continue;
                entries.put(holder.getId(), candidate);
                if (candidate.daily()) byDish.computeIfAbsent(entry.dish().getItem(), ignored -> new ArrayList<>()).add(candidate);
            }
            var choices = entries.values().stream().map(Candidate::entry).map(KitchenRecipes::choice)
                    .sorted(Comparator.comparing(Choice::recipe)).toList();
            var orders = choices.stream().collect(Collectors.groupingBy(choice -> choice.dish().getItem()));
            return new Catalog(Collections.unmodifiableMap(entries), List.copyOf(byDish.values()), Set.copyOf(materials),
                    choices, orders,
                    KitchenPreparation.index(level, recipes));
        }
    }

    private static @Nullable Entry entry(Recipe<?> holder, net.minecraft.core.RegistryAccess lookup) {
        Recipe<?> recipe = holder;
        boolean pot = potType() != null && recipe.getType() == potType();
        boolean smelting = recipe instanceof AbstractCookingRecipe && recipe.getType() == RecipeType.SMELTING;
        if (!pot && !smelting && !(recipe instanceof ShapedRecipe) && !(recipe instanceof ShapelessRecipe)) return null;
        if (recipe.isSpecial()) return null;
        var ingredients = recipe.getIngredients();
        if (ingredients.isEmpty() || ingredients.size() > (pot ? POT_INPUTS : 9)) return null;
        ItemStack dish = recipe.getResultItem(lookup);
        if (!isDish(dish)) return null;
        PotDetails details = pot ? potDetails(recipe) : null;
        if (pot && (details == null || (!details.container().isEmpty() && !isVessel(details.container())))) return null;
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : Math.min(3, ingredients.size());
        int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : (ingredients.size() + width - 1) / width;
        return new Entry(holder, dish, List.copyOf(ingredients), width, height, details);
    }

    private static @Nullable Candidate candidate(Entry entry, Set<Item> materials) {
        List<List<ItemStack>> options = new ArrayList<>();
        var actualFoodTypes = new java.util.HashSet<Item>();
        int foods = 0;
        int culinarySlots = 0;
        for (int i = 0; i < entry.ingredients().size(); i++) {
            Ingredient ingredient = entry.ingredients().get(i);
            if (ingredient.isEmpty()) {
                options.add(List.of());
                continue;
            }
            var food = java.util.Arrays.stream(ingredient.getItems())
                    .filter(stack -> isBaseFood(stack) || materials.contains(stack.getItem())).toList();
            if (!food.isEmpty()) {
                foods |= 1 << i;
                for (ItemStack stack : food) {
                    if (!isBaseFood(stack)) continue;
                    culinarySlots |= 1 << i;
                    actualFoodTypes.add(stack.getItem());
                }
                options.add(food);
                continue;
            }
            var supplies = java.util.Arrays.stream(ingredient.getItems()).filter(KitchenRecipes::isVessel).toList();
            if (supplies.isEmpty()) return null;
            options.add(supplies);
        }
        return foods == 0 ? null : new Candidate(entry, options, foods, Integer.bitCount(culinarySlots) >= 2 && actualFoodTypes.size() >= 2);
    }

    static @Nullable Plan select(ServerLevel level, RandomSource random, @Nullable Item previousDish) {
        var dishes = catalog(level).dishes();
        if (dishes.isEmpty()) return null;
        int index = random.nextInt(dishes.size());
        if (previousDish != null && dishes.size() > 1 && dishes.get(index).get(0).entry().dish().is(previousDish)) {
            // Redirect the excluded draw uniformly among the other dishes without scanning the catalog.
            index = (index + 1 + random.nextInt(dishes.size() - 1)) % dishes.size();
        }
        var alternatives = dishes.get(index);
        return alternatives.get(random.nextInt(alternatives.size())).choose(random);
    }

    static @Nullable Entry resolve(ServerLevel level, Plan plan) {
        Candidate candidate = catalog(level).entries().get(plan.id());
        return candidate == null ? null : candidate.entry();
    }

    public record Choice(ResourceLocation recipe, ItemStack dish, String station, int ingredientCount) {}

    public record Preview(Choice choice, int columns, int rows, boolean shapeless,
                          List<List<ItemStack>> inputs, ItemStack serving) {}

    public static List<Choice> choices(Level level) {
        return catalog(level).choices();
    }

    public static boolean hasOrderFor(Level level, ItemStack dish) {
        return !dish.isEmpty() && catalog(level).orders().containsKey(dish.getItem());
    }

    public static @Nullable ResourceLocation orderFor(Level level, ItemStack dish, @Nullable ResourceLocation selected) {
        var orders = catalog(level).orders().get(dish.getItem());
        if (orders == null) return null;
        var matching = orders.stream().filter(choice -> ItemStack.isSameItemSameTags(choice.dish(), dish)).toList();
        if (!matching.isEmpty()) orders = matching;
        return orders.stream().map(Choice::recipe).filter(id -> id.equals(selected)).findFirst()
                .orElseGet(orders.get(0)::recipe);
    }

    public static @Nullable Preview preview(Level level, ResourceLocation id) {
        Candidate candidate = catalog(level).entries().get(id);
        if (candidate == null) return null;
        Entry entry = candidate.entry();
        Recipe<?> recipe = entry.holder();
        boolean shapeless = recipe instanceof ShapelessRecipe;
        int columns = entry.isPot() || shapeless ? 3 : entry.width();
        int rows = entry.isPot() ? 2 : shapeless ? 3 : entry.height();
        ItemStack serving = entry.isPot() && !entry.pot().container().isEmpty()
                ? entry.pot().container().copyWithCount(entry.pot().container().getCount() * entry.dish().getCount())
                : ItemStack.EMPTY;
        return new Preview(choice(entry), columns, rows, shapeless,
                entry.ingredients().stream().map(ingredient -> List.of(ingredient.getItems())).toList(), serving);
    }

    private static Choice choice(Entry entry) {
        String station = entry.isPot() ? "cooking_pot" : entry.holder().getType() == RecipeType.SMELTING ? "furnace" : "workbench";
        int ingredients = (int) entry.ingredients().stream().filter(ingredient -> !ingredient.isEmpty()).count();
        return new Choice(entry.holder().getId(), entry.dish().copy(), station, ingredients);
    }

    static @Nullable Plan order(Level level, @Nullable ResourceLocation id) {
        Candidate candidate = id == null ? null : catalog(level).entries().get(id);
        return candidate == null ? null : new Plan(id, candidate.entry().dish(), ItemStack.EMPTY, 0, candidate.foods());
    }

    static boolean canOrder(Level level, ResourceLocation id) {
        return catalog(level).entries().containsKey(id);
    }

    static KitchenPreparation.Index preparation(Level level) {
        return catalog(level).preparation();
    }

    private static Catalog catalog(Level level) {
        return CATALOGS.computeIfAbsent(level.getRecipeManager(), ignored -> Catalog.collect(level));
    }
}
