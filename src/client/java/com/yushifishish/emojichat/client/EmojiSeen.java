package com.yushifishish.emojichat.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class EmojiSeen {
    private static final int MAX_MESSAGES = 100;
    private static final Pattern TOKEN = Pattern.compile("\\[([^\\[\\]]{1,64})\\]");
    private static final Deque<List<String>> BY_MESSAGE = new ArrayDeque<>();

    private EmojiSeen() {
    }

    public static synchronized void record(String text) {
        Matcher matcher = TOKEN.matcher(text);
        List<String> names = new ArrayList<>();
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        if (names.isEmpty()) {
            return;
        }
        BY_MESSAGE.addLast(names);
        while (BY_MESSAGE.size() > MAX_MESSAGES) {
            BY_MESSAGE.removeFirst();
        }
    }

    public static synchronized List<String> names() {
        Set<String> unique = new LinkedHashSet<>();
        for (List<String> names : BY_MESSAGE) {
            for (String name : names) {
                if (EmojiTextureManager.has(name)) {
                    unique.add(name);
                }
            }
        }
        return new ArrayList<>(unique);
    }

    public static synchronized void clear() {
        BY_MESSAGE.clear();
    }
}
