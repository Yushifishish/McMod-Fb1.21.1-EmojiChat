package com.yushifishish.emojichat;

import com.yushifishish.emojichat.network.EmojiRenamePayload;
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
		ServerPlayNetworking.registerGlobalReceiver(EmojiRenamePayload.TYPE,
				(payload, context) -> context.server().execute(
						() -> store.rename(context.player(), payload.oldName(), payload.newName())));

		ServerLifecycleEvents.SERVER_STARTED.register(store::load);
		ServerTickEvents.END_SERVER_TICK.register(store::tick);

		ServerPlayConnectionEvents.JOIN.register(
				(handler, sender, server) -> store.sendAll(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register(
				(handler, server) -> store.forget(handler.getPlayer()));

		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			dispatcher.register(Commands.literal("yushifishish-server")
					.then(withChildren(Commands.literal("emojichat"), store)));
			dispatcher.register(withChildren(Commands.literal("ejc-s"), store));
		});
	}

	private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> withChildren(
			com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> node,
			ServerEmojiStore store) {
		return node
				.then(Commands.literal("list")
						.executes(source -> store.list(source.getSource())))
				.then(Commands.literal("reload")
						.requires(source -> source.hasPermission(2))
						.executes(source -> store.reload(source.getSource())))
				.then(Commands.literal("ban")
						.requires(source -> source.hasPermission(2))
						.then(Commands.argument("player", com.mojang.brigadier.arguments.StringArgumentType.word())
								.executes(source -> store.ban(source.getSource(),
										com.mojang.brigadier.arguments.StringArgumentType.getString(source, "player")))))
				.then(Commands.literal("unban")
						.requires(source -> source.hasPermission(2))
						.then(Commands.argument("player", com.mojang.brigadier.arguments.StringArgumentType.word())
								.executes(source -> store.unban(source.getSource(),
										com.mojang.brigadier.arguments.StringArgumentType.getString(source, "player")))));
	}
}
