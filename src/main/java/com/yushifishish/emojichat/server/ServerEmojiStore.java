package com.yushifishish.emojichat.server;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import com.yushifishish.emojichat.network.EmojiLibraryPayload;
import com.yushifishish.emojichat.network.EmojiSyncPayload;
import com.yushifishish.emojichat.network.EmojiUploadPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.AbstractMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

public final class ServerEmojiStore {
	private static final int PER_TICK = 4;

	private final Map<String, byte[]> emojis = new LinkedHashMap<>();
	private final Map<UUID, Deque<Map.Entry<String, byte[]>>> pending = new HashMap<>();
	private Path directory;
	private MinecraftServer server;

	public void load(MinecraftServer server) {
		this.server = server;
		this.directory = server.getWorldPath(LevelResource.ROOT).resolve("emoji-chat");
		this.emojis.clear();
		try {
			Files.createDirectories(this.directory);
			try (Stream<Path> files = Files.list(this.directory)) {
				files.filter(path -> EmojiRules.extensionOfFile(path.getFileName().toString()) != null)
						.sorted()
						.forEach(this::readFile);
			}
		} catch (IOException e) {
			EmojiChat.LOGGER.error("Failed to load server emoji library", e);
		}
	}

	private void readFile(Path path) {
		String fileName = path.getFileName().toString();
		String name = EmojiRules.stripExtension(fileName);
		if (name == null || !EmojiRules.isValidName(name) || this.emojis.size() >= EmojiRules.MAX_EMOJIS) {
			EmojiChat.LOGGER.warn("Skipped invalid server emoji: {}", fileName);
			return;
		}
		try {
			byte[] data = Files.readAllBytes(path);
			if (EmojiRules.isValidImage(data)) {
				this.emojis.put(name, data);
			}
		} catch (IOException e) {
			EmojiChat.LOGGER.error("Failed to read emoji {}", fileName, e);
		}
	}

	public void accept(ServerPlayer player, EmojiUploadPayload payload) {
		String name = payload.name();
		byte[] data = payload.data();
		if (!EmojiRules.isValidName(name) || !EmojiRules.isValidImage(data)) {
			return;
		}
		byte[] existing = this.emojis.get(name);
		if (existing != null) {
			if (!Arrays.equals(existing, data)) {
				player.sendSystemMessage(Component.translatable("emoji-chat.message.name_taken", name));
			}
			return;
		}
		if (this.emojis.size() >= EmojiRules.MAX_EMOJIS) {
			player.sendSystemMessage(Component.translatable("emoji-chat.message.library_full"));
			return;
		}
		if (this.directory == null) {
			return;
		}
		this.emojis.put(name, data);
		try {
			Files.write(this.directory.resolve(name + "." + EmojiRules.extensionOf(data)), data);
		} catch (IOException e) {
			EmojiChat.LOGGER.error("Failed to save server emoji {}", name, e);
		}
		EmojiSyncPayload sync = new EmojiSyncPayload(name, data);
		for (ServerPlayer target : this.server.getPlayerList().getPlayers()) {
			if (target != player && ServerPlayNetworking.canSend(target, EmojiSyncPayload.TYPE)) {
				ServerPlayNetworking.send(target, sync);
			}
		}
	}

	public void sendAll(ServerPlayer player) {
		if (!ServerPlayNetworking.canSend(player, EmojiSyncPayload.TYPE)) {
			return;
		}
		ServerPlayNetworking.send(player, new EmojiLibraryPayload(new ArrayList<>(this.emojis.keySet())));
		Deque<Map.Entry<String, byte[]>> queue = new ArrayDeque<>();
		for (Map.Entry<String, byte[]> entry : this.emojis.entrySet()) {
			queue.add(new AbstractMap.SimpleImmutableEntry<>(entry.getKey(), entry.getValue()));
		}
		this.pending.put(player.getUUID(), queue);
	}

	public void tick(MinecraftServer server) {
		if (this.pending.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, Deque<Map.Entry<String, byte[]>>>> iterator = this.pending.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<UUID, Deque<Map.Entry<String, byte[]>>> entry = iterator.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null) {
				iterator.remove();
				continue;
			}
			Deque<Map.Entry<String, byte[]>> queue = entry.getValue();
			int sent = 0;
			while (sent < PER_TICK && !queue.isEmpty()) {
				Map.Entry<String, byte[]> next = queue.poll();
				if (next != null && ServerPlayNetworking.canSend(player, EmojiSyncPayload.TYPE)) {
					ServerPlayNetworking.send(player, new EmojiSyncPayload(next.getKey(), next.getValue()));
				}
				sent++;
			}
			if (queue.isEmpty()) {
				iterator.remove();
			}
		}
	}

	public void forget(ServerPlayer player) {
		this.pending.remove(player.getUUID());
	}

	public int list(CommandSourceStack source) {
		List<String> names = new ArrayList<>(this.emojis.keySet());
		source.sendSuccess(() -> Component.translatable("emoji-chat.command.list",
				names.size(), String.join(", ", names)), false);
		return names.size();
	}

	public int reload(CommandSourceStack source) {
		if (this.server == null) {
			return 0;
		}
		this.load(this.server);
		source.sendSuccess(() -> Component.translatable("emoji-chat.command.reload", this.emojis.size()), true);
		for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
			this.sendAll(player);
		}
		return this.emojis.size();
	}
}
