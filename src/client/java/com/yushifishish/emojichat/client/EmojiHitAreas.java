package com.yushifishish.emojichat.client;

import java.util.ArrayList;
import java.util.List;

public final class EmojiHitAreas {
    public record Area(String name, int x, int y, int width, int height) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }
    }

    private static final List<Area> AREAS = new ArrayList<>();
    private static boolean collecting;

    private EmojiHitAreas() {
    }

    public static void begin() {
        AREAS.clear();
        collecting = true;
    }

    public static void end() {
        collecting = false;
    }

    public static void add(String name, int x, int y, int width, int height) {
        if (collecting && width > 0 && height > 0) {
            AREAS.add(new Area(name, x, y, width, height));
        }
    }

    public static String hit(double mouseX, double mouseY) {
        for (int i = AREAS.size() - 1; i >= 0; i--) {
            Area area = AREAS.get(i);
            if (area.contains(mouseX, mouseY)) {
                return area.name();
            }
        }
        return null;
    }
}
