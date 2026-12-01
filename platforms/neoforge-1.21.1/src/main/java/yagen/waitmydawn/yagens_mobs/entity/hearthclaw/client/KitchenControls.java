package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenMenus;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets.Request;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT)
public final class KitchenControls {
    @Nullable private static KitchenControls current;
    private final AbstractContainerScreen<?> screen;
    private final KitchenMenus.Context context;
    private final PageButton previous;
    private final PageButton next;
    private final BusinessButton open;
    private final EditBox limit;
    private final DishButton order;
    private boolean syncing;
    private boolean edited;
    private boolean draggingFromInventory;
    private int pendingOrderRelease = -1;
    private @Nullable KitchenMenus.View last;

    private KitchenControls(AbstractContainerScreen<?> screen, KitchenMenus.Context context) {
        this.screen = screen;
        this.context = context;
        previous = new PageButton(0, 0, false, button -> turn(-1), true);
        next = new PageButton(0, 0, true, button -> turn(1), true);
        open = new BusinessButton(button -> send(Request.TOGGLE, 0, ""));
        limit = new EditBox(Minecraft.getInstance().font, 0, 0, 37, 18, text("limit"));
        limit.setMaxLength(10);
        limit.setFilter(value -> value.chars().allMatch(c -> c >= '0' && c <= '9'));
        limit.setHint(Component.literal("∞"));
        limit.setTooltip(Tooltip.create(text("limit_hint")));
        limit.setResponder(value -> { if (!syncing) edited = true; });
        order = new DishButton(button -> {
            var client = Minecraft.getInstance();
            if (client.level != null) client.setScreen(new KitchenRecipePicker(screen, context.view().order()));
        });
        layout();
        refresh();
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || !(screen.getMenu() instanceof KitchenMenus.Page page)) return;
        var controls = new KitchenControls(screen, page.context());
        current = controls;
        event.addListener(controls.previous);
        event.addListener(controls.open);
        event.addListener(controls.limit);
        event.addListener(controls.order);
        event.addListener(controls.next);
    }

    @SubscribeEvent
    public static void recipes(RecipesUpdatedEvent event) {
        KitchenRecipes.invalidate(event.getRecipeManager());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void closeRecipePickerAtShutdown(GameShuttingDownEvent event) {
        var game = Minecraft.getInstance();
        if (game.isSameThread() && game.screen instanceof KitchenRecipePicker) {
            // JEI's ingredient renderer can be torn down before the final frame.
            game.setScreen(null);
        }
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Pre event) {
        var controls = current;
        if (controls == null || controls.screen != event.getScreen()) return;
        controls.layout();
        controls.refresh();
        controls.order.dropReady = controls.acceptsDish(controls.screen.getMenu().getCarried());
    }

    @SubscribeEvent
    public static void closing(ScreenEvent.Closing event) {
        var controls = current;
        if (controls == null || controls.screen != event.getScreen()) return;
        controls.commit();
        current = null;
    }

    @SubscribeEvent
    public static void mouse(ScreenEvent.MouseButtonPressed.Pre event) {
        var controls = current;
        if (controls == null || controls.screen != event.getScreen()) return;
        int button = event.getButton();
        if (controls.pendingOrderRelease == button) controls.pendingOrderRelease = -1;
        controls.draggingFromInventory = false;
        if (!controls.limit.isMouseOver(event.getMouseX(), event.getMouseY())) controls.commit();
        boolean onOrder = controls.order.isMouseOver(event.getMouseX(), event.getMouseY());
        if (onOrder && button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            controls.send(Request.CLEAR, 0, "");
            controls.pendingOrderRelease = button;
            event.setCanceled(true);
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            ItemStack carried = controls.screen.getMenu().getCarried();
            if (onOrder && !carried.isEmpty()) {
                controls.selectDish(carried);
                controls.pendingOrderRelease = button;
                event.setCanceled(true);
            } else if (carried.isEmpty() && !Screen.hasShiftDown()) {
                controls.draggingFromInventory = controls.overInventorySlot(event.getMouseX(), event.getMouseY());
            }
        }
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        var controls = current;
        if (controls == null || controls.screen != event.getScreen()) return;
        if (controls.pendingOrderRelease == event.getButton()) {
            // The header lies outside the container. Releasing a consumed click there would drop the carried stack.
            controls.pendingOrderRelease = -1;
            event.setCanceled(true);
            return;
        }
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return;
        boolean dragging = controls.draggingFromInventory;
        controls.draggingFromInventory = false;
        if (!dragging || !controls.order.isMouseOver(event.getMouseX(), event.getMouseY())) return;
        ItemStack stack = controls.screen.getMenu().getCarried();
        if (stack.isEmpty()) return;
        controls.selectDish(stack);
        // Vanilla still releases the original slot click and clears its drag state.
    }

    private boolean overInventorySlot(double mouseX, double mouseY) {
        double x = mouseX - screen.getGuiLeft(), y = mouseY - screen.getGuiTop();
        return screen.getMenu().slots.stream().anyMatch(slot -> slot.container instanceof Inventory && slot.isActive()
                && x >= slot.x && x < slot.x + 16 && y >= slot.y && y < slot.y + 16);
    }

    static @Nullable KitchenControls on(AbstractContainerScreen<?> screen) {
        return current != null && current.screen == screen ? current : null;
    }

    Rect2i orderArea() {
        return new Rect2i(order.getX(), order.getY(), order.getWidth(), order.getHeight());
    }

    boolean acceptsDish(ItemStack stack) {
        var level = Minecraft.getInstance().level;
        return level != null && KitchenRecipes.hasOrderFor(level, stack);
    }

    void selectDish(ItemStack stack) {
        var game = Minecraft.getInstance();
        if (game.level == null || game.player == null || game.player.containerMenu != screen.getMenu()) return;
        var recipe = KitchenRecipes.orderFor(game.level, stack, context.view().order());
        if (recipe == null) {
            game.player.displayClientMessage(text("drop_unavailable", stack.getHoverName()), true);
            return;
        }
        commit();
        send(Request.DISH, 0, recipe.toString());
    }

    @SubscribeEvent
    public static void key(ScreenEvent.KeyPressed.Pre event) {
        var controls = current;
        if (controls == null || controls.screen != event.getScreen() || !controls.limit.isFocused()) return;
        if (event.getKeyCode() == GLFW.GLFW_KEY_ENTER || event.getKeyCode() == GLFW.GLFW_KEY_KP_ENTER) {
            controls.commit();
            controls.limit.setFocused(false);
            event.setCanceled(true);
        } else if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) {
            controls.commit();
        }
    }

    private void turn(int direction) {
        commit();
        send(Request.TURN, KitchenMenus.turn(context.page(), direction), "");
    }

    private void send(int operation, int number, String value) {
        PacketDistributor.sendToServer(new Request(screen.getMenu().containerId, operation, number, value));
    }

    private void commit() {
        if (!edited) return;
        edited = false;
        String value = limit.getValue();
        int number = -1;
        if (!value.isEmpty()) {
            try {
                number = Integer.parseInt(value);
            } catch (NumberFormatException invalid) {
                last = null;
                refresh();
                return;
            }
        }
        send(Request.LIMIT, number, "");
    }

    private void refresh() {
        var view = context.view();
        if (view.equals(last)) return;
        last = view;
        open.setMessage(text(view.open() ? "open" : "closed"));
        open.running = view.open();
        open.setTooltip(Tooltip.create(open.getMessage().copy().append("\n")
                .append(text(view.powered() ? "powered_hint" : "business_hint"))));
        limit.setEditable(view.open());
        limit.active = view.open();
        if (!edited || !view.open()) {
            syncing = true;
            limit.setValue(view.remaining() < 0 ? "" : Integer.toString(view.remaining()));
            syncing = false;
            if (!view.open()) edited = false;
        }
        order.setMessage(text(view.order() == null ? "order" : "ordered"));
        order.dish = ItemStack.EMPTY;
        var recipeId = view.order() == null ? view.daily() : view.order();
        var level = Minecraft.getInstance().level;
        if (recipeId != null && level != null) {
            order.dish = level.getRecipeManager().byKey(recipeId)
                    .map(recipe -> recipe.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY);
        }
        Component tooltip;
        if (recipeId == null) {
            tooltip = text("order_hint");
        } else {
            Component name = order.dish.isEmpty() ? Component.literal(recipeId.toString()) : order.dish.getHoverName();
            tooltip = text(view.order() == null ? "daily_hint" : "ordered_hint", name);
        }
        order.setTooltip(Tooltip.create(tooltip.copy().append("\n").append(text("drop_hint"))));
    }

    private void layout() {
        int start = Math.clamp(screen.getGuiLeft() + (screen.getXSize() - 136) / 2, 2, Math.max(2, screen.width - 138));
        int y = screen.getGuiTop() - 22;
        if (y < 2) y = Math.min(screen.height - 19, screen.getGuiTop() + screen.getYSize() + 2);
        previous.setPosition(start, y + 3);
        open.setPosition(start + 24, y);
        limit.setPosition(start + 48, y + 1);
        order.setPosition(start + 89, y);
        next.setPosition(start + 113, y + 3);
    }

    static Component text(String key, Object... arguments) {
        return Component.translatable("screen.yagens_mobs.hearthclaw." + key, arguments);
    }

    private static final class DishButton extends Button {
        private ItemStack dish = ItemStack.EMPTY;
        private boolean dropReady;

        private DishButton(OnPress press) {
            super(0, 0, 20, 20, text("order"), press, DEFAULT_NARRATION);
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
            if (dish.isEmpty()) graphics.drawCenteredString(font, "?", getX() + 10, getY() + 6, color);
            else graphics.renderItem(dish, getX() + 2, getY() + 2);
            if (dropReady) graphics.renderOutline(getX(), getY(), getWidth(), getHeight(), 0xFFFFD56B);
        }
    }

    private static final class BusinessButton extends Button {
        private static final ItemStack CAMPFIRE = new ItemStack(Items.CAMPFIRE);
        private static final ResourceLocation UNLIT = HearthclawCrabs.id("textures/gui/hearthclaw_campfire_unlit.png");
        private boolean running;

        private BusinessButton(OnPress press) {
            super(0, 0, 20, 20, text("closed"), press, DEFAULT_NARRATION);
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
            if (running) graphics.renderItem(CAMPFIRE, getX() + 2, getY() + 2);
            else graphics.blit(UNLIT, getX() + 2, getY() + 2, 0, 0, 16, 16, 16, 16);
        }
    }
}
