package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.fabricmc.loader.api.FabricLoader;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenMenus;

public final class KitchenScreens {
    static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");

    private KitchenScreens() {}

    public static void register() {
        MenuScreens.register(HearthclawCrabs.CABINET_MENU.get(), Cabinet::new);
        MenuScreens.register(HearthclawCrabs.CRAFT_MENU.get(), CraftingScreen::new);
        MenuScreens.register(HearthclawCrabs.FURNACE_MENU.get(), FurnaceScreen::new);
        MenuScreens.register(HearthclawCrabs.SUPPLIES_MENU.get(), ContainerScreen::new);
        if (FabricLoader.getInstance().isModLoaded("farmersdelight")) NativePotScreen.register();
    }

    private static final class Cabinet extends AbstractContainerScreen<KitchenMenus.Cabinet> {
        Cabinet(KitchenMenus.Cabinet menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            imageHeight = KitchenMenus.CABINET_BODY + 96;
            inventoryLabelY = KitchenMenus.CABINET_BODY + 2;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
            super.render(graphics, mouseX, mouseY, tick);
            renderTooltip(graphics, mouseX, mouseY);
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float tick, int x, int y) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, leftPos, topPos, 0, 0, imageWidth, 17, 256, 256);
            for (int i = 0; i < KitchenMenus.CABINET_ROWS; i++) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, leftPos, topPos + 17 + i * 18, 0, 17, imageWidth, 18, 256, 256);
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, leftPos, topPos + KitchenMenus.CABINET_BODY, 0, 126, imageWidth, 96, 256, 256);
        }
    }

}
