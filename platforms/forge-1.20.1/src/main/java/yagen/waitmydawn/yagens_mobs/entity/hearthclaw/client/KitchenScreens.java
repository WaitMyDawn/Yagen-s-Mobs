package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenMenus;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class KitchenScreens {
    static final ResourceLocation CHEST = new ResourceLocation("textures/gui/container/generic_54.png");

    private KitchenScreens() {}

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(HearthclawCrabs.CABINET_MENU.get(), Cabinet::new);
            MenuScreens.register(HearthclawCrabs.CRAFT_MENU.get(), Craft::new);
            MenuScreens.register(HearthclawCrabs.FURNACE_MENU.get(), Furnace::new);
            MenuScreens.register(HearthclawCrabs.SUPPLIES_MENU.get(), Supplies::new);
            if (ModList.get().isLoaded("farmersdelight")) NativePotScreen.register();
        });
    }

    static final class Craft extends CraftingScreen {
        Craft(CraftingMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
    }

    static final class Furnace extends FurnaceScreen {
        Furnace(FurnaceMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
    }

    static final class Supplies extends ContainerScreen {
        Supplies(ChestMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
    }

    private static final class Cabinet extends AbstractContainerScreen<KitchenMenus.Cabinet> {
        Cabinet(KitchenMenus.Cabinet menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            imageHeight = KitchenMenus.CABINET_BODY + 96;
            inventoryLabelY = KitchenMenus.CABINET_BODY + 2;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
            renderBackground(graphics);
            super.render(graphics, mouseX, mouseY, tick);
            renderTooltip(graphics, mouseX, mouseY);
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float tick, int x, int y) {
            graphics.blit(CHEST, leftPos, topPos, 0, 0, imageWidth, 17);
            for (int i = 0; i < KitchenMenus.CABINET_ROWS; i++) {
                graphics.blit(CHEST, leftPos, topPos + 17 + i * 18, 0, 17, imageWidth, 18);
            }
            graphics.blit(CHEST, leftPos, topPos + KitchenMenus.CABINET_BODY, 0, 126, imageWidth, 96);
        }
    }

}
