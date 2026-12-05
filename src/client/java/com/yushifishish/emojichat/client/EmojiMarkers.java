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

    public static boolean hasAny() {
        return !BY_CHAR.isEmpty();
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
        StringBuilder out = new StringBuilder(text.length() + 16);
        int index = 0;
        while (index < text.length()) {
            if (text.charAt(index) == '[') {
                int end = text.indexOf(']', index + 1);
                if (end > index + 1 && end - index - 1 <= EmojiRules.MAX_NAME_LENGTH) {
                    String name = text.substring(index + 1, end);
                    if (EmojiTextureManager.has(name) && !EmojiBans.isBanned(name)) {
                        char marker = of(name);
                        if (marker != 0) {
                            int pad = Math.max(0, Math.min(4, EmojiChatClient.config().emojiPaddingLines));
                            out.append("\n".repeat(out.length() == 0 ? pad : pad + 1));
                            out.append(marker);
                            int next = end + 1;
                            while (next < text.length() && text.charAt(next) == '[') {
                                int inner = text.indexOf(']', next + 1);
                                if (inner <= next + 1 || inner - next - 1 > EmojiRules.MAX_NAME_LENGTH) {
                                    break;
                                }
                                String nextName = text.substring(next + 1, inner);
                                if (!EmojiTextureManager.has(nextName) || EmojiBans.isBanned(nextName)) {
                                    break;
                                }
                                char nextMarker = of(nextName);
                                if (nextMarker == 0) {
                                    break;
                                }
                                out.append(nextMarker);
                                next = inner + 1;
                            }
                            out.append("\n".repeat(next >= text.length() ? pad : pad + 1));
                            index = next;
                            continue;
                        }
                    }
                }
            }
            out.append(text.charAt(index));
            index++;
        }
        return out.toString();
    }
}
