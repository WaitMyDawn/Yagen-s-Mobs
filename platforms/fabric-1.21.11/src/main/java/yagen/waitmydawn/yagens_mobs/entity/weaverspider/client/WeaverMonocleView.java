package yagen.waitmydawn.yagens_mobs.entity.weaverspider.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.MonocleSnapshot;

public final class WeaverMonocleView {
    private WeaverMonocleView() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(MonocleSnapshot.TYPE, (payload, context) -> open(payload.pages()));
    }

    public static void open(List<Component> pages) {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages)));
    }
}
