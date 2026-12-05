package com.yushifishish.emojichat.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import com.yushifishish.emojichat.network.EmojiLibraryPayload;
import com.yushifishish.emojichat.network.EmojiRemovePayload;
import com.yushifishish.emojichat.network.EmojiSyncPayload;
import com.yushifishish.emojichat.network.EmojiUploadPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.AbstractMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

public final class ServerEmojiStore {
	private static final int PER_TICK = 4;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type OWNER_TYPE = new TypeToken<Map<String, String>>() {
	}.getType();

	private final Map<String, byte[]> emojis = new LinkedHashMap<>();
	private final Map<String, UUID> owners = new HashMap<>();
	private final Map<String, String> ownerNames = new HashMap<>();
	private final Map<UUID, Deque<Map.Entry<String, byte[]>>> pending = new HashMap<>();
	private final Set<UUID> banned = new HashSet<>();
	private final Set<String> bannedNames = new HashSet<>();
	private Path directory;
	private MinecraftServer server;

	public void load(MinecraftServer server) {
		this.server = server;
		this.directory = server.getWorldPath(LevelResource.ROOT).resolve("emoji-chat");
		this.emojis.clear();
		this.owners.clear();
		this.ownerNames.clear();
		try {
			Files.createDirectories(this.directory);
			try (Stream<Path> files = Files.list(this.directory)) {
				files.filter(path -> EmojiRules.extensionOfFile(path.getFileName().toString()) != null)
						.sorted()
						.forEach(this::readFile);
			}
			loadOwners();
			loadOwnerNames();
			loadBanned();
		} catch (IOException e) {
			EmojiChat.LOGGER.error("Failed to load server emoji library", e);
		}
	}

	private void loadOwners() {
		Path path = this.directory.resolve("owners.json");
		if (!Files.exists(path)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			Map<String, String> loaded = GSON.fromJson(reader, OWNER_TYPE);
			if (loaded != null) {
				for (Map.Entry<String, String> entry : loaded.entrySet()) {
					try {
						this.owners.put(entry.getKey(), UUID.fromString(entry.getValue()));
					} catch (IllegalArgumentException ignored) {
					}
				}
			}
		} catch (Exception e) {
			EmojiChat.LOGGER.error("Failed to read emoji owners", e);
		}
	}

	private void loadOwnerNames() {
		Path path = this.directory.resolve("owner-names.json");
		if (!Files.exists(path)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			Map<String, String> loaded = GSON.fromJson(reader, OWNER_TYPE);
			if (loaded != null) {
				this.ownerNames.putAll(loaded);
			}
		} catch (Exception ignored) {
		}
	}

	private void saveOwnerNames() {
		if (this.directory == null) {
			return;
		}
		try (Writer writer = Files.newBufferedWriter(this.directory.resolve("owner-names.json"), StandardCharsets.UTF_8)) {
			GSON.toJson(this.ownerNames, OWNER_TYPE, writer);
		} catch (Exception ignored) {
		}
	}

	private void loadBanned() {
		this.banned.clear();
		this.bannedNames.clear();
		Path namesPath = this.directory.resolve("banned-names.json");
		if (Files.exists(namesPath)) {
			try (Reader reader = Files.newBufferedReader(namesPath, StandardCharsets.UTF_8)) {
				Type type = new TypeToken<java.util.List<String>>() {
				}.getType();
				java.util.List<String> loaded = GSON.fromJson(reader, type);
				if (loaded != null) {
					this.bannedNames.addAll(loaded);
				}
			} catch (Exception ignored) {
			}
		}
		Path path = this.directory.resolve("banned-players.json");
		if (!Files.exists(path)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			Type type = new TypeToken<java.util.List<String>>() {
			}.getType();
			java.util.List<String> loaded = GSON.fromJson(reader, type);
			if (loaded != null) {
				for (String value : loaded) {
					try {
						this.banned.add(UUID.fromString(value));
					} catch (IllegalArgumentException ignored) {
					}
				}
			}
		} catch (Exception ignored) {
		}
	}

	private void saveBanned() {
		if (this.directory == null) {
			return;
		}
		Type type = new TypeToken<java.util.List<String>>() {
		}.getType();
		try (Writer writer = Files.newBufferedWriter(this.directory.resolve("banned-names.json"), StandardCharsets.UTF_8)) {
			GSON.toJson(new java.util.ArrayList<>(this.bannedNames), type, writer);
		} catch (Exception ignored) {
		}
		java.util.List<String> out = new java.util.ArrayList<>();
		for (UUID id : this.banned) {
			out.add(id.toString());
		}
		try (Writer writer = Files.newBufferedWriter(this.directory.resolve("banned-players.json"), StandardCharsets.UTF_8)) {
			GSON.toJson(out, type, writer);
		} catch (Exception ignored) {
		}
	}

	public int ban(CommandSourceStack source, String name) {
		com.mojang.authlib.GameProfile profile = this.server.getProfileCache().get(name).orElse(null);
		if (profile != null) {
			this.banned.add(profile.getId());
		}
		this.bannedNames.add(name.toLowerCase(java.util.Locale.ROOT));
		java.util.List<String> owned = new java.util.ArrayList<>();
		for (String key : this.emojis.keySet()) {
			UUID owner = this.owners.get(key);
			String ownerName = this.ownerNames.get(key);
			boolean match = profile != null && profile.getId().equals(owner);
			if (!match && ownerName != null) {
				match = ownerName.equalsIgnoreCase(name);
			}
			if (match) {
				owned.add(key);
			}
		}
		for (String ownedName : owned) {
			this.emojis.remove(ownedName);
			this.owners.remove(ownedName);
			this.ownerNames.remove(ownedName);
			deleteFile(ownedName);
			broadcastRemove(ownedName);
		}
		saveOwners();
		saveOwnerNames();
		saveBanned();
		int removed = owned.size();
		source.sendSuccess(() -> Component.translatable("emoji-chat.message.player_banned", name, removed), true);
		return 1;
	}

	public int unban(CommandSourceStack source, String name) {
		com.mojang.authlib.GameProfile profile = this.server.getProfileCache().get(name).orElse(null);
		if (profile != null) {
			this.banned.remove(profile.getId());
		}
		this.bannedNames.remove(name.toLowerCase(java.util.Locale.ROOT));
		saveBanned();
		source.sendSuccess(() -> Component.translatable("emoji-chat.message.player_unbanned", name), true);
		return 1;
	}

	private void saveOwners() {
		if (this.directory == null) {
			return;
		}
		Map<String, String> out = new HashMap<>();
		for (Map.Entry<String, UUID> entry : this.owners.entrySet()) {
			out.put(entry.getKey(), entry.getValue().toString());
		}
		try (Writer writer = Files.newBufferedWriter(this.directory.resolve("owners.json"), StandardCharsets.UTF_8)) {
			GSON.toJson(out, OWNER_TYPE, writer);
		} catch (Exception e) {
			EmojiChat.LOGGER.error("Failed to save emoji owners", e);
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
		if (this.banned.contains(player.getUUID())
				|| this.bannedNames.contains(player.getGameProfile().getName().toLowerCase(java.util.Locale.ROOT))) {
			player.sendSystemMessage(Component.translatable("emoji-chat.message.you_are_banned"));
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
		for (Map.Entry<String, byte[]> entry : this.emojis.entrySet()) {
			if (Arrays.equals(entry.getValue(), data)
					&& player.getUUID().equals(this.owners.get(entry.getKey()))) {
				return;
			}
		}
		if (this.directory == null) {
			return;
		}
		this.emojis.put(name, data);
		this.owners.put(name, player.getUUID());
		this.ownerNames.put(name, player.getGameProfile().getName());
		writeFile(name, data);
		saveOwners();
		saveOwnerNames();
		broadcast(name, data, player);
	}

	public void rename(ServerPlayer player, String oldName, String newName) {
		if (!EmojiRules.isValidName(newName) || oldName.equals(newName)) {
			return;
		}
		if (this.banned.contains(player.getUUID())
				|| this.bannedNames.contains(player.getGameProfile().getName().toLowerCase(java.util.Locale.ROOT))) {
			player.sendSystemMessage(Component.translatable("emoji-chat.message.you_are_banned"));
			return;
		}
		byte[] data = this.emojis.get(oldName);
		if (data == null) {
			return;
		}
		UUID owner = this.owners.get(oldName);
		if (owner != null && !owner.equals(player.getUUID())) {
			player.sendSystemMessage(Component.translatable("emoji-chat.message.not_owner"));
			return;
		}
		if (this.emojis.containsKey(newName)) {
			player.sendSystemMessage(Component.translatable("emoji-chat.message.name_taken", newName));
			return;
		}
		this.emojis.remove(oldName);
		this.emojis.put(newName, data);
		this.owners.put(newName, player.getUUID());
		this.owners.remove(oldName);
		this.ownerNames.put(newName, player.getGameProfile().getName());
		this.ownerNames.remove(oldName);
		deleteFile(oldName);
		writeFile(newName, data);
		saveOwners();
		saveOwnerNames();
		broadcastRemove(oldName);
		broadcast(newName, data, player);
	}

	private void writeFile(String name, byte[] data) {
		try {
			Files.write(this.directory.resolve(name + "." + EmojiRules.extensionOf(data)), data);
		} catch (IOException e) {
			EmojiChat.LOGGER.error("Failed to save server emoji {}", name, e);
		}
	}

	private void deleteFile(String name) {
		try (Stream<Path> files = Files.list(this.directory)) {
			files.filter(path -> {
				String stripped = EmojiRules.stripExtension(path.getFileName().toString());
				return name.equals(stripped);
			}).forEach(path -> {
				try {
					Files.deleteIfExists(path);
				} catch (IOException ignored) {
				}
			});
		} catch (IOException e) {
			EmojiChat.LOGGER.error("Failed to delete server emoji {}", name, e);
		}
	}

	private void broadcast(String name, byte[] data, ServerPlayer except) {
		EmojiSyncPayload sync = new EmojiSyncPayload(name, this.ownerNames.getOrDefault(name, ""), data);
		for (ServerPlayer target : this.server.getPlayerList().getPlayers()) {
			if (target != except && ServerPlayNetworking.canSend(target, EmojiSyncPayload.TYPE)) {
				ServerPlayNetworking.send(target, sync);
			}
		}
	}

	private void broadcastRemove(String name) {
		EmojiRemovePayload remove = new EmojiRemovePayload(name);
		for (ServerPlayer target : this.server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(target, EmojiRemovePayload.TYPE)) {
				ServerPlayNetworking.send(target, remove);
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
					ServerPlayNetworking.send(player, new EmojiSyncPayload(next.getKey(),
							this.ownerNames.getOrDefault(next.getKey(), ""), next.getValue()));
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
