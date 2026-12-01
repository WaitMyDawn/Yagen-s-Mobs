package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin.KitchenScreenLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.platform.InputConstants;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenMenus;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets.Request;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;

public final class KitchenControls {
    private static @Nullable KitchenControls current;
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
        limit = new EditBox(Minecraft.getInstance().font, 0, 0, 37, 18, text("limit")) {
            @Override public void insertText(String value) {
                super.insertText(value.replaceAll("[^0-9]", ""));
            }
        };
        limit.setMaxLength(10);
        limit.setHint(Component.literal("∞"));
        limit.setTooltip(Tooltip.create(text("limit_hint")));
        limit.setResponder(value -> { if (!syncing) edited = true; });
        order = new DishButton(button -> {
            var client = Minecraft.getInstance();
            if (client.level != null) {
                var picker = new KitchenRecipePicker(screen, context.view().order());
                client.setScreen(picker);
                picker.requestCatalog();
            }
        });
        layout();
        refresh();
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(KitchenPackets.Status.TYPE,
                (status, context) -> KitchenPackets.acceptStatus(context.player(), status));
        ClientPlayNetworking.registerGlobalReceiver(KitchenPackets.Choices.TYPE, (choices, context) -> {
            if (context.client().screen instanceof KitchenRecipePicker picker) picker.accept(choices);
        });
        ClientPlayNetworking.registerGlobalReceiver(KitchenPackets.Detail.TYPE, (detail, context) -> {
            if (context.client().screen instanceof KitchenRecipePicker picker) picker.accept(detail);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (client.screen instanceof KitchenRecipePicker picker) picker.discardJeiView();
        });
        ScreenEvents.AFTER_INIT.register((client, view, width, height) -> {
            if (!(view instanceof AbstractContainerScreen<?> screen)
                    || !(screen.getMenu() instanceof KitchenMenus.Page page)) return;
            var controls = new KitchenControls(screen, page.context());
            current = controls;
            Screens.getButtons(screen).addAll(java.util.List.of(controls.previous, controls.open,
                    controls.limit, controls.order, controls.next));
            ScreenEvents.beforeRender(screen).register((ignored, graphics, x, y, delta) -> {
                controls.layout();
                controls.refresh();
                controls.order.dropReady = controls.acceptsDish(screen.getMenu().getCarried());
            });
            ScreenEvents.remove(screen).register(ignored -> {
                controls.commit();
                if (current == controls) current = null;
            });
            ScreenMouseEvents.allowMouseClick(screen).register((ignored, click) -> {
                int button = click.button();
                if (controls.pendingOrderRelease == button) controls.pendingOrderRelease = -1;
                controls.draggingFromInventory = false;
                if (!controls.limit.isMouseOver(click.x(), click.y())) controls.commit();
                boolean onOrder = controls.order.isMouseOver(click.x(), click.y());
                if (onOrder && button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    controls.send(Request.CLEAR, 0, "");
                    controls.pendingOrderRelease = button;
                    return false;
                }
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                    ItemStack carried = screen.getMenu().getCarried();
                    if (onOrder && !carried.isEmpty()) {
                        controls.selectDish(carried);
                        controls.pendingOrderRelease = button;
                        return false;
                    }
                    if (carried.isEmpty() && !click.hasShiftDown()) {
                        controls.draggingFromInventory = controls.overInventorySlot(click.x(), click.y());
                    }
                }
                return true;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((ignored, click) -> {
                int button = click.button();
                if (controls.pendingOrderRelease == button) {
                    // The header is outside the container. Vanilla would drop a carried item on release.
                    controls.pendingOrderRelease = -1;
                    return false;
                }
                if (button != InputConstants.MOUSE_BUTTON_LEFT) return true;
                boolean dragging = controls.draggingFromInventory;
                controls.draggingFromInventory = false;
                if (dragging && controls.order.isMouseOver(click.x(), click.y())) {
                    controls.selectDish(screen.getMenu().getCarried());
                }
                return true;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((ignored, key) -> {
                if (!controls.limit.isFocused()) return true;
                if (key.key() == InputConstants.KEY_RETURN || key.key() == InputConstants.KEY_NUMPADENTER) {
                    controls.commit();
                    controls.limit.setFocused(false);
                    return false;
                }
                if (key.key() == InputConstants.KEY_ESCAPE) controls.commit();
                return true;
            });
        });
    }

    private boolean overInventorySlot(double mouseX, double mouseY) {
        var dimensions = (KitchenScreenLayout) screen;
        double x = mouseX - dimensions.yagens$leftPos(), y = mouseY - dimensions.yagens$topPos();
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
        return KitchenRecipes.isDish(stack);
    }

    void selectDish(ItemStack stack) {
        var game = Minecraft.getInstance();
        if (stack.isEmpty() || game.player == null || game.player.containerMenu != screen.getMenu()) return;
        commit();
        ClientPlayNetworking.send(new KitchenPackets.OrderItem(screen.getMenu().containerId, stack.copyWithCount(1)));
    }

    private void turn(int direction) {
        commit();
        send(Request.TURN, KitchenMenus.turn(context.page(), direction), "");
    }

    private void send(int operation, int number, String value) {
        ClientPlayNetworking.send(new Request(screen.getMenu().containerId, operation, number, value));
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
        order.dish = view.icon();
        var recipeId = view.order() == null ? view.daily() : view.order();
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
        var dimensions = (KitchenScreenLayout) screen;
        int start = Math.clamp(dimensions.yagens$leftPos() + (dimensions.yagens$imageWidth() - 136) / 2, 2, Math.max(2, screen.width - 138));
        int y = dimensions.yagens$topPos() - 22;
        if (y < 2) y = Math.min(screen.height - 19, dimensions.yagens$topPos() + dimensions.yagens$imageHeight() + 2);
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
        protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
            renderDefaultSprite(graphics);
            if (dish.isEmpty()) graphics.drawCenteredString(Minecraft.getInstance().font, "?", getX() + 10, getY() + 6, 0xFFFFFFFF);
            else graphics.renderItem(dish, getX() + 2, getY() + 2);
            if (dropReady) graphics.renderOutline(getX(), getY(), getWidth(), getHeight(), 0xFFFFD56B);
        }
    }

    private static final class BusinessButton extends Button {
        private static final ItemStack CAMPFIRE = new ItemStack(Items.CAMPFIRE);
        private static final Identifier UNLIT = HearthclawCrabs.id("textures/gui/hearthclaw_campfire_unlit.png");
        private boolean running;

        private BusinessButton(OnPress press) {
            super(0, 0, 20, 20, text("closed"), press, DEFAULT_NARRATION);
        }

        @Override
        protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
            renderDefaultSprite(graphics);
            if (running) graphics.renderItem(CAMPFIRE, getX() + 2, getY() + 2);
            else graphics.blit(RenderPipelines.GUI_TEXTURED, UNLIT, getX() + 2, getY() + 2, 0, 0, 16, 16, 16, 16);
        }
    }
}
