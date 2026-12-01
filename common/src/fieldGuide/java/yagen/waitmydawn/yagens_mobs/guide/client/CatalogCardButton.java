package yagen.waitmydawn.yagens_mobs.guide.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import vazkii.patchouli.api.IComponentRenderContext;

abstract class CatalogCardButton extends Button {
    private final int page;

    CatalogCardButton(GuidePlates.Card card, int page, IComponentRenderContext context) {
        // The card is drawn below the page margin, while widget coordinates start at the top of the cover.
        super(card.x(), card.y() + 18, card.w(), card.h(), GuidePlates.name(card.species()),
                button -> context.navigateToEntry(GuidePlates.id(card.species()), 0, true), DEFAULT_NARRATION);
        this.page = page;
    }

    static boolean showPage(Screen screen, int page) {
        boolean registered = false;
        // Patchouli keeps custom widgets when it changes spreads within the same screen.
        for (var child : screen.children()) {
            if (!(child instanceof CatalogCardButton card)) continue;
            boolean shown = card.page / 2 == page / 2;
            card.visible = shown;
            card.active = shown;
            if (!shown && screen.getFocused() == card) screen.setFocused(null);
            registered |= card.page == page;
        }
        return registered;
    }
}
