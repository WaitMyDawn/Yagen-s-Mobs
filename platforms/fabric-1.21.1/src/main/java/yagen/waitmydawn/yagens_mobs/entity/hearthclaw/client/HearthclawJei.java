package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;
import vectorwing.farmersdelight.integration.jei.FDRecipeTypes;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenMenus;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.NativeKitchenPot;

@JeiPlugin
public final class HearthclawJei implements IModPlugin {
    private static @Nullable IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return HearthclawCrabs.id("kitchen");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime available) {
        runtime = available;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        var game = Minecraft.getInstance();
        game.execute(() -> {
            if (game.screen instanceof KitchenRecipePicker picker) picker.discardJeiView();
        });
    }

    static KitchenRecipePicker.@Nullable RecipeView view(KitchenRecipes.Choice choice) {
        var jei = runtime;
        if (jei == null) return null;
        return switch (choice.station()) {
            case "workbench" -> layout(jei, RecipeTypes.CRAFTING, choice);
            case "furnace" -> layout(jei, RecipeTypes.SMELTING, choice);
            case "cooking_pot" -> FabricLoader.getInstance().isModLoaded("farmersdelight") ? PotCompat.view(jei, choice) : null;
            default -> null;
        };
    }

    private static <R extends Recipe<?>> KitchenRecipePicker.@Nullable RecipeView layout(
            IJeiRuntime jei, RecipeType<RecipeHolder<R>> type, KitchenRecipes.Choice choice) {
        var manager = jei.getRecipeManager();
        if (manager.getRecipeType(type.getUid()).isEmpty()) return null;
        var focuses = jei.getJeiHelpers().getFocusFactory();
        var focus = focuses.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, choice.dish());
        return manager.createRecipeLookup(type).limitFocus(List.of(focus)).get()
                .filter(holder -> holder.id().equals(choice.recipe())).findFirst()
                .flatMap(holder -> manager.createRecipeLayoutDrawable(manager.getRecipeCategory(type), holder,
                        focuses.getEmptyFocusGroup()))
                .map(NativeRecipeView::new).orElse(null);
    }

    private record NativeRecipeView(IRecipeLayoutDrawable<?> layout) implements KitchenRecipePicker.RecipeView {
        @Override public int width() { return layout.getRect().getWidth(); }
        @Override public int height() { return layout.getRect().getHeight(); }
        @Override public void tick() { layout.tick(); }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            layout.setPosition(x, y);
            layout.drawRecipe(graphics, mouseX, mouseY);
            layout.drawOverlays(graphics, mouseX, mouseY);
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(KitchenMenus.CraftPage.class, HearthclawCrabs.CRAFT_MENU.get(),
                RecipeTypes.CRAFTING, 1, 9, 10, 36);
        if (FabricLoader.getInstance().isModLoaded("farmersdelight")) PotCompat.register(registration);
    }

    private static final class PotCompat {
        static KitchenRecipePicker.@Nullable RecipeView view(IJeiRuntime jei, KitchenRecipes.Choice choice) {
            return layout(jei, FDRecipeTypes.COOKING, choice);
        }

        @SuppressWarnings("unchecked")
        static void register(IRecipeTransferRegistration registration) {
            var type = (MenuType<CookingPotMenu>) (MenuType<?>) HearthclawCrabs.POT_MENU.get();
            registration.addRecipeTransferHandler(NativeKitchenPot.PotPage.class, type, FDRecipeTypes.COOKING, 0, 6, 9, 36);
        }
    }
}
