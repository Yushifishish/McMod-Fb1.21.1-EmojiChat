package com.yushifishish.emojichat.client;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public final class LocalEmojiLoader {
    private LocalEmojiLoader() {
    }

    public static Path folder() {
        Path path = Path.of(EmojiChatClient.config().customEmojiFolder);
        return path.isAbsolute() ? path : FabricLoader.getInstance().getGameDir().resolve(path);
    }

    public static void reload() {
        EmojiTextureManager.clear();
        loadFromFolder();
    }

    public static void loadFromFolder() {
        Path folder = folder();
        try {
            Files.createDirectories(folder);
        } catch (Exception e) {
            EmojiChat.LOGGER.error("Failed to create emoji folder {}", folder, e);
            return;
        }
        int[] loaded = {0};
        try (Stream<Path> paths = Files.list(folder)) {
            paths.filter(path -> EmojiRules.extensionOfFile(path.getFileName().toString()) != null)
                    .forEach(path -> {
                        if (readFile(path)) {
                            loaded[0]++;
                        }
                    });
        } catch (Exception e) {
            EmojiChat.LOGGER.error("Failed to scan emoji folder", e);
        }
        EmojiChat.LOGGER.info("Loaded {} local emojis", loaded[0]);
    }

    private static boolean readFile(Path path) {
        String fileName = path.getFileName().toString();
        String name = EmojiRules.stripExtension(fileName);
        if (name == null || !EmojiRules.isValidName(name)) {
            EmojiChat.LOGGER.warn("Skipped invalid emoji name: {}", fileName);
            return false;
        }
        try {
            EmojiTextureManager.put(name, Files.readAllBytes(path));
            return EmojiTextureManager.has(name);
        } catch (Exception e) {
            EmojiChat.LOGGER.error("Failed to read emoji {}", fileName, e);
            return false;
        }
    }
}
