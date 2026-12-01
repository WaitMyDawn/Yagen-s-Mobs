package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.config.ClientConfigs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets.Request;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;

final class KitchenRecipePicker extends Screen {
    private static final int ROWS = 6;
    private static final int LIST_HEIGHT = 200;
    private static final int SLOT_SIZE = 18;
    private static final int DETAIL_HEADER = 33;
    private static final String ALL_MODS = "";
    private static final Identifier ARROW = Identifier.withDefaultNamespace("container/furnace/burn_progress");
    private static final Identifier HUNGER = HearthclawCrabs.id("kitchen/hunger");
    private static final Identifier SATURATION = HearthclawCrabs.id("kitchen/saturation");
    private static final Identifier PIN = HearthclawCrabs.id("kitchen/pinned");
    private static final ItemStack POTION = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
    private static final ItemStack BOOK = new ItemStack(Items.BOOK);
    private static final Comparator<Dish> BY_NAME = Comparator.comparing(Dish::name, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Dish::item);
    private final AbstractContainerScreen<?> parent;
    private final @Nullable Identifier selected;
    private final Map<String, List<Dish>> byMod = new TreeMap<>();
    private final Set<String> pinned = new HashSet<>(ClientConfigs.hearthclawFavorites());
    private final List<Button> modButtons = new ArrayList<>();
    private final List<Button> recipeButtons = new ArrayList<>();
    private List<String> groups = List.of();
    private List<Dish> results = List.of();
    private String currentMod = ALL_MODS;
    private EffectFilter effectFilter = EffectFilter.ANY;
    private DishSort sort = DishSort.NAME;
    private boolean reversed;
    private IconButton filterButton;
    private IconButton sortButton;
    private IconButton reverseButton;
    private String query = "";
    private int groupPage;
    private int dishPage;
    private @Nullable Dish inspecting;
    private @Nullable KitchenRecipes.Preview preview;
    private @Nullable RecipeView recipeView;
    private boolean usingJei;
    private int variantPage;
    private Button backToList;
    private PageButton previousVariant;
    private PageButton nextVariant;
    private Button chooseRecipe;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int modWidth;

    private final Map<Identifier, KitchenRecipes.Choice> choices = new LinkedHashMap<>();
    private final java.util.Map<Identifier, KitchenRecipes.Preview> previews = new java.util.HashMap<>();

    void requestCatalog() {
        ClientPlayNetworking.send(new Request(parent.getMenu().containerId, Request.CATALOG, 0, ""));
    }

    void accept(KitchenPackets.Choices data) {
        if (parent.getMenu().containerId != data.container()) return;
        data.choices().forEach(choice -> choices.put(choice.recipe(), choice));
        if (data.complete() && inspecting == null) rebuildWidgets();
    }

    void accept(KitchenPackets.Detail data) {
        if (parent.getMenu().containerId != data.container()) return;
        previews.put(data.preview().choice().recipe(), data.preview());
        if (inspecting != null && inspecting.recipes().get(variantPage).recipe().equals(data.preview().choice().recipe())) {
            turnVariant(0);
        }
    }

    KitchenRecipePicker(AbstractContainerScreen<?> parent, @Nullable Identifier selected) {
        super(KitchenControls.text("order"));
        this.parent = parent;
        this.selected = selected;
    }

    private enum EffectFilter {
        ANY, WITH, WITHOUT;

        boolean accepts(Dish dish) {
            return switch (this) {
                case ANY -> true;
                case WITH -> dish.effects();
                case WITHOUT -> !dish.effects();
            };
        }
    }

    private enum DishSort {
        NAME, NUTRITION, SATURATION, TOTAL, INGREDIENTS, RECIPES;

        Comparator<Dish> order(boolean reversed) {
            if (this == NAME) return reversed ? BY_NAME.reversed() : BY_NAME;
            var metric = Comparator.comparingDouble(this::value);
            return (reversed ? metric : metric.reversed()).thenComparing(BY_NAME);
        }

        private double value(Dish dish) {
            return switch (this) {
                case NAME -> 0;
                case NUTRITION -> dish.nutrition();
                case SATURATION -> dish.saturation();
                case TOTAL -> dish.nutrition() + (double) dish.saturation();
                case INGREDIENTS -> dish.ingredients();
                case RECIPES -> dish.recipes().size();
            };
        }
    }

    private record Dish(Identifier item, ItemStack icon, List<KitchenRecipes.Choice> recipes, String name,
                        int nutrition, float saturation, boolean effects, int ingredients) {
        static Dish of(Identifier id, List<KitchenRecipes.Choice> choices) {
            var icon = choices.getFirst().dish().copyWithCount(1);
            var food = icon.get(DataComponents.FOOD);
            boolean effects = choices.stream().map(KitchenRecipes.Choice::dish).anyMatch(Dish::hasEffects);
            int max = choices.stream().mapToInt(KitchenRecipes.Choice::ingredientCount).max().orElse(0);
            return new Dish(id, icon, List.copyOf(choices), icon.getHoverName().getString(),
                    food == null ? 0 : food.nutrition(), food == null ? 0 : food.saturation(), effects, max);
        }

        private static boolean hasEffects(ItemStack stack) {
            var stew = stack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
            if (stew != null && !stew.effects().isEmpty()) return true;
            var consumable = stack.get(DataComponents.CONSUMABLE);
            return consumable != null && consumable.onConsumeEffects().stream()
                    .anyMatch(effect -> effect instanceof ApplyStatusEffectsConsumeEffect applied
                            && applied.probability() > 0 && !applied.effects().isEmpty());
        }
    }

    interface RecipeView {
        int width();
        int height();
        void tick();
        void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY);
    }

    @Override
    protected void init() {
        if (inspecting != null) {
            initPreview();
            return;
        }
        panelWidth = Math.min(width - 12, 306);
        panelHeight = LIST_HEIGHT;
        modWidth = Math.min(97, panelWidth / 3);
        centerPanel();
        byMod.clear();
        var all = new ArrayList<Dish>();
        byMod.put(ALL_MODS, all);
        modButtons.clear();
        recipeButtons.clear();
        if (minecraft != null && minecraft.level != null) {
            var byItem = new LinkedHashMap<Identifier, List<KitchenRecipes.Choice>>();
            for (var choice : choices.values()) {
                Identifier id = BuiltInRegistries.ITEM.getKey(choice.dish().getItem());
                byItem.computeIfAbsent(id, ignored -> new ArrayList<>()).add(choice);
            }
            byItem.forEach((id, recipes) -> {
                var dish = Dish.of(id, recipes);
                all.add(dish);
                byMod.computeIfAbsent(id.getNamespace(), ignored -> new ArrayList<>()).add(dish);
            });
        }
        groups = List.copyOf(byMod.keySet());
        if (!byMod.containsKey(currentMod)) {
            currentMod = ALL_MODS;
            dishPage = 0;
        }
        groupPage = groups.indexOf(currentMod) / ROWS;

        int toolsX = left + panelWidth - 68;
        int searchX = left + modWidth + 10;
        var search = new EditBox(font, searchX, top + 24, Math.max(1, toolsX - searchX - 4), 18,
                KitchenControls.text("search"));
        search.setHint(KitchenControls.text("search"));
        search.setMaxLength(100);
        search.setValue(query);
        addRenderableWidget(search);
        search.setResponder(value -> {
            query = value;
            restartResults();
        });
        filterButton = addRenderableWidget(new IconButton(toolsX, top + 23, button -> {
            var options = EffectFilter.values();
            effectFilter = options[(effectFilter.ordinal() + 1) % options.length];
            restartResults();
        }, this::drawEffectFilter));
        sortButton = addRenderableWidget(new IconButton(toolsX + 21, top + 23, button -> {
            var modes = DishSort.values();
            sort = modes[(sort.ordinal() + 1) % modes.length];
            restartResults();
        }, this::drawSort));
        reverseButton = addRenderableWidget(new IconButton(toolsX + 42, top + 23, button -> {
            reversed = !reversed;
            restartResults();
        }, this::drawSortDirection));

        for (int i = 0; i < ROWS; i++) {
            int row = i;
            int y = top + 48 + row * 21;
            modButtons.add(addRenderableWidget(Button.builder(Component.empty(), button -> {
                currentMod = groups.get(groupPage * ROWS + row);
                dishPage = 0;
                refresh();
            }).bounds(left + 7, y, modWidth, 19).build()));
            recipeButtons.add(addRenderableWidget(new DishRow(left + modWidth + 10, y,
                    panelWidth - modWidth - 17, button -> inspect(row))));
        }
        addRenderableWidget(new PageButton(left + 8, top + 177, false, button -> turnGroups(-1), true));
        addRenderableWidget(new PageButton(left + modWidth - 17, top + 177, true, button -> turnGroups(1), true));
        addRenderableWidget(new PageButton(left + modWidth + 13, top + 177, false, button -> turnDishes(-1), true));
        addRenderableWidget(new PageButton(left + panelWidth - 29, top + 177, true, button -> turnDishes(1), true));
        refresh();
    }

    private void refresh() {
        String needle = query.strip().toLowerCase(Locale.ROOT);
        var available = byMod.getOrDefault(currentMod, List.of());
        var exact = available.stream().filter(dish -> dish.item().toString().equals(needle)).findFirst();
        var matching = exact.isPresent() ? exact.stream() : available.stream()
                .filter(dish -> needle.isEmpty() || dish.name().toLowerCase(Locale.ROOT).contains(needle)
                        || dish.item().toString().contains(needle)
                        || dish.recipes().stream().anyMatch(choice -> choice.recipe().toString().contains(needle)));
        results = matching
                .filter(effectFilter::accepts)
                .sorted(Comparator.comparingInt((Dish dish) -> isPinned(dish) ? 0 : 1).thenComparing(sort.order(reversed)))
                .toList();
        dishPage = Math.min(dishPage, Math.max(0, (results.size() - 1) / ROWS));
        describe(filterButton, "filter_" + key(effectFilter));
        describe(sortButton, "sort_" + key(sort));
        describe(reverseButton, reversed ? "sort_reverse" : "sort_normal");
        for (int i = 0; i < ROWS; i++) {
            int group = groupPage * ROWS + i;
            Button mod = modButtons.get(i);
            mod.visible = group < groups.size();
            mod.active = mod.visible && !groups.get(group).equals(currentMod);
            if (mod.visible) {
                String id = groups.get(group);
                Component label = groupName(id);
                mod.setMessage(Component.literal(font.plainSubstrByWidth(label.getString(), modWidth - 7)));
                mod.setTooltip(Tooltip.create(label));
            }

            int index = dishPage * ROWS + i;
            Button recipe = recipeButtons.get(i);
            recipe.visible = index < results.size();
            if (recipe.visible) {
                var dish = results.get(index);
                recipe.setMessage(dish.icon().getHoverName());
                recipe.setTooltip(Tooltip.create(recipe.getMessage().copy().append("\n")
                        .append(KitchenControls.text("dish_metrics", dish.nutrition(),
                                String.format(Locale.ROOT, "%.1f", dish.saturation()), dish.ingredients(), dish.recipes().size()))
                        .append("\n").append(KitchenControls.text(isPinned(dish) ? "unpin" : "pin"))));
            }
        }
    }

    private void restartResults() {
        dishPage = 0;
        refresh();
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    private static void describe(Button button, String key) {
        var description = KitchenControls.text(key);
        button.setMessage(description);
        button.setTooltip(Tooltip.create(description));
    }

    private boolean isPinned(Dish dish) {
        return pinned.contains(dish.item().toString());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubleClick) {
        if (click.button() == InputConstants.MOUSE_BUTTON_RIGHT && inspecting == null) {
            for (int row = 0; row < recipeButtons.size(); row++) {
                var widget = recipeButtons.get(row);
                if (!widget.isMouseOver(click.x(), click.y())) continue;
                var id = results.get(dishPage * ROWS + row).item().toString();
                boolean added = pinned.add(id);
                if (!added) pinned.remove(id);
                ClientConfigs.setHearthclawFavorites(pinned.stream().sorted().toList());
                widget.playDownSound(minecraft.getSoundManager());
                if (added) dishPage = 0;
                refresh();
                return true;
            }
        }
        return super.mouseClicked(click, doubleClick);
    }

    private static Component groupName(String id) {
        if (id.equals(ALL_MODS)) return KitchenControls.text("all_mods");
        if (id.equals("minecraft")) return Component.literal("Minecraft");
        return Component.literal(FabricLoader.getInstance().getModContainer(id)
                .map(container -> container.getMetadata().getName()).orElse(id));
    }

    private void inspect(int row) {
        int index = dishPage * ROWS + row;
        if (index >= results.size()) return;
        inspecting = results.get(index);
        variantPage = 0;
        for (int i = 0; i < inspecting.recipes().size(); i++) {
            if (inspecting.recipes().get(i).recipe().equals(selected)) {
                variantPage = i;
                break;
            }
        }
        rebuildWidgets();
    }

    private void initPreview() {
        backToList = addRenderableWidget(Button.builder(Component.literal("↩"), button -> onClose())
                .size(20, 20).tooltip(Tooltip.create(KitchenControls.text("dish_list"))).build());
        previousVariant = addRenderableWidget(new PageButton(0, 0, false, button -> turnVariant(-1), true));
        nextVariant = addRenderableWidget(new PageButton(0, 0, true, button -> turnVariant(1), true));
        chooseRecipe = addRenderableWidget(Button.builder(KitchenControls.text("use_recipe"), button -> confirm())
                .size(84, 20).build());
        turnVariant(0);
    }

    private void turnVariant(int direction) {
        if (inspecting == null || minecraft == null || minecraft.level == null) return;
        var recipes = inspecting.recipes();
        variantPage = Math.clamp(variantPage + direction, 0, recipes.size() - 1);
        var id = recipes.get(variantPage).recipe();
        preview = previews.get(id);
        if (preview == null) ClientPlayNetworking.send(new Request(parent.getMenu().containerId, Request.DETAIL, 0, id.toString()));
        recipeView = preview != null && FabricLoader.getInstance().isModLoaded("jei") ? HearthclawJei.view(preview.choice()) : null;
        usingJei = recipeView != null;
        if (!usingJei) recipeView = nativePotView();
        previousVariant.visible = variantPage > 0;
        nextVariant.visible = variantPage < recipes.size() - 1;
        chooseRecipe.active = preview != null && !id.equals(selected);
        chooseRecipe.setMessage(KitchenControls.text(id.equals(selected) ? "using_recipe" : "use_recipe"));
        fitPreview();
    }

    private void fitPreview() {
        int recipeWidth = recipeView == null ? 0 : recipeView.width();
        int titleWidth = inspecting == null ? 0 : font.width(inspecting.icon().getHoverName());
        panelWidth = Math.min(Math.min(width - 12, 290), Math.max(192, Math.max(recipeWidth, titleWidth) + 16));
        panelHeight = DETAIL_HEADER + previewHeight() + 29;
        centerPanel();
        int footer = top + panelHeight - 25;
        backToList.setPosition(left + 6, footer);
        previousVariant.setPosition(left + 27, footer + 4);
        nextVariant.setPosition(left + 76, footer + 4);
        chooseRecipe.setPosition(left + panelWidth - chooseRecipe.getWidth() - 6, footer);
    }

    private void centerPanel() {
        left = (width - panelWidth) / 2;
        top = Math.max(2, (height - panelHeight) / 2);
    }

    private int previewHeight() {
        if (recipeView != null) return recipeView.height() + 4;
        if (preview == null) return 22;
        return preview.rows() * SLOT_SIZE + (preview.serving().isEmpty() ? 0 : 22) + 4;
    }

    void discardJeiView() {
        if (!usingJei) return;
        usingJei = false;
        recipeView = nativePotView();
        fitPreview();
    }

    private @Nullable RecipeView nativePotView() {
        return preview != null && preview.choice().station().equals("cooking_pot") && FabricLoader.getInstance().isModLoaded("farmersdelight")
                ? new NativePotScreen.RecipeView(preview) : null;
    }

    private void confirm() {
        if (preview == null || minecraft == null || minecraft.player == null || minecraft.player.containerMenu != parent.getMenu()) return;
        ClientPlayNetworking.send(new Request(parent.getMenu().containerId, Request.DISH, 0, preview.choice().recipe().toString()));
        returnToKitchen();
    }

    private void turnGroups(int direction) {
        groupPage = Math.clamp(groupPage + direction, 0, Math.max(0, (groups.size() - 1) / ROWS));
        refresh();
    }

    private void turnDishes(int direction) {
        dishPage = Math.clamp(dishPage + direction, 0, Math.max(0, (results.size() - 1) / ROWS));
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
        super.renderBackground(graphics, mouseX, mouseY, tick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFF333333);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + panelHeight - 1, 0xFFC6C6C6);
        super.render(graphics, mouseX, mouseY, tick);
        if (inspecting != null) {
            renderPreview(graphics, mouseX, mouseY);
            return;
        }
        graphics.drawString(font, title, left + 7, top + 8, 0xFF373737, false);
        for (int i = 0; i < ROWS; i++) {
            Button button = recipeButtons.get(i);
            if (!button.visible) continue;
            var dish = results.get(dishPage * ROWS + i);
            graphics.renderItem(dish.icon(), button.getX() + 3, button.getY() + 1);
            boolean pinned = isPinned(dish);
            if (pinned) graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PIN, button.getX() + 22, button.getY() + 5, 9, 9);
            boolean alternatives = dish.recipes().size() > 1;
            Component count = KitchenControls.text("recipe_count", dish.recipes().size());
            int countWidth = alternatives ? font.width(count) + 8 : 0;
            int labelX = pinned ? 33 : 23;
            String label = font.plainSubstrByWidth(dish.name(), Math.max(0, button.getWidth() - labelX - 4 - countWidth));
            graphics.drawString(font, label, button.getX() + labelX, button.getY() + 5, 0xFFFFFFFF);
            if (alternatives) graphics.drawString(font, count,
                    button.getX() + button.getWidth() - countWidth + 4, button.getY() + 5, 0xFFD2D2D2);
        }
        drawPage(graphics, groupPage, groups.size(), left + modWidth / 2 + 7);
        drawPage(graphics, dishPage, results.size(), left + modWidth + (panelWidth - modWidth) / 2);
    }

    private void drawEffectFilter(GuiGraphics graphics, int x, int y) {
        if (effectFilter == EffectFilter.ANY) {
            graphics.fill(x + 6, y + 9, x + 14, y + 11, 0xFFE4E4E4);
            return;
        }
        graphics.renderItem(POTION, x + 2, y + 2);
        if (effectFilter == EffectFilter.WITHOUT) {
            graphics.nextStratum();
            for (int i = 0; i < 12; i++) graphics.fill(x + 4 + i, y + 15 - i, x + 6 + i, y + 17 - i, 0xFFF35555);
        }
    }

    private void drawSort(GuiGraphics graphics, int x, int y) {
        switch (sort) {
            case NAME -> graphics.fill(x + 6, y + 9, x + 14, y + 11, 0xFFE4E4E4);
            case NUTRITION -> graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HUNGER, x + 5, y + 5, 9, 9);
            case SATURATION -> graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SATURATION, x + 5, y + 5, 9, 9);
            case TOTAL -> {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HUNGER, x + 1, y + 5, 9, 9);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SATURATION, x + 10, y + 5, 9, 9);
            }
            case INGREDIENTS -> {
                for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) {
                    int cellX = x + 4 + 4 * col, cellY = y + 4 + 4 * row;
                    graphics.fill(cellX, cellY, cellX + 3, cellY + 3, 0xFFE4E4E4);
                }
            }
            case RECIPES -> graphics.renderItem(BOOK, x + 2, y + 2);
        }
    }

    private void drawSortDirection(GuiGraphics graphics, int x, int y) {
        int color = 0xFFE4E4E4;
        graphics.fill(x + 9, y + 4, x + 11, y + 16, color);
        for (int step = 0; step < 5; step++) {
            int tipY = y + (reversed ? 4 + step : 15 - step);
            graphics.fill(x + 9 - step, tipY, x + 11 + step, tipY + 1, color);
        }
    }

    private static final class DishRow extends Button {
        DishRow(int x, int y, int width, OnPress onPress) {
            super(x, y, width, 19, Component.empty(), onPress, DEFAULT_NARRATION);
        }

        @Override protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
            renderDefaultSprite(graphics);
        }
    }

    @FunctionalInterface
    private interface Glyph {
        void draw(GuiGraphics graphics, int x, int y);
    }

    private static final class IconButton extends Button {
        private final Glyph glyph;

        IconButton(int x, int y, OnPress onPress, Glyph glyph) {
            super(x, y, 20, 20, Component.empty(), onPress, DEFAULT_NARRATION);
            this.glyph = glyph;
        }

        @Override protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
            renderDefaultSprite(graphics);
            glyph.draw(graphics, getX(), getY());
        }
    }

    private void renderPreview(GuiGraphics graphics, int mouseX, int mouseY) {
        int variants = inspecting.recipes().size();
        if (variants > 1) {
            String page = (variantPage + 1) + "/" + variants;
            graphics.drawString(font, page, left + 63 - font.width(page) / 2, top + panelHeight - 19, 0xFF373737, false);
        }
        var recipe = preview;
        if (recipe == null || minecraft == null || minecraft.level == null) return;
        int center = left + panelWidth / 2;
        String dish = font.plainSubstrByWidth(recipe.choice().dish().getHoverName().getString(), panelWidth - 12);
        graphics.drawString(font, dish, center - font.width(dish) / 2, top + 6, 0xFF373737, false);
        var station = Component.translatable("menu.yagens_mobs.hearthclaw_" + recipe.choice().station());
        if (recipe.shapeless()) station.append(" · ").append(KitchenControls.text("shapeless"));
        graphics.drawString(font, station, center - font.width(station) / 2, top + 18, 0xFF565656, false);
        int contentY = top + DETAIL_HEADER;
        if (recipeView != null) {
            recipeView.render(graphics, center - recipeView.width() / 2, contentY, mouseX, mouseY);
        } else {
            renderSlots(graphics, recipe, center, contentY, mouseX, mouseY);
        }
    }

    private void renderSlots(GuiGraphics graphics, KitchenRecipes.Preview recipe, int center, int inputY, int mouseX, int mouseY) {
        int inputWidth = recipe.columns() * SLOT_SIZE;
        int inputHeight = recipe.rows() * SLOT_SIZE;
        int inputX = center - (inputWidth + 29 + SLOT_SIZE) / 2;
        int outputX = inputX + inputWidth + 29;
        int outputY = inputY + (inputHeight - SLOT_SIZE) / 2;
        long cycle = minecraft.level.getGameTime() / 30;
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < recipe.columns() * recipe.rows(); i++) {
            var options = i < recipe.inputs().size() ? recipe.inputs().get(i) : List.<ItemStack>of();
            ItemStack stack = options.isEmpty() ? ItemStack.EMPTY : options.get(Math.floorMod(cycle, options.size()));
            int x = inputX + i % recipe.columns() * SLOT_SIZE;
            int y = inputY + i / recipe.columns() * SLOT_SIZE;
            drawSlot(graphics, stack, x, y);
            if (isOverSlot(mouseX, mouseY, x, y)) hovered = stack;
        }
        if (!recipe.serving().isEmpty()) {
            var servingLabel = Component.translatable("menu.yagens_mobs.hearthclaw_serving_supplies");
            int x = center - (22 + font.width(servingLabel)) / 2;
            int y = inputY + inputHeight + 4;
            drawSlot(graphics, recipe.serving(), x, y);
            graphics.drawString(font, servingLabel, x + 22, y + 5, 0xFF565656, false);
            if (isOverSlot(mouseX, mouseY, x, y)) hovered = recipe.serving();
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW, outputX - 25, outputY + 1, 21, 16);
        drawSlot(graphics, recipe.choice().dish(), outputX, outputY);
        if (isOverSlot(mouseX, mouseY, outputX, outputY)) hovered = recipe.choice().dish();
        if (!hovered.isEmpty()) graphics.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
    }

    private void drawSlot(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, KitchenScreens.CHEST, x, y, 7, 17, 18, 18, 256, 256);
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, x + 1, y + 1);
            graphics.renderItemDecorations(font, stack, x + 1, y + 1);
        }
    }

    private static boolean isOverSlot(int mouseX, int mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= y && mouseY < y + SLOT_SIZE;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int x, int y, float tick) {
        // Draw the world blur before the picker panel while retaining Screen's widget rendering.
    }

    private void drawPage(GuiGraphics graphics, int page, int size, int x) {
        String label = (page + 1) + "/" + Math.max(1, (size + ROWS - 1) / ROWS);
        graphics.drawString(font, label, x - font.width(label) / 2, top + 181, 0xFF373737, false);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void tick() {
        if (recipeView != null) recipeView.tick();
    }

    @Override
    public void onClose() {
        if (inspecting != null) {
            inspecting = null;
            preview = null;
            recipeView = null;
            usingJei = false;
            rebuildWidgets();
            return;
        }
        returnToKitchen();
    }

    private void returnToKitchen() {
        if (minecraft != null && minecraft.player != null && minecraft.player.containerMenu == parent.getMenu()) {
            minecraft.setScreen(parent);
        } else {
            super.onClose();
        }
    }
}
