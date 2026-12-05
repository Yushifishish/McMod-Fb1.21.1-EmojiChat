package com.yushifishish.emojichat;

import com.yushifishish.emojichat.network.EmojiUploadPayload;
import com.yushifishish.emojichat.server.ServerEmojiStore;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;

public final class EmojiChatServer {
	private EmojiChatServer() {
	}

	public static void init() {
		ServerEmojiStore store = new ServerEmojiStore();

		ServerPlayNetworking.registerGlobalReceiver(EmojiUploadPayload.TYPE,
				(payload, context) -> context.server().execute(() -> store.accept(context.player(), payload)));

		ServerLifecycleEvents.SERVER_STARTED.register(store::load);
		ServerTickEvents.END_SERVER_TICK.register(store::tick);

		ServerPlayConnectionEvents.JOIN.register(
				(handler, sender, server) -> store.sendAll(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register(
				(handler, server) -> store.forget(handler.getPlayer()));

		CommandRegistrationCallback.EVENT.register(
				(dispatcher, context, selection) -> dispatcher.register(Commands.literal("yushifishish")
						.then(Commands.literal("emojichat")
								.then(Commands.literal("server")
										.then(Commands.literal("list")
												.executes(source -> store.list(source.getSource())))
										.then(Commands.literal("reload")
												.requires(source -> source.hasPermission(2))
												.executes(source -> store.reload(source.getSource())))))));
	}
}
