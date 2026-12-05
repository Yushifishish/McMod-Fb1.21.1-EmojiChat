package com.yushifishish.emojichat.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class EmojiUsage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<Map<String, Integer>>() {
    }.getType();
    private static final Map<String, Integer> COUNTS = new HashMap<>();

    private EmojiUsage() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("emoji-chat").resolve("usage.json");
    }

    public static void load() {
        COUNTS.clear();
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Map<String, Integer> loaded = GSON.fromJson(reader, TYPE);
            if (loaded != null) {
                COUNTS.putAll(loaded);
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(COUNTS, TYPE, writer);
            }
        } catch (Exception ignored) {
        }
    }

    public static int get(String name) {
        return COUNTS.getOrDefault(name, 0);
    }

    public static void increment(String name) {
        COUNTS.merge(name, 1, Integer::sum);
    }

    public static void remove(String name) {
        COUNTS.remove(name);
    }

    public static void rename(String oldName, String newName) {
        Integer count = COUNTS.remove(oldName);
        if (count != null) {
            COUNTS.put(newName, count);
        }
    }
}
