package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipeInput;

final class KitchenPreparation {
    private static final TagKey<Item> RAW = itemTag("hearthclaw_raw_meat");
    private static final TagKey<Item> COOKED = itemTag("hearthclaw_cooked_meat");
    private static final TagKey<Item> KNIVES = itemTag("hearthclaw_knives");
    private static final int BOARD_RANGE = 4;

    private KitchenPreparation() {}

    private static TagKey<Item> itemTag(String name) {
        return TagKey.create(Registries.ITEM, HearthclawCrabs.id(name));
    }

    static boolean isKnife(ItemStack stack) {
        return !stack.isEmpty() && stack.is(KNIVES);
    }

    record Index(Map<Item, List<Conversion>> bySource, Set<Item> sliced) {
        List<Conversion> forStack(ItemStack stack) {
            return bySource.getOrDefault(stack.getItem(), List.of());
        }
    }

    record Conversion(Recipe<?> recipe, List<ItemStack> products, boolean slicing) {
        boolean matches(ItemStack raw, ItemStack knife, ServerLevel level) {
            if (slicing) return Delight.matches(recipe, raw, knife, level);
            return ((SmeltingRecipe) recipe).matches(new SingleRecipeInput(raw), level);
        }

        List<ItemStack> outputs(ItemStack raw, ServerLevel level) {
            if (slicing) return products;
            var batch = KitchenRecipes.batch((SmeltingRecipe) recipe, new SingleRecipeInput(raw), level);
            var outputs = new ArrayList<ItemStack>();
            outputs.add(batch.output());
            outputs.addAll(batch.remainders());
            return outputs;
        }
    }

    static Index index(Level level, Collection<RecipeHolder<?>> recipes) {
        Map<Item, List<Conversion>> bySource = new HashMap<>();
        Set<Item> sliced = new HashSet<>();
        boolean delight = FabricLoader.getInstance().isModLoaded("farmersdelight");
        for (var holder : recipes) {
            var recipe = holder.value();
            Conversion conversion;
            net.minecraft.world.item.crafting.Ingredient source;
            if (recipe instanceof SmeltingRecipe smelting) {
                source = smelting.input();
                ItemStack cooked = KitchenRecipes.result(recipe, level);
                if (!cooked.is(COOKED)) continue;
                conversion = new Conversion(recipe, List.of(cooked), false);
            } else {
                if (!delight) continue;
                var outputs = Delight.products(recipe);
                if (outputs.isEmpty()) continue;
                source = Delight.input(recipe);
                conversion = new Conversion(recipe, outputs, true);
            }
            for (ItemStack input : KitchenRecipes.stacks(source)) {
                if (!input.is(RAW)) continue;
                bySource.computeIfAbsent(input.getItem(), ignored -> new ArrayList<>()).add(conversion);
                if (conversion.slicing()) {
                    conversion.products().stream().filter(stack -> stack.get(net.minecraft.core.component.DataComponents.FOOD) != null)
                            .forEach(stack -> sliced.add(stack.getItem()));
                }
            }
        }
        return new Index(bySource, sliced);
    }

    record Board(BlockPos position, ItemStack knife) {}

    static List<Board> boardsNear(ServerLevel level, BlockPos kitchen) {
        if (!FabricLoader.getInstance().isModLoaded("farmersdelight")) return List.of();
        var boards = new ArrayList<Board>();
        for (BlockPos pos : BlockPos.betweenClosed(kitchen.offset(-BOARD_RANGE, -BOARD_RANGE, -BOARD_RANGE),
                kitchen.offset(BOARD_RANGE, BOARD_RANGE, BOARD_RANGE))) {
            if (kitchen.distSqr(pos) > BOARD_RANGE * BOARD_RANGE || !level.hasChunkAt(pos)) continue;
            var tool = Delight.boardTool(level, pos);
            if (tool != null) boards.add(new Board(pos.immutable(), tool));
        }
        boards.sort(Comparator.comparingDouble(board -> kitchen.distSqr(board.position())));
        return boards;
    }

    static void storeKnife(ServerLevel level, BlockPos pos, ItemStack stack) {
        Delight.storeKnife(level, pos, stack);
    }

    private static final class Delight {
        private static net.minecraft.world.item.crafting.Ingredient input(Recipe<?> recipe) {
            return ((CuttingBoardRecipe) recipe).getInput();
        }

        private static List<ItemStack> products(Recipe<?> recipe) {
            if (!(recipe instanceof CuttingBoardRecipe cutting)) return List.of();
            var results = cutting.getRollableResults();
            // A planned meal needs a predictable yield, including the space reserved for its byproducts.
            if (results.stream().anyMatch(result -> result.chance() < 1)) return List.of();
            var outputs = cutting.getResults().stream().filter(stack -> !stack.isEmpty()).toList();
            return outputs.stream().anyMatch(stack -> stack.get(net.minecraft.core.component.DataComponents.FOOD) != null) ? outputs : List.of();
        }

        private static boolean matches(Recipe<?> recipe, ItemStack raw, ItemStack knife, ServerLevel level) {
            return ((CuttingBoardRecipe) recipe).matches(new CuttingBoardRecipeInput(raw, knife), level);
        }

        private static @Nullable ItemStack boardTool(ServerLevel level, BlockPos pos) {
            if (!(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board)) return null;
            var stack = board.getStoredItem();
            return stack.isEmpty() || isKnife(stack) ? stack.copy() : null;
        }

        private static void storeKnife(ServerLevel level, BlockPos pos, ItemStack stack) {
            if (!(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board)) return;
            if (stack.isEmpty()) board.removeItem();
            else board.getInventory().setStackInSlot(0, stack);
        }
    }
}
