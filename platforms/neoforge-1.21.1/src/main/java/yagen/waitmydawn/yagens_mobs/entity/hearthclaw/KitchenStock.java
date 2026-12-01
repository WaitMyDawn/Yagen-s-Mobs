package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

public final class KitchenStock {
    private static final int CABINET_RANGE = 8;
    private static final int UNMATCHED = -1;
    private static DishOutput dishOutput = (level, kitchen, servedFrom, dish) -> new DishDelivery(dish, () -> {});

    private KitchenStock() {}

    interface DishOutput {
        DishDelivery prepare(ServerLevel level, BlockPos kitchen, Vec3 servedFrom, ItemStack dish);
    }

    record DishDelivery(ItemStack remainder, Runnable publish) {}

    static void setDishOutput(DishOutput output) {
        dishOutput = output;
    }

    static boolean cook(ServerLevel level, KitchenEntity kitchen, KitchenRecipes.Plan plan, Vec3 servedFrom, boolean commit) {
        return cook(level, kitchen, plan, servedFrom, commit, null);
    }

    static boolean cook(ServerLevel level, KitchenEntity kitchen, KitchenRecipes.Plan plan, Vec3 servedFrom, boolean commit,
                        @Nullable KitchenAwards.BatchBoost boost) {
        var recipe = KitchenRecipes.resolve(level, plan);
        if (recipe == null || !ItemStack.matches(recipe.dish(), plan.dish())) return false;
        var pos = kitchen.getBlockPos();
        var cabinets = cabinets(level, pos);
        if (cabinets.isEmpty()) return false;
        var slots = new ArrayList<StockSlot>();
        for (FoodCabinet cabinet : cabinets) collect(cabinet, true, slots);
        collect(kitchen.supplies(), false, slots);
        return new Trial(slots, servedFrom, kitchen, boost).cook(level, pos, recipe, plan, commit);
    }


    private static List<FoodCabinet> cabinets(ServerLevel level, BlockPos pos) {
        return level.getPoiManager().findAll(type -> type.is(HearthclawCrabs.CABINET_POI.getKey()), level::hasChunkAt,
                        pos, CABINET_RANGE, PoiManager.Occupancy.ANY)
                .sorted(Comparator.<BlockPos>comparingDouble(pos::distSqr).thenComparing(BlockPos::compareTo))
                .map(level::getBlockEntity).filter(FoodCabinet.class::isInstance).map(FoodCabinet.class::cast)
                .filter(cabinet -> cabinet.unlockedForCrab()).toList();
    }

    public static Function<FoodCabinet, @Nullable ToIntFunction<ItemStack>> supplyRequests(ServerLevel level, ServerPlayer owner) {
        // Cabinets shared by several chefs reuse each kitchen's stock snapshot for this planning pass.
        var kitchens = new HashMap<KitchenEntity, Optional<Shortage>>();
        return cabinet -> {
            var pos = cabinet.getBlockPos();
            var requests = level.getPoiManager().findAll(type -> type.is(HearthclawCrabs.KITCHEN_POI.getKey()), level::hasChunkAt,
                            pos, CABINET_RANGE, PoiManager.Occupancy.ANY)
                    .filter(kitchenPos -> level.mayInteract(owner, kitchenPos))
                    .map(level::getBlockEntity).filter(KitchenEntity.class::isInstance).map(KitchenEntity.class::cast)
                    .map(kitchen -> kitchens.computeIfAbsent(kitchen, key -> shortage(level, key)))
                    .flatMap(Optional::stream).toList();
            if (requests.isEmpty()) return null;
            return stack -> requests.stream().mapToInt(request -> request.needed(stack)).max().orElse(0);
        };
    }

    private static Optional<Shortage> shortage(ServerLevel level, KitchenEntity kitchen) {
        var plan = kitchen.supplyPlan(level);
        if (plan == null) return Optional.empty();
        var recipe = KitchenRecipes.resolve(level, plan);
        if (recipe == null || !ItemStack.matches(recipe.dish(), plan.dish())) return Optional.empty();
        var demands = new ArrayList<Demand>();
        int needed = plan.foodSlots() & ~plan.provided();
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            if ((needed & (1 << i)) == 0) continue;
            var ingredient = recipe.ingredients().get(i);
            if (ingredient.isEmpty()) continue;
            demands.add(new Demand(i, true, false, cabinetIngredient(level, plan, ingredient)));
        }
        if (demands.isEmpty()) return Optional.empty();
        var slots = new ArrayList<StockSlot>();
        for (var cabinet : cabinets(level, kitchen.getBlockPos())) collect(cabinet, true, slots);
        Assignment assignment = allocate(demands, slots);
        return assignment.filled() < demands.size() ? Optional.of(new Shortage(demands, assignment)) : Optional.empty();
    }

    private static Predicate<ItemStack> cabinetIngredient(ServerLevel level, KitchenRecipes.Plan plan,
                                                            net.minecraft.world.item.crafting.Ingredient ingredient) {
        return stack -> KitchenRecipes.isFood(stack, level)
                && (plan.contribution().isEmpty() || !stack.is(plan.contribution().getItem())) && ingredient.test(stack);
    }

    private record Shortage(List<Demand> demands, Assignment stock) {
        int needed(ItemStack stack) {
            int extra = Math.min(stack.getCount(), demands.size() - stock.filled());
            if (extra <= 0) return 0;

            int first = stock.owners().length;
            var candidates = new ArrayList<List<Integer>>(demands.size());
            boolean accepts = false;
            for (int i = 0; i < demands.size(); i++) {
                var existing = stock.candidates().get(i);
                if (demands.get(i).accepts().test(stack)) {
                    var matches = new ArrayList<>(existing);
                    for (int unit = first; unit < first + extra; unit++) matches.add(unit);
                    candidates.add(matches);
                    accepts = true;
                } else {
                    candidates.add(existing);
                }
            }
            if (!accepts) return 0;

            var owners = Arrays.copyOf(stock.owners(), first + extra);
            Arrays.fill(owners, first, owners.length, UNMATCHED);
            boolean[] assigned = new boolean[demands.size()];
            for (int owner : stock.owners()) if (owner != UNMATCHED) assigned[owner] = true;
            int added = 0;
            for (int demand = 0; demand < assigned.length && added < extra; demand++) {
                if (!assigned[demand] && match(demand, candidates, owners, new boolean[owners.length])) added++;
            }
            return added;
        }
    }

    private record Assignment(List<StockSlot> units, List<List<Integer>> candidates, int[] owners, int filled) {}

    private static void collect(Container container, boolean cabinet, List<StockSlot> slots) {
        for (int i = 0; i < container.getContainerSize(); i++) slots.add(new StockSlot(container, i, cabinet));
    }

    private static final class StockSlot {
        private final @Nullable Container container;
        private final int index;
        private final boolean cabinet;
        private final ItemStack original;
        private final int dedicated;
        private final @Nullable BlockPos toolBoard;
        private ItemStack next;
        private int knifeUses;

        private StockSlot(Container container, int index, boolean cabinet) {
            this.container = container;
            this.index = index;
            this.cabinet = cabinet;
            this.original = container.getItem(index);
            this.next = original.copy();
            this.dedicated = UNMATCHED;
            toolBoard = null;
        }

        private StockSlot(ItemStack contribution, int ingredient) {
            container = null;
            index = UNMATCHED;
            cabinet = true;
            original = contribution.copyWithCount(1);
            next = original.copy();
            dedicated = ingredient;
            toolBoard = null;
        }

        private StockSlot(KitchenPreparation.Board board) {
            container = null;
            index = UNMATCHED;
            cabinet = false;
            original = board.knife();
            next = original.copy();
            dedicated = UNMATCHED;
            toolBoard = board.position();
        }

        private void publish() {
            if (container == null || ItemStack.matches(original, next)) return;
            container.setItem(index, next);
            if (container instanceof FoodCabinet cabinet) cabinet.openForStockAccess();
        }

        private boolean knifeAvailable() {
            return !next.isEmpty() && (!next.isDamageableItem() || knifeUses < next.getMaxDamage() - next.getDamageValue());
        }
    }

    private record Demand(int ingredient, boolean cabinet, boolean provided, Predicate<ItemStack> accepts) {
        boolean allows(StockSlot slot) {
            return cabinet == slot.cabinet && (provided ? slot.dedicated == ingredient : slot.dedicated == UNMATCHED);
        }
    }

    private record Prepared(StockSlot source, KitchenPreparation.Conversion conversion) {}

    private static Assignment allocate(List<Demand> demands, List<StockSlot> slots) {
        // Allocate individual units so overlapping ingredient tags can swap assignments. No recipe needs more than
        // nine units, so keeping the first N matches per demand preserves a complete matching whenever one exists.
        var units = new ArrayList<StockSlot>();
        var matches = new ArrayList<List<Integer>>();
        for (int i = 0; i < demands.size(); i++) matches.add(new ArrayList<>());
        for (StockSlot slot : slots) {
            if (slot.next.isEmpty()) continue;
            int unitStart = units.size();
            int added = 0;
            for (int i = 0; i < demands.size(); i++) {
                Demand demand = demands.get(i);
                var candidates = matches.get(i);
                if (!demand.allows(slot) || !demand.accepts().test(slot.next)) continue;
                int count = Math.min(slot.next.getCount(), demands.size() - candidates.size());
                for (int unit = 0; unit < count; unit++) candidates.add(unitStart + unit);
                added = Math.max(added, count);
            }
            for (int unit = 0; unit < added; unit++) units.add(slot);
        }

        int[] owners = new int[units.size()];
        Arrays.fill(owners, UNMATCHED);
        int filled = 0;
        for (int demand = 0; demand < demands.size(); demand++) {
            if (match(demand, matches, owners, new boolean[units.size()])) filled++;
        }
        return new Assignment(units, matches, owners, filled);
    }

    private static boolean match(int demand, List<List<Integer>> matches, int[] owners, boolean[] seen) {
        for (int unit : matches.get(demand)) {
            if (seen[unit]) continue;
            seen[unit] = true;
            if (owners[unit] == UNMATCHED || match(owners[unit], matches, owners, seen)) {
                owners[unit] = demand;
                return true;
            }
        }
        return false;
    }

    private static final class Trial {
        private final List<StockSlot> slots;
        private final Vec3 servedFrom;
        private final KitchenEntity kitchenEntity;
        private final @Nullable KitchenAwards.BatchBoost boost;

        private Trial(List<StockSlot> slots, Vec3 servedFrom, KitchenEntity kitchenEntity, @Nullable KitchenAwards.BatchBoost boost) {
            this.slots = slots;
            this.servedFrom = servedFrom;
            this.kitchenEntity = kitchenEntity;
            this.boost = boost;
        }

        private boolean cook(ServerLevel level, BlockPos kitchen, KitchenRecipes.Entry recipe, KitchenRecipes.Plan plan, boolean commit) {
            var ingredients = recipe.ingredients();
            List<ItemStack> input = new ArrayList<>(java.util.Collections.nCopies(
                    recipe.isPot() ? ingredients.size() : recipe.width() * recipe.height(), ItemStack.EMPTY));
            var demands = new ArrayList<Demand>();
            int present = 0;
            for (int i = 0; i < ingredients.size(); i++) {
                var ingredient = ingredients.get(i);
                if (ingredient.isEmpty()) continue;
                int flag = 1 << i;
                present |= flag;
                boolean foodSlot = (plan.foodSlots() & flag) != 0;
                if ((plan.provided() & flag) != 0) {
                    if (!KitchenRecipes.isFood(plan.contribution(), level) || !ingredient.test(plan.contribution())) return false;
                    slots.add(new StockSlot(plan.contribution(), i));
                    demands.add(new Demand(i, true, true, ingredient::test));
                } else if (foodSlot) {
                    demands.add(new Demand(i, true, false, cabinetIngredient(level, plan, ingredient)));
                } else {
                    demands.add(new Demand(i, false, false,
                            stack -> !KitchenPreparation.isKnife(stack) && KitchenRecipes.isSupply(stack) && ingredient.test(stack)));
                }
            }
            if ((plan.foodSlots() & ~present) != 0) return false;
            var preparations = new PreparationTrial(level, kitchen, slots, demands);
            if (preparations.assign(input)) {
                if (finish(level, kitchen, recipe, plan, input, commit, preparations)) return true;
                for (StockSlot slot : slots) {
                    slot.next = slot.original.copy();
                    slot.knifeUses = 0;
                }
            }
            return assign(demands, input) && finish(level, kitchen, recipe, plan, input, commit, null);
        }

        private boolean finish(ServerLevel level, BlockPos kitchen, KitchenRecipes.Entry recipe, KitchenRecipes.Plan plan,
                               List<ItemStack> input, boolean commit, @Nullable PreparationTrial preparation) {
            var batch = recipe.bake(input, level);
            if (batch == null || !ItemStack.matches(plan.dish(), batch.output())) return false;

            if (recipe.pot() != null && !recipe.pot().container().isEmpty()) {
                ItemStack serving = recipe.pot().container();
                int needed = batch.output().getCount() * serving.getCount();
                for (StockSlot slot : slots) {
                    if (slot.cabinet || !ItemStack.isSameItemSameComponents(slot.next, serving)) continue;
                    int taken = Math.min(needed, slot.next.getCount());
                    slot.next.shrink(taken);
                    needed -= taken;
                    if (needed == 0) break;
                }
                if (needed > 0) return false;
            }

            Map<StockSlot, Integer> suppliedInputs = commit ? new HashMap<>() : Map.of();
            if (commit) {
                for (StockSlot slot : slots) {
                    var credits = KitchenSupplyCredits.of(slot.container);
                    int used = slot.original.getCount() - slot.next.getCount();
                    if (used > 0 && credits != null && credits.has(slot.index)) suppliedInputs.put(slot, used);
                }
            }
            // A dry run may try several ingredient allocations. Publish only the winning batch.
            var delivery = dishOutput.prepare(level, kitchen, servedFrom, batch.output());
            if (!delivery.remainder().isEmpty() && !insert(level, delivery.remainder())) return false;
            for (ItemStack remain : batch.remainders()) {
                if (!remain.isEmpty() && !insert(level, remain)) return false;
            }
            var byproducts = new ArrayList<ItemStack>();
            for (ItemStack stack : preparation == null ? List.<ItemStack>of() : preparation.generated) {
                if (stack.isEmpty()) continue;
                if (KitchenRecipes.isFood(stack, level) || KitchenRecipes.isSupply(stack)) {
                    if (!insert(level, stack)) return false;
                } else {
                    byproducts.add(stack);
                }
            }
            if (commit) {
                if (preparation != null) preparation.applyTools();
                var cooksWithWeasels = new HashSet<UUID>();
                for (StockSlot slot : slots) {
                    Integer used = suppliedInputs.get(slot);
                    if (used != null && slot.container instanceof FoodCabinet cabinet) {
                        var credits = KitchenSupplyCredits.of(cabinet);
                        if (credits != null) credits.consume(slot.index, slot.original, used, slot.next, cooksWithWeasels);
                        slot.publish();
                        cabinet.setChanged();
                    } else {
                        slot.publish();
                    }
                }
                delivery.publish().run();
                cooksWithWeasels.forEach(owner -> CreatureAdvancements.KITCHEN_TEAM.award(level, owner));
                if (delivery.remainder().getCount() < batch.output().getCount())
                    KitchenAwards.served(level, KitchenAwards.steward(kitchenEntity), cooksWithWeasels, boost);
                for (ItemStack stack : byproducts) {
                    Containers.dropItemStack(level, kitchen.getX() + .5, kitchen.getY() + 1, kitchen.getZ() + .5, stack);
                }
            }
            return true;
        }

        private boolean assign(List<Demand> demands, List<ItemStack> input) {
            Assignment assignment = allocate(demands, slots);
            if (assignment.filled() != demands.size()) return false;
            int[] owners = assignment.owners();
            var units = assignment.units();
            for (int unit = 0; unit < owners.length; unit++) {
                if (owners[unit] == UNMATCHED) continue;
                StockSlot slot = units.get(unit);
                input.set(demands.get(owners[unit]).ingredient(), slot.next.copyWithCount(1));
                slot.next.shrink(1);
            }
            return true;
        }

        private boolean insert(ServerLevel level, ItemStack stack) {
            boolean cabinet = KitchenRecipes.isFood(stack, level);
            if (!cabinet && !KitchenRecipes.isSupply(stack)) return false;
            int remaining = stack.getCount();
            for (boolean merge : new boolean[]{true, false}) {
                for (StockSlot slot : slots) {
                    if (slot.container == null || slot.cabinet != cabinet || !slot.container.canPlaceItem(slot.index, stack)) continue;
                    if (merge ? !ItemStack.isSameItemSameComponents(slot.next, stack) : !slot.next.isEmpty()) continue;
                    int capacity = Math.min(stack.getMaxStackSize(), slot.container.getMaxStackSize(stack));
                    int moved = Math.min(remaining, capacity - slot.next.getCount());
                    if (moved <= 0) continue;
                    slot.next = stack.copyWithCount(slot.next.getCount() + moved);
                    remaining -= moved;
                    if (remaining == 0) return true;
                }
            }
            return false;
        }
    }

    private static final class PreparationTrial {
        private static final int SEARCH_LIMIT = 1024;
        private enum Preparation { BOARD_KNIFE, SUPPLY_KNIFE, HEAT }
        private final ServerLevel level;
        private final List<StockSlot> stock;
        private final List<Demand> demands;
        private final List<StockSlot> knives;
        private final List<Prepared> conversions = new ArrayList<>();
        private final List<ItemStack> generated = new ArrayList<>();
        private final Set<Item> sliced;
        private final @Nullable BlockPos emptyBoard;
        private final boolean hasSlice;
        private int steps;

        private PreparationTrial(ServerLevel level, BlockPos kitchen, List<StockSlot> stock, List<Demand> demands) {
            this.level = level;
            this.stock = stock;
            this.demands = demands;
            var index = KitchenRecipes.preparation(level);
            sliced = index.sliced();
            boolean needsBoard = false;
            for (StockSlot slot : stock) {
                if (!slot.cabinet || slot.next.isEmpty()) continue;
                for (var conversion : index.forStack(slot.next)) {
                    if (!canSupply(slot, conversion)) continue;
                    conversions.add(new Prepared(slot, conversion));
                    needsBoard |= conversion.slicing();
                }
            }
            var boards = needsBoard ? KitchenPreparation.boardsNear(level, kitchen) : List.<KitchenPreparation.Board>of();
            emptyBoard = boards.stream().filter(board -> board.knife().isEmpty()).map(KitchenPreparation.Board::position)
                    .findFirst().orElse(null);
            knives = new ArrayList<>();
            for (var board : boards) {
                if (!board.knife().isEmpty()) knives.add(new StockSlot(board));
            }
            if (emptyBoard != null) {
                stock.stream().filter(slot -> !slot.cabinet && KitchenPreparation.isKnife(slot.next)).forEach(knives::add);
            }
            if (knives.isEmpty()) conversions.removeIf(prepared -> prepared.conversion().slicing());
            hasSlice = !sliced.isEmpty() && stock.stream().anyMatch(slot -> !slot.next.isEmpty()
                    && sliced.contains(slot.next.getItem()) && demands.stream()
                    .anyMatch(demand -> demand.allows(slot) && demand.accepts().test(slot.next)));
        }

        private void applyTools() {
            var usedBoards = new java.util.HashSet<BlockPos>();
            for (var knife : knives) {
                if (knife.knifeUses <= 0) continue;
                knife.next.hurtAndBreak(knife.knifeUses, level, null, ignored -> {});
                if (knife.toolBoard != null) KitchenPreparation.storeKnife(level, knife.toolBoard, knife.next);
                usedBoards.add(knife.toolBoard == null ? emptyBoard : knife.toolBoard);
            }
            for (BlockPos board : usedBoards) {
                level.playSound(null, board, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, .7F, 1.1F);
            }
        }

        private boolean canSupply(StockSlot slot, KitchenPreparation.Conversion conversion) {
            return demands.stream().anyMatch(demand -> demand.allows(slot)
                    && conversion.products().stream().anyMatch(demand.accepts()));
        }

        private boolean assign(List<ItemStack> input) {
            return (hasSlice || !conversions.isEmpty()) && fill(0, input);
        }

        private boolean fill(int row, List<ItemStack> input) {
            if (row == demands.size()) return true;
            if (++steps > SEARCH_LIMIT) return false;
            var demand = demands.get(row);
            // Staged portions are reused before fresh stock. Raw alternatives remain available when a cut is infeasible.
            if (demand.cabinet() && !demand.provided()) {
                for (int i = 0; i < generated.size(); i++) {
                    if (take(row, input, demand, generated.get(i))) return true;
                }
            }
            return direct(row, input, demand, true)
                    || convert(row, input, demand, Preparation.BOARD_KNIFE)
                    || convert(row, input, demand, Preparation.SUPPLY_KNIFE)
                    || direct(row, input, demand, false) || convert(row, input, demand, Preparation.HEAT);
        }

        private boolean direct(int row, List<ItemStack> input, Demand demand, boolean slicedOnly) {
            var seen = new ArrayList<ItemStack>();
            for (StockSlot slot : stock) {
                var stack = slot.next;
                if (stack.isEmpty() || !demand.allows(slot) || slicedOnly != sliced.contains(stack.getItem())
                        || !demand.accepts().test(stack)) continue;
                if (seen.stream().anyMatch(other -> ItemStack.isSameItemSameComponents(other, stack))) continue;
                seen.add(stack);
                if (take(row, input, demand, stack)) return true;
            }
            return false;
        }

        private boolean take(int row, List<ItemStack> input, Demand demand, ItemStack stack) {
            if (stack.isEmpty() || !demand.accepts().test(stack)) return false;
            input.set(demand.ingredient(), stack.copyWithCount(1));
            stack.shrink(1);
            if (fill(row + 1, input)) return true;
            stack.grow(1);
            return false;
        }

        private boolean convert(int row, List<ItemStack> input, Demand demand, Preparation mode) {
            if (!demand.cabinet()) return false;
            boolean slicing = mode != Preparation.HEAT;
            for (var prepared : conversions) {
                var source = prepared.source();
                var conversion = prepared.conversion();
                if (source.next.isEmpty() || conversion.slicing() != slicing || !demand.allows(source)
                        || conversion.products().stream().noneMatch(demand.accepts())) continue;
                var raw = source.next.copyWithCount(1);
                if (!slicing) {
                    if (conversion.matches(raw, ItemStack.EMPTY, level)
                            && stage(row, input, demand, prepared, raw, null)) return true;
                    continue;
                }
                boolean useBoard = mode == Preparation.BOARD_KNIFE;
                for (var knife : knives) {
                    if ((knife.toolBoard != null) == useBoard && knife.knifeAvailable()
                            && conversion.matches(raw, knife.next, level)
                            && stage(row, input, demand, prepared, raw, knife)) return true;
                }
            }
            return false;
        }

        private boolean stage(int row, List<ItemStack> input, Demand demand, Prepared prepared, ItemStack raw,
                              @Nullable StockSlot knife) {
            var outputs = prepared.conversion().outputs(raw, level);
            if (outputs.isEmpty()) return false;
            if (knife != null) knife.knifeUses++;
            var source = prepared.source();
            source.next.shrink(1);
            int start = generated.size();
            outputs.forEach(stack -> generated.add(stack.copy()));
            int possible = knife != null ? generated.size() : start + 1;
            for (int index = start; index < possible; index++) {
                if (take(row, input, demand, generated.get(index))) return true;
            }
            generated.subList(start, generated.size()).clear();
            source.next.grow(1);
            if (knife != null) knife.knifeUses--;
            return false;
        }
    }
}
