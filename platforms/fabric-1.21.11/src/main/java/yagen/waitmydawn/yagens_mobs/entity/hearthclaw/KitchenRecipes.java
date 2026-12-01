package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import it.unimi.dsi.fastutil.ints.IntList;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.refabricated.inventory.ItemStackHandler;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;
import org.jetbrains.annotations.Nullable;

public final class KitchenRecipes {
    static final int POT_INPUTS = 6;
    private static final TagKey<Item> INGREDIENTS = TagKey.create(Registries.ITEM, HearthclawCrabs.id("hearthclaw_ingredients"));
    private static final TagKey<Item> SERVING_SUPPLIES = TagKey.create(Registries.ITEM, HearthclawCrabs.id("hearthclaw_serving_supplies"));
    private static final TagKey<Item> PLACEABLE_FOODS = TagKey.create(Registries.ITEM, HearthclawCrabs.id("hearthclaw_placeable_foods"));
    private static final Identifier COOKING = Identifier.fromNamespaceAndPath("farmersdelight", "cooking");
    private static final Map<RecipeManager, Catalog> CATALOGS = Collections.synchronizedMap(new WeakHashMap<>());

    private KitchenRecipes() {}

    static boolean isFood(ItemStack stack, @Nullable Level level) {
        return isBaseFood(stack) || (!stack.isEmpty() && level instanceof ServerLevel server && catalog(server).materials().contains(stack.getItem()));
    }

    static Set<Item> materials(ServerLevel level) { return catalog(level).materials(); }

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
        return !stack.isEmpty() && (stack.get(net.minecraft.core.component.DataComponents.FOOD) != null || stack.is(PLACEABLE_FOODS));
    }

    static boolean isSupply(ItemStack stack) {
        return isVessel(stack) || KitchenPreparation.isKnife(stack);
    }

    private static boolean isVessel(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SERVING_SUPPLIES);
    }

    static @Nullable RecipeType<?> potType() {
        return BuiltInRegistries.RECIPE_TYPE.getOptional(COOKING).orElse(null);
    }

    static boolean hasPot() {
        return potType() != null;
    }

    record PotDetails(ItemStack container, int time) {}

    private static final class Delight {
        private static final IntList COOKING_INPUT_SLOTS = IntList.of(0, 1, 2, 3, 4, 5);

        private static PotDetails details(Recipe<?> recipe) {
            var pot = (CookingPotRecipe) recipe;
            var container = pot.container();
            return new PotDetails(container == null ? ItemStack.EMPTY : container.copy(), Math.max(1, pot.getCookTime()));
        }

        private static Batch bake(Recipe<?> raw, List<ItemStack> ingredients, ServerLevel level) {
            var recipe = (CookingPotRecipe) raw;
            var input = new ItemStackHandler(POT_INPUTS) {
                @Override
                public IntList getInputSlotIndexes() {
                    // Refabricated's recipe wrapper counts ingredients from these indexes.
                    return COOKING_INPUT_SLOTS;
                }
            };
            for (int i = 0; i < ingredients.size(); i++) input.setStackInSlot(i, ingredients.get(i));
            var wrapper = new RecipeWrapper(input);
            return recipe.matches(wrapper, level) ? batch(recipe, wrapper, level) : null;
        }
    }

    record Plan(Identifier id, ItemStack dish, ItemStack contribution, int provided, int foodSlots) {
        void save(ValueOutput tag) {
            tag.store("Recipe", Identifier.CODEC, id);
            tag.store("Dish", ItemStack.CODEC, dish);
            tag.store("Contribution", ItemStack.CODEC, contribution);
            tag.putInt("ProvidedSlots", provided);
            tag.putInt("FoodSlots", foodSlots);
        }

        static @Nullable Plan load(ValueInput tag) {
            var id = tag.read("Recipe", Identifier.CODEC).orElse(null);
            ItemStack dish = tag.read("Dish", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            ItemStack contribution = tag.read("Contribution", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            int provided = tag.getIntOr("ProvidedSlots", 0);
            int foodSlots = tag.getIntOr("FoodSlots", 0);
            if (id == null || dish.isEmpty() || contribution.isEmpty() || provided <= 0
                    || Integer.bitCount(provided) != contribution.getCount() || (provided & ~foodSlots) != 0
                    || (foodSlots & ~511) != 0 || (foodSlots & ~provided) == 0) return null;
            return new Plan(id, dish, contribution, provided, foodSlots);
        }
    }

    record Entry(RecipeHolder<?> holder, ItemStack dish, List<Ingredient> ingredients,
                 int width, int height, @Nullable PotDetails pot) {
        boolean isPot() {
            return pot != null;
        }

        @SuppressWarnings("unchecked")
        @Nullable Batch bake(List<ItemStack> ingredients, ServerLevel level) {
            if (isPot()) return Delight.bake(holder.value(), ingredients, level);
            if (holder.value() instanceof AbstractCookingRecipe recipe) {
                var input = new SingleRecipeInput(ingredients.getFirst());
                return recipe.matches(input, level) ? batch(recipe, input, level) : null;
            }
            var recipe = (CraftingRecipe) holder.value();
            var input = CraftingInput.of(width, height, ingredients);
            return recipe.matches(input, level) ? batch(recipe, input, level) : null;
        }
    }

    record Batch(ItemStack output, List<ItemStack> remainders) {}

    static <I extends RecipeInput> Batch batch(Recipe<I> recipe, I input, ServerLevel level) {
        List<ItemStack> remainders = recipe instanceof CraftingRecipe crafting && input instanceof CraftingInput grid
                ? crafting.getRemainingItems(grid) : List.of();
        return new Batch(recipe.assemble(input, level.registryAccess()), remainders);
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
                Item only = distinct.getFirst();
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
            return new Plan(entry.holder().id().identifier(), entry.dish().copy(), display.copyWithCount(Integer.bitCount(supplied)), supplied, foods);
        }
    }

    private record Catalog(Map<Identifier, Candidate> entries, List<List<Candidate>> dishes, Set<Item> materials,
                           List<Choice> choices, Map<Item, List<Choice>> orders,
                           KitchenPreparation.Index preparation) {
        static Catalog collect(ServerLevel level) {
            var entries = new LinkedHashMap<Identifier, Candidate>();
            var byDish = new LinkedHashMap<Item, List<Candidate>>();
            var recipes = level.recipeAccess().getRecipes();
            Set<Item> materials = new HashSet<>();
            for (RecipeHolder<?> holder : recipes) {
                Recipe<?> recipe = holder.value();
                if (!(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe || recipe instanceof AbstractCookingRecipe
                        || recipe.getType() == potType()) || recipe.isSpecial() || !isDish(result(recipe, level))) continue;
                for (Ingredient ingredient : ingredients(recipe)) {
                    for (ItemStack stack : stacks(ingredient)) {
                        if (!stack.isEmpty() && !isSupply(stack)) materials.add(stack.getItem());
                    }
                }
            }
            for (RecipeHolder<?> holder : recipes) {
                Entry entry = entry(holder, level);
                if (entry == null) continue;
                Candidate candidate = candidate(entry, materials);
                if (candidate == null) continue;
                entries.put(holder.id().identifier(), candidate);
                if (candidate.daily()) byDish.computeIfAbsent(entry.dish().getItem(), ignored -> new ArrayList<>()).add(candidate);
            }
            var choices = entries.values().stream().map(Candidate::entry).map(KitchenRecipes::choice)
                    .sorted(Comparator.comparing(Choice::recipe)).toList();
            var orders = choices.stream().collect(Collectors.groupingBy(c -> c.dish().getItem()));
            return new Catalog(Collections.unmodifiableMap(entries), List.copyOf(byDish.values()), Set.copyOf(materials),
                    choices, orders,
                    KitchenPreparation.index(level, recipes));
        }
    }

    private static @Nullable Entry entry(RecipeHolder<?> holder, ServerLevel level) {
        Recipe<?> recipe = holder.value();
        boolean pot = potType() != null && recipe.getType() == potType();
        boolean smelting = recipe instanceof AbstractCookingRecipe && recipe.getType() == RecipeType.SMELTING;
        if (!pot && !smelting && !(recipe instanceof ShapedRecipe) && !(recipe instanceof ShapelessRecipe)) return null;
        if (recipe.isSpecial()) return null;
        var ingredients = ingredients(recipe);
        if (ingredients.isEmpty() || ingredients.size() > (pot ? POT_INPUTS : 9)) return null;
        ItemStack dish = result(recipe, level);
        if (!isDish(dish)) return null;
        PotDetails details = pot ? Delight.details(recipe) : null;
        if (pot && (details == null || (!details.container().isEmpty() && !isVessel(details.container())))) return null;
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : Math.min(3, ingredients.size());
        int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : (ingredients.size() + width - 1) / width;
        return new Entry(holder, dish, Collections.unmodifiableList(ingredients), width, height, details);
    }

    private static @Nullable Candidate candidate(Entry entry, Set<Item> materials) {
        List<List<ItemStack>> options = new ArrayList<>();
        var actualFoodTypes = new java.util.HashSet<Item>();
        int foods = 0;
        int culinarySlots = 0;
        for (int i = 0; i < entry.ingredients().size(); i++) {
            Ingredient ingredient = entry.ingredients().get(i);
            if (ingredient == null) {
                options.add(List.of());
                continue;
            }
            var food = stacks(ingredient).stream()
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
            var supplies = stacks(ingredient).stream().filter(KitchenRecipes::isVessel).toList();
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

    public record Choice(Identifier recipe, ItemStack dish, String station, int ingredientCount) {}

    public record Preview(Choice choice, int columns, int rows, boolean shapeless,
                          List<List<ItemStack>> inputs, ItemStack serving) {}

    public static List<Choice> choices(ServerLevel level) {
        return catalog(level).choices();
    }

    static @Nullable Identifier orderFor(ServerLevel level, ItemStack dish, @Nullable Identifier selected) {
        var orders = catalog(level).orders().get(dish.getItem());
        if (orders == null) return null;
        var matching = orders.stream().filter(c -> ItemStack.isSameItemSameComponents(c.dish(), dish)).toList();
        if (!matching.isEmpty()) orders = matching;
        return orders.stream().map(Choice::recipe).filter(id -> id.equals(selected)).findFirst()
                .orElseGet(orders.getFirst()::recipe);
    }

    public static @Nullable Preview preview(ServerLevel level, Identifier id) {
        Candidate candidate = catalog(level).entries().get(id);
        if (candidate == null) return null;
        Entry entry = candidate.entry();
        Recipe<?> recipe = entry.holder().value();
        boolean shapeless = recipe instanceof ShapelessRecipe;
        int columns = entry.isPot() || shapeless ? 3 : entry.width();
        int rows = entry.isPot() ? 2 : shapeless ? 3 : entry.height();
        ItemStack serving = entry.isPot() && !entry.pot().container().isEmpty()
                ? entry.pot().container().copyWithCount(entry.pot().container().getCount() * entry.dish().getCount())
                : ItemStack.EMPTY;
        return new Preview(choice(entry), columns, rows, shapeless,
                entry.ingredients().stream().map(ingredient -> stacks(ingredient)).toList(), serving);
    }

    private static Choice choice(Entry entry) {
        String station = entry.isPot() ? "cooking_pot" : entry.holder().value().getType() == RecipeType.SMELTING ? "furnace" : "workbench";
        int ingredients = (int) entry.ingredients().stream().filter(java.util.Objects::nonNull).count();
        return new Choice(entry.holder().id().identifier(), entry.dish().copy(), station, ingredients);
    }

    static @Nullable Plan order(ServerLevel level, @Nullable Identifier id) {
        Candidate candidate = id == null ? null : catalog(level).entries().get(id);
        return candidate == null ? null : new Plan(id, candidate.entry().dish(), ItemStack.EMPTY, 0, candidate.foods());
    }

    static boolean canOrder(ServerLevel level, Identifier id) {
        return catalog(level).entries().containsKey(id);
    }

    static KitchenPreparation.Index preparation(ServerLevel level) {
        return catalog(level).preparation();
    }

    static ItemStack icon(ServerLevel level, @Nullable Identifier id) {
        Candidate candidate = id == null ? null : catalog(level).entries().get(id);
        return candidate == null ? ItemStack.EMPTY : candidate.entry().dish().copy();
    }

    static ItemStack result(Recipe<?> recipe, Level level) {
        var context = SlotDisplayContext.fromLevel(level);
        return recipe.display().stream().map(display -> display.result().resolveForFirstStack(context))
                .filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
    }

    private static List<Ingredient> ingredients(Recipe<?> recipe) {
        var placement = recipe.placementInfo();
        if (placement.isImpossibleToPlace()) return List.of();
        var slots = new ArrayList<Ingredient>();
        placement.slotsToIngredientIndex().forEach((int index) -> slots.add(index < 0 ? null : placement.ingredients().get(index)));
        return slots;
    }

    static List<ItemStack> stacks(@Nullable Ingredient ingredient) {
        return ingredient == null ? List.of() : ingredient.items().map(holder -> new ItemStack(holder.value())).toList();
    }

    private static Catalog catalog(ServerLevel level) {
        return CATALOGS.computeIfAbsent(level.recipeAccess(), ignored -> Catalog.collect(level));
    }
}
