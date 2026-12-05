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
import java.util.HashSet;
import java.util.Set;

public final class EmojiBans {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<Set<String>>() {
    }.getType();
    private static final Set<String> BANNED = new HashSet<>();

    private EmojiBans() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("emoji-chat").resolve("banned.json");
    }

    public static void load() {
        BANNED.clear();
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Set<String> loaded = GSON.fromJson(reader, TYPE);
            if (loaded != null) {
                BANNED.addAll(loaded);
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(BANNED, TYPE, writer);
            }
        } catch (Exception ignored) {
        }
    }

    public static boolean isBanned(String name) {
        return BANNED.contains(name);
    }

    public static void set(String name, boolean banned) {
        if (banned) {
            BANNED.add(name);
        } else {
            BANNED.remove(name);
        }
        save();
    }

    public static Set<String> all() {
        return BANNED;
    }
}
