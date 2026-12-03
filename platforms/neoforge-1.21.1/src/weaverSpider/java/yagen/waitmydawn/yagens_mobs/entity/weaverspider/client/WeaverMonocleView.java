package yagen.waitmydawn.yagens_mobs.entity.weaverspider.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;

public final class WeaverMonocleView {
    private WeaverMonocleView() {}

    public static void open(List<Component> pages) {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages)));
    }
}
