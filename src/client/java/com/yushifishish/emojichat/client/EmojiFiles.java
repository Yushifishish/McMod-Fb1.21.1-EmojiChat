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
            stream.filter(path -> EmojiRules.extensionOfFile(path.getFileName().toString()) != null)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        entries.add(new Entry(EmojiRules.stripExtension(fileName), path,
                                EmojiRules.extensionOfFile(fileName).toUpperCase()));
                    });
        } catch (IOException ignored) {
        }
        return entries;
    }

    public static Entry find(String name) {
        for (Entry entry : list()) {
            if (entry.name().equals(name)) {
                return entry;
            }
        }
        return null;
    }

    public static boolean delete(String name) {
        Entry entry = find(name);
        if (entry == null) {
            return false;
        }
        try {
            return Files.deleteIfExists(entry.path());
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean rename(String oldName, String newName) {
        if (!EmojiRules.isValidName(newName) || newName.equals(oldName)) {
            return false;
        }
        Entry entry = find(oldName);
        if (entry == null || find(newName) != null) {
            return false;
        }
        String extension = EmojiRules.extensionOfFile(entry.path().getFileName().toString());
        if (extension == null) {
            return false;
        }
        Path target = entry.path().resolveSibling(newName + "." + extension);
        try {
            Files.move(entry.path(), target);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean write(String name, byte[] data) {
        if (!EmojiRules.isValidName(name) || !EmojiRules.isValidImage(data) || find(name) != null) {
            return false;
        }
        try {
            Files.createDirectories(folder());
            Files.write(folder().resolve(name + "." + EmojiRules.extensionOf(data)), data);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean importAs(Path source, String name) {
        if (source == null || !Files.isRegularFile(source) || !EmojiRules.isValidName(name)) {
            return false;
        }
        String extension = EmojiRules.extensionOfFile(source.getFileName().toString());
        if (extension == null || find(name) != null) {
            return false;
        }
        Path target = folder().resolve(name + "." + extension);
        try {
            byte[] data = Files.readAllBytes(source);
            if (!EmojiRules.isValidImage(data)) {
                return false;
            }
            Files.createDirectories(folder());
            Files.write(target, data);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
