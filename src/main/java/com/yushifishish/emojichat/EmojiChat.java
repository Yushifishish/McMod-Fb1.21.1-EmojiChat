package com.yushifishish.emojichat;

import com.yushifishish.emojichat.network.EmojiLibraryPayload;
import com.yushifishish.emojichat.network.EmojiRemovePayload;
import com.yushifishish.emojichat.network.EmojiRenamePayload;
import com.yushifishish.emojichat.network.EmojiSyncPayload;
import com.yushifishish.emojichat.network.EmojiUploadPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmojiChat implements ModInitializer {
	public static final String MOD_ID = "emoji-chat";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playC2S().register(EmojiUploadPayload.TYPE, EmojiUploadPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(EmojiRenamePayload.TYPE, EmojiRenamePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(EmojiSyncPayload.TYPE, EmojiSyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(EmojiRemovePayload.TYPE, EmojiRemovePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(EmojiLibraryPayload.TYPE, EmojiLibraryPayload.CODEC);
		EmojiChatServer.init();
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
