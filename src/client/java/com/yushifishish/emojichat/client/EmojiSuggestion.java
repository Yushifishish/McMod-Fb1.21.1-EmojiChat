package com.yushifishish.emojichat.client;

import java.util.List;

public final class EmojiSuggestion {
    public static boolean open;
    public static List<String> matches = List.of();
    public static int selected;
    public static int offset;
    public static int tokenStart = -1;
    public static int suppressedStart = -1;
    public static String query = "";
    public static int inputX;
    public static int caretX;
    public static int inputY;
    public static int inputHeight;
    public static int listX;
    public static int listY;
    public static int listW;
    public static int listH;
    public static int listRows;
    public static int rowHeight = 12;

    private EmojiSuggestion() {
    }

    public static void close() {
        open = false;
        matches = List.of();
        selected = 0;
        offset = 0;
        tokenStart = -1;
    }
}
