package yagen.waitmydawn.yagens_mobs.entity.collector.client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Objects;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

public final class CollectorCatalog implements ClientModInitializer {
    private static final Gson GSON = new Gson();

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                LiteralArgumentBuilder.<FabricClientCommandSource>literal("ym_collector_catalog")
                        .executes(context -> export(context.getSource()))));
    }

    private static int export(FabricClientCommandSource source) {
        Minecraft client = source.getClient();
        Path path = client.gameDirectory.toPath().resolve("collector-catalog.json").toAbsolutePath();
        try {
            Files.writeString(path, GSON.toJson(snapshot(client)), StandardCharsets.UTF_8);
            source.sendFeedback(Component.literal(path.toString()));
            return Command.SINGLE_SUCCESS;
        } catch (IOException failure) {
            source.sendError(Component.literal(failure.toString()));
            return 0;
        }
    }

    public static JsonObject snapshot(Minecraft client) {
        var level = Objects.requireNonNull(client.level);
        boolean commands = client.player != null && client.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), commands, level.registryAccess());

        var result = new JsonObject();
        result.addProperty("format", 1);
        var items = new JsonObject();
        for (var item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR || !item.isEnabled(level.enabledFeatures())) continue;
            items.addProperty(BuiltInRegistries.ITEM.getKey(item).toString(), item.getDefaultInstance().getHoverName().getString());
        }
        result.add("items", items);

        var tabs = new JsonObject();
        for (var tab : CreativeModeTabs.tabs()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
            var key = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (key == null) continue;
            var ids = new LinkedHashSet<String>();
            for (var stack : tab.getDisplayItems()) {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (items.has(id)) ids.add(id);
            }
            if (ids.isEmpty()) continue;
            var record = new JsonObject();
            record.addProperty("name", tab.getDisplayName().getString());
            record.add("items", GSON.toJsonTree(ids));
            tabs.add(key.toString(), record);
        }
        result.add("tabs", tabs);
        return result;
    }
}
