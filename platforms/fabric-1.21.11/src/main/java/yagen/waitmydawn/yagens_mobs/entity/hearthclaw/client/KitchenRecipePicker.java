package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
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
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets.Request;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;

final class KitchenRecipePicker extends Screen {
    private static final int ROWS = 6;
    private static final int LIST_HEIGHT = 200;
    private static final int SLOT_SIZE = 18;
    private static final int DETAIL_HEADER = 33;
    private static final Identifier ARROW = Identifier.withDefaultNamespace("container/furnace/burn_progress");
    private final AbstractContainerScreen<?> parent;
    private final @Nullable Identifier selected;
    private final Map<String, List<Dish>> byMod = new TreeMap<>();
    private final List<Button> modButtons = new ArrayList<>();
    private final List<Button> recipeButtons = new ArrayList<>();
    private List<String> groups = List.of();
    private List<Dish> results = List.of();
    private @Nullable String currentMod;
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
    private final List<KitchenRecipes.Choice> choices = new ArrayList<>();
    private final java.util.Map<Identifier, KitchenRecipes.Preview> previews = new java.util.HashMap<>();

    void requestCatalog() {
        ClientPlayNetworking.send(new Request(parent.getMenu().containerId, Request.CATALOG, 0, ""));
    }

    void accept(KitchenPackets.Choices data) {
        if (parent.getMenu().containerId != data.container()) return;
        choices.addAll(data.choices());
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

    private record Dish(Identifier item, ItemStack icon, List<KitchenRecipes.Choice> recipes) {}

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
        modButtons.clear();
        recipeButtons.clear();
        if (minecraft != null && minecraft.level != null) {
            var byItem = new LinkedHashMap<Identifier, List<KitchenRecipes.Choice>>();
            for (var choice : choices) {
                Identifier id = BuiltInRegistries.ITEM.getKey(choice.dish().getItem());
                byItem.computeIfAbsent(id, ignored -> new ArrayList<>()).add(choice);
                if (choice.recipe().equals(selected) && currentMod == null) currentMod = id.getNamespace();
            }
            byItem.forEach((id, recipes) -> {
                recipes.sort(Comparator.comparing(KitchenRecipes.Choice::recipe));
                byMod.computeIfAbsent(id.getNamespace(), ignored -> new ArrayList<>())
                        .add(new Dish(id, recipes.getFirst().dish().copyWithCount(1), List.copyOf(recipes)));
            });
        }
        groups = List.copyOf(byMod.keySet());
        int initialMod = currentMod == null ? -1 : groups.indexOf(currentMod);
        if (initialMod < 0) {
            currentMod = groups.isEmpty() ? null : groups.getFirst();
            dishPage = 0;
        }
        groupPage = Math.max(0, initialMod) / ROWS;

        var search = new EditBox(font, left + modWidth + 10, top + 24, panelWidth - modWidth - 18, 18,
                KitchenControls.text("search"));
        search.setHint(KitchenControls.text("search"));
        search.setMaxLength(100);
        search.setValue(query);
        addRenderableWidget(search);
        search.setResponder(value -> {
            query = value;
            dishPage = 0;
            refresh();
        });

        for (int i = 0; i < ROWS; i++) {
            int row = i;
            int y = top + 48 + row * 21;
            modButtons.add(addRenderableWidget(Button.builder(Component.empty(), button -> {
                currentMod = groups.get(groupPage * ROWS + row);
                dishPage = 0;
                refresh();
            }).bounds(left + 7, y, modWidth, 19).build()));
            recipeButtons.add(addRenderableWidget(Button.builder(Component.empty(), button -> inspect(row))
                    .bounds(left + modWidth + 10, y, panelWidth - modWidth - 17, 19).build()));
        }
        addRenderableWidget(new PageButton(left + 8, top + 177, false, button -> turnGroups(-1), true));
        addRenderableWidget(new PageButton(left + modWidth - 17, top + 177, true, button -> turnGroups(1), true));
        addRenderableWidget(new PageButton(left + modWidth + 13, top + 177, false, button -> turnDishes(-1), true));
        addRenderableWidget(new PageButton(left + panelWidth - 29, top + 177, true, button -> turnDishes(1), true));
        refresh();
    }

    private void refresh() {
        String needle = query.strip().toLowerCase(Locale.ROOT);
        var available = byMod.getOrDefault(currentMod == null ? "" : currentMod, List.of());
        var exactItem = available.stream().filter(dish -> dish.item().toString().equals(needle)).findFirst();
        results = exactItem.map(List::of).orElseGet(() -> available.stream()
                .filter(dish -> needle.isEmpty() || dish.icon().getHoverName().getString().toLowerCase(Locale.ROOT).contains(needle)
                        || dish.item().toString().contains(needle)
                        || dish.recipes().stream().anyMatch(choice -> choice.recipe().toString().contains(needle)))
                .sorted(Comparator.comparing((Dish dish) -> dish.icon().getHoverName().getString()).thenComparing(Dish::item))
                .toList());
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
                recipe.setTooltip(Tooltip.create(dish.icon().getHoverName().copy().append("\n")
                        .append(KitchenControls.text("recipe_count", dish.recipes().size()))));
            }
        }
    }

    private static Component groupName(String id) {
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
            boolean alternatives = dish.recipes().size() > 1;
            Component count = KitchenControls.text("recipe_count", dish.recipes().size());
            int countWidth = alternatives ? font.width(count) + 10 : 0;
            String label = font.plainSubstrByWidth(dish.icon().getHoverName().getString(), button.getWidth() - 27 - countWidth);
            graphics.drawString(font, label, button.getX() + 23, button.getY() + 5, 0xFFFFFFFF);
            if (alternatives) graphics.drawString(font, count,
                    button.getX() + button.getWidth() - countWidth + 5, button.getY() + 5, 0xFFD2D2D2);
        }
        drawPage(graphics, groupPage, groups.size(), left + modWidth / 2 + 7);
        drawPage(graphics, dishPage, results.size(), left + modWidth + (panelWidth - modWidth) / 2);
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
