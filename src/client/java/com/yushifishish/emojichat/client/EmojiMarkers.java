package com.yushifishish.emojichat.client;

import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.HashMap;
import java.util.Map;

public final class EmojiMarkers {
    public static final char BASE = '\uE000';
    private static final int LIMIT = 3000;
    private static final Map<String, Character> BY_NAME = new HashMap<>();
    private static final Map<Character, String> BY_CHAR = new HashMap<>();

    private EmojiMarkers() {
    }

    public static synchronized char of(String name) {
        Character existing = BY_NAME.get(name);
        if (existing != null) {
            return existing;
        }
        if (BY_NAME.size() >= LIMIT) {
            return 0;
        }
        char marker = (char) (BASE + BY_NAME.size());
        BY_NAME.put(name, marker);
        BY_CHAR.put(marker, name);
        return marker;
    }

    public static String nameOf(char marker) {
        return BY_CHAR.get(marker);
    }

    public static boolean isMarker(char character) {
        return character >= BASE && character < BASE + LIMIT;
    }

    public static Component transform(Component component) {
        MutableComponent copy = copyContents(component);
        for (Component sibling : component.getSiblings()) {
            copy.append(transform(sibling));
        }
        return copy;
    }

    private static MutableComponent copyContents(Component component) {
        ComponentContents contents = component.getContents();
        if (contents instanceof PlainTextContents plain) {
            MutableComponent copy = Component.literal(replace(plain.text()));
            copy.setStyle(component.getStyle());
            return copy;
        }
        if (contents instanceof TranslatableContents translatable) {
            Object[] args = translatable.getArgs();
            Object[] replaced = new Object[args.length];
            for (int i = 0; i < args.length; i++) {
                Object arg = args[i];
                replaced[i] = arg instanceof Component child ? transform(child) : arg;
            }
            MutableComponent copy = MutableComponent.create(new TranslatableContents(
                    translatable.getKey(), translatable.getFallback(), replaced));
            copy.setStyle(component.getStyle());
            return copy;
        }
        MutableComponent copy = component.plainCopy();
        copy.setStyle(component.getStyle());
        return copy;
    }

    private static String replace(String text) {
        if (text.indexOf('[') < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        int index = 0;
        while (index < text.length()) {
            char character = text.charAt(index);
            if (character == '[') {
                int end = text.indexOf(']', index + 1);
                int length = end - index - 1;
                if (end > index + 1 && length <= EmojiRules.MAX_NAME_LENGTH) {
                    String name = text.substring(index + 1, end);
                    if (EmojiTextureManager.has(name) && !EmojiBans.isBanned(name)) {
                        char marker = of(name);
                        if (marker != 0) {
                            out.append(marker);
                            index = end + 1;
                            continue;
                        }
                    }
                }
            }
            out.append(character);
            index++;
        }
        return out.toString();
    }
}
