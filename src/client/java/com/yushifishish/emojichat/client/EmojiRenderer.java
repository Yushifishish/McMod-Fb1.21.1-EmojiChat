package com.yushifishish.emojichat.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class EmojiRenderer {
    private static boolean drawing;

    private EmojiRenderer() {
    }

    public static boolean hasMarker(FormattedCharSequence sequence) {
        if (!EmojiMarkers.hasAny()) {
            return false;
        }
        boolean[] found = {false};
        sequence.accept((index, style, codepoint) -> {
            if (EmojiMarkers.isMarker((char) codepoint)) {
                found[0] = true;
                return false;
            }
            return true;
        });
        return found[0];
    }

    public static int draw(GuiGraphics guiGraphics, Font font, FormattedCharSequence sequence,
                           int x, int y, int color, boolean shadow) {
        if (drawing) {
            return 0;
        }
        drawing = true;
        try {
            int[] cursor = {x};
            StringBuilder buffer = new StringBuilder();
            Style[] currentStyle = {Style.EMPTY};
            sequence.accept((index, style, codepoint) -> {
                char character = (char) codepoint;
                if (EmojiMarkers.isMarker(character)) {
                    flush(guiGraphics, font, buffer, currentStyle[0], cursor, y, color, shadow);
                    int size = Math.max(9, Math.round(9.0F * EmojiChatClient.config().emojiScalePercent / 100.0F));
                    String name = EmojiMarkers.nameOf(character);
                    ResourceLocation texture = name == null ? null : EmojiTextureManager.getTexture(name);
                    int offsetY = (size - 9) / 2;
                    if (texture != null) {
                        guiGraphics.blit(texture, cursor[0], y - offsetY, 0, 0, size, size, size, size);
                    }
                    emojiChat$recordHit(guiGraphics, name, cursor[0], y - offsetY, size);
                    cursor[0] += size;
                    currentStyle[0] = style;
                } else {
                    if (buffer.length() > 0 && !style.equals(currentStyle[0])) {
                        flush(guiGraphics, font, buffer, currentStyle[0], cursor, y, color, shadow);
                    }
                    if (buffer.length() == 0) {
                        currentStyle[0] = style;
                    }
                    buffer.appendCodePoint(codepoint);
                }
                return true;
            });
            flush(guiGraphics, font, buffer, currentStyle[0], cursor, y, color, shadow);
            return cursor[0] - x;
        } finally {
            drawing = false;
        }
    }

    private static void emojiChat$recordHit(GuiGraphics guiGraphics, String name, int x, int y, int size) {
        if (name == null) {
            return;
        }
        Matrix4f matrix = guiGraphics.pose().last().pose();
        Vector3f position = new Vector3f(x, y, 0.0F);
        matrix.transformPosition(position);
        float scale = (float) Math.hypot(matrix.m00(), matrix.m01());
        EmojiHitAreas.add(name, Math.round(position.x), Math.round(position.y),
                Math.round(size * scale), Math.round(size * scale));
    }

    private static void flush(GuiGraphics guiGraphics, Font font, StringBuilder buffer, Style style,
                              int[] cursor, int y, int color, boolean shadow) {
        if (buffer.length() == 0) {
            return;
        }
        String text = buffer.toString();
        buffer.setLength(0);
        guiGraphics.drawString(font, FormattedCharSequence.forward(text, style), cursor[0], y, color, shadow);
        cursor[0] += font.width(text);
    }
}
