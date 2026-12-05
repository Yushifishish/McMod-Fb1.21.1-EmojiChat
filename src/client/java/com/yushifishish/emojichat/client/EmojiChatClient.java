package com.yushifishish.emojichat.client;

import com.yushifishish.emojichat.network.EmojiLibraryPayload;
import com.yushifishish.emojichat.network.EmojiSyncPayload;
import com.yushifishish.emojichat.network.EmojiUploadPayload;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.client.ui.EmojiConsentScreen;
import com.yushifishish.emojichat.client.ui.EmojiManagerScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EmojiChatClient implements ClientModInitializer {
    private static final Pattern TOKEN = Pattern.compile("\\[([^\\[\\]]{1,32})\\]");
    private static EmojiChatConfig config;
    private static boolean consentShown;
    private static boolean openMenuRequested;

    public static EmojiChatConfig config() {
        if (config == null) {
            config = new EmojiChatConfig();
        }
        return config;
    }

    public static void requestMenu() {
        openMenuRequested = true;
    }

    public static boolean suggestionsEnabled() {
        return config().enableEmojiSuggestions;
    }

    @Override
    public void onInitializeClient() {
        config = AutoConfig.register(EmojiChatConfig.class, GsonConfigSerializer::new).getConfig();

        FabricLoader loader = FabricLoader.getInstance();
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerBuiltinResourcePack(
                EmojiChat.id("emoji_pack"),
                loader.getModContainer(EmojiChat.MOD_ID).orElseThrow(),
                Component.literal("Emoji Chat Example Pack"),
                ResourcePackActivationType.ALWAYS_ENABLED);
        EmojiUsage.load();
        EmojiBans.load();
        EmojiCommands.register();

        ClientSendMessageEvents.CHAT.register(message -> {
            Matcher matcher = TOKEN.matcher(message);
            while (matcher.find()) {
                String name = matcher.group(1);
                if (EmojiTextureManager.has(name)) {
                    EmojiUsage.increment(name);
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(EmojiSyncPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> EmojiTextureManager.put(payload.name(), payload.data())));

        ClientPlayNetworking.registerGlobalReceiver(EmojiLibraryPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> uploadMissing(payload.names())));

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            LocalEmojiLoader.loadFromFolder();
            if (config().acceptedTerms && EmojiFiles.list().isEmpty()) {
                EmojiPackImporter importer = EmojiPackImporter.scan();
                while (!importer.done()) {
                    importer.step(32);
                }
                LocalEmojiLoader.reload();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openMenuRequested) {
                openMenuRequested = false;
                try {
                    client.setScreen(new EmojiManagerScreen(null));
                } catch (Throwable throwable) {
                    EmojiChat.LOGGER.error("Failed to open emoji menu", throwable);
                }
            }
            if (!consentShown && client.screen instanceof TitleScreen && !config().acceptedTerms) {
                consentShown = true;
                client.setScreen(new EmojiConsentScreen(client.screen));
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> EmojiUsage.save());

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
