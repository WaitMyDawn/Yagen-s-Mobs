package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import vectorwing.farmersdelight.client.gui.CookingPotScreen;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;

final class NativePotScreen {
    private static final Identifier BACKGROUND =
            Identifier.fromNamespaceAndPath("farmersdelight", "textures/gui/cooking_pot.png");

    private NativePotScreen() {}

    @SuppressWarnings("unchecked")
    static void register() {
        var type = (MenuType<CookingPotMenu>) (MenuType<?>) HearthclawCrabs.POT_MENU.get();
        MenuScreens.register(type, KitchenCookingPotScreen::new);
    }

    static final class KitchenCookingPotScreen extends CookingPotScreen {
        KitchenCookingPotScreen(CookingPotMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
    }

    record RecipeView(KitchenRecipes.Preview recipe) implements KitchenRecipePicker.RecipeView {
        @Override public int width() { return 146; }
        @Override public int height() { return 67; }
        @Override public void tick() {}

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            var game = Minecraft.getInstance();
            if (game.player == null) return;
            // The read-only view uses the workstation texture and native slot positions without opening a second menu.
            int left = x - 15;
            int top = y - 9;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 15, 9, width(), height(), 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left + 47, top + 55, 176, 0, 17, 15, 256, 256);
            ItemStack hovered = ItemStack.EMPTY;
            long frame = game.player.tickCount / 30;
            for (int i = 0; i < recipe.inputs().size(); i++) {
                var options = recipe.inputs().get(i);
                if (options.isEmpty()) continue;
                var stack = options.get(Math.floorMod(frame, options.size()));
                if (slot(graphics, stack, left + 30 + i % 3 * 18, top + 17 + i / 3 * 18, mouseX, mouseY)) hovered = stack;
            }
            if (slot(graphics, recipe.serving(), left + 92, top + 55, mouseX, mouseY)) hovered = recipe.serving();
            if (slot(graphics, recipe.choice().dish(), left + 124, top + 26, mouseX, mouseY)) hovered = recipe.choice().dish();
            if (slot(graphics, recipe.choice().dish(), left + 124, top + 55, mouseX, mouseY)) hovered = recipe.choice().dish();
            if (!hovered.isEmpty()) graphics.setTooltipForNextFrame(game.font, hovered, mouseX, mouseY);
        }

        private static boolean slot(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
            if (stack.isEmpty()) return false;
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
            return mouseX >= x && mouseY >= y && mouseX < x + 16 && mouseY < y + 16;
        }
    }
}
