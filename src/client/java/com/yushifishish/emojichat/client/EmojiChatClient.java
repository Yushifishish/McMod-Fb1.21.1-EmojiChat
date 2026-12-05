package com.yushifishish.emojichat.client;

import com.yushifishish.emojichat.network.EmojiLibraryPayload;
import com.yushifishish.emojichat.network.EmojiSyncPayload;
import com.yushifishish.emojichat.network.EmojiUploadPayload;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.List;

public class EmojiChatClient implements ClientModInitializer {
    private static EmojiChatConfig config;

    public static EmojiChatConfig config() {
        if (config == null) {
            config = new EmojiChatConfig();
        }
        return config;
    }

    public static boolean suggestionsEnabled() {
        return config().enableEmojiSuggestions;
    }

    public static String tokenPrefix() {
        String prefix = config().tokenPrefix;
        return prefix == null ? "" : prefix;
    }

    @Override
    public void onInitializeClient() {
        config = AutoConfig.register(EmojiChatConfig.class, GsonConfigSerializer::new).getConfig();

        ClientPlayNetworking.registerGlobalReceiver(EmojiSyncPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> EmojiTextureManager.put(payload.name(), payload.data())));

        ClientPlayNetworking.registerGlobalReceiver(EmojiLibraryPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> uploadMissing(payload.names())));

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> LocalEmojiLoader.loadFromFolder());

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            EmojiTextureManager.clear();
            LocalEmojiLoader.loadFromFolder();
        });
    }

    private static void uploadMissing(List<String> serverNames) {
        if (!config().autoUploadOnJoin) {
            return;
        }
        for (String name : EmojiTextureManager.getAllNames()) {
            if (serverNames.contains(name)) {
                continue;
            }
            byte[] data = EmojiTextureManager.getOriginal(name);
            if (data != null) {
                ClientPlayNetworking.send(new EmojiUploadPayload(name, data));
            }
        }
    }
}
