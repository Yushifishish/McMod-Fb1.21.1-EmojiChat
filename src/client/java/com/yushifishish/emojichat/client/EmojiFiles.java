package com.yushifishish.emojichat.client;

import com.yushifishish.emojichat.EmojiRules;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class EmojiFiles {
    public record Entry(String name, Path path, String format) {
    }

    private EmojiFiles() {
    }

    public static Path folder() {
        return LocalEmojiLoader.folder();
    }

    public static List<Entry> list() {
        List<Entry> entries = new ArrayList<>();
        Path folder = folder();
        if (!Files.isDirectory(folder)) {
            return entries;
        }
        try (Stream<Path> stream = Files.list(folder)) {
            stream.filter(path -> path.getFileName().toString().toLowerCase().endsWith(".png"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        entries.add(new Entry(fileName.substring(0, fileName.length() - 4), path, "PNG"));
                    });
        } catch (IOException ignored) {
        }
        return entries;
    }

    public static boolean delete(String name) {
        try {
            return Files.deleteIfExists(folder().resolve(name + ".png"));
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean rename(String oldName, String newName) {
        if (!EmojiRules.isValidName(newName) || newName.equals(oldName)) {
            return false;
        }
        Path source = folder().resolve(oldName + ".png");
        Path target = folder().resolve(newName + ".png");
        if (!Files.exists(source) || Files.exists(target)) {
            return false;
        }
        try {
            Files.move(source, target);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean importFrom(Path source) {
        if (source == null || !Files.isRegularFile(source)) {
            return false;
        }
        String fileName = source.getFileName().toString();
        if (!fileName.toLowerCase().endsWith(".png")) {
            return false;
        }
        String name = fileName.substring(0, fileName.length() - 4);
        if (!EmojiRules.isValidName(name)) {
            return false;
        }
        Path target = folder().resolve(name + ".png");
        if (Files.exists(target)) {
            return false;
        }
        try {
            Files.createDirectories(folder());
            Files.copy(source, target);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
