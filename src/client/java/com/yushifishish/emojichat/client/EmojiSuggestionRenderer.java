package com.yushifishish.emojichat.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class EmojiSuggestionRenderer {
    private static boolean screenRenderedThisFrame;
    private static boolean hudIsTopLayer;

    private EmojiSuggestionRenderer() {
    }

    public static void onScreenRenderStart() {
        screenRenderedThisFrame = true;
    }

    public static void onHudRenderStart() {
        hudIsTopLayer = screenRenderedThisFrame;
        screenRenderedThisFrame = false;
    }

    public static void drawFromHud(GuiGraphics guiGraphics) {
        if (hudIsTopLayer) {
            draw(guiGraphics);
        }
    }

    public static void drawFromScreen(GuiGraphics guiGraphics) {
        if (!hudIsTopLayer) {
            draw(guiGraphics);
        }
    }

    private static void draw(GuiGraphics guiGraphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!EmojiSuggestion.open || !(minecraft.screen instanceof ChatScreen)) {
            return;
        }
        guiGraphics.flush();
        EmojiChatConfig config = EmojiChatClient.config();
        boolean classic = config.menuStyle == EmojiChatConfig.MenuStyle.CLASSIC;
        int rowHeight = classic ? 22 : 12;
        int iconSize = classic ? 16 : 8;
        Font font = minecraft.font;
        int screenWidth = guiGraphics.guiWidth();
        int screenHeight = guiGraphics.guiHeight();
        int visible = classic ? 4 : 6;
        int rows = Math.min(EmojiSuggestion.matches.size(), visible);
        int maxOffset = Math.max(0, EmojiSuggestion.matches.size() - rows);
        EmojiSuggestion.offset = Math.max(0, Math.min(maxOffset, EmojiSuggestion.offset));
        if (EmojiSuggestion.selected > EmojiSuggestion.matches.size()) {
            EmojiSuggestion.selected = 0;
        }
        int width = classic ? 120 : 96;
        if (!classic) {
            for (String name : EmojiSuggestion.matches) {
                width = Math.max(width, font.width(name) + 26);
            }
        }
        width = Math.min(width, 200);
        int height = (rows + 1) * rowHeight + 2;
        int caretY = EmojiSuggestion.inputY + (EmojiSuggestion.inputHeight - 8) / 2;
        int x = Math.max(2, Math.min(EmojiSuggestion.caretX, screenWidth - width - 2));
        int y = caretY - height;
        if (y < 2) {
            y = caretY + 10;
        }
        if (y + height > screenHeight) {
            y = Math.max(2, screenHeight - height - 2);
        }

        EmojiSuggestion.listX = x;
        EmojiSuggestion.listY = y;
        EmojiSuggestion.listW = width;
        EmojiSuggestion.listH = height;
        EmojiSuggestion.listRows = rows;
        EmojiSuggestion.rowHeight = rowHeight;

        guiGraphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF606060);
        guiGraphics.fill(x, y, x + width, y + height, classic ? 0x80000000 : 0xD0101010);

        for (int i = 0; i < rows; i++) {
            int index = EmojiSuggestion.offset + i;
            if (index < 0 || index >= EmojiSuggestion.matches.size()) {
                continue;
            }
            int rowY = y + 1 + i * rowHeight;
            int fillColor = index == EmojiSuggestion.selected ? 0xFF2F5FA8 : 0;
            if (fillColor != 0) {
                guiGraphics.fill(x + 1, rowY, x + width - 1, rowY + rowHeight - 1, fillColor);
            }
            String name = EmojiSuggestion.matches.get(index);
            ResourceLocation texture = EmojiTextureManager.getTexture(name);
            if (texture != null) {
                guiGraphics.blit(texture, x + 3, rowY + (rowHeight - iconSize) / 2, 0, 0, iconSize, iconSize, iconSize, iconSize);
            }
            String label = classic ? "[" + name + "]" : name;
            String owner = EmojiTextureManager.ownerOf(name);
            boolean otherPlayer = !owner.isEmpty()
                    && (minecraft.player == null || !owner.equals(minecraft.player.getGameProfile().getName()));
            guiGraphics.drawString(font, label, x + iconSize + 6, rowY + (rowHeight - 8) / 2,
                    otherPlayer ? 0xFFB8B8B8 : 0xFFFFFFFF);
        }

        if (!classic && EmojiSuggestion.matches.size() > rows) {
            int barX = x + width - 3;
            int barY = y + 1 + rows * rowHeight;
            int trackHeight = rows * rowHeight;
            int total = EmojiSuggestion.matches.size();
            int thumbHeight = Math.max(8, trackHeight * rows / total);
            int thumbY = y + 1 + (trackHeight - thumbHeight) * EmojiSuggestion.offset / Math.max(1, total - rows);
            guiGraphics.fill(barX, y + 1, barX + 2, barY, 0x40FFFFFF);
            guiGraphics.fill(barX, thumbY, barX + 2, thumbY + thumbHeight, 0xFFA0A0A0);
        }

        int pinnedY = y + 1 + rows * rowHeight;
        if (EmojiSuggestion.matches.isEmpty()) {
            guiGraphics.fill(x + 1, pinnedY - 1, x + width - 1, pinnedY, 0xFF444444);
            guiGraphics.drawString(font, Component.translatable("emoji-chat.menu.empty").withStyle(ChatFormatting.ITALIC),
                    x + 4, pinnedY + (rowHeight - 8) / 2, 0xFF808080);
            return;
        }
        if (EmojiSuggestion.selected >= EmojiSuggestion.matches.size()) {
            guiGraphics.fill(x + 1, pinnedY, x + width - 1, pinnedY + rowHeight - 1, 0xFF2F5FA8);
        }
        guiGraphics.fill(x + 1, pinnedY - 1, x + width - 1, pinnedY, 0xFF444444);
        String pinnedText = Component.translatable("emoji-chat.menu.literal", EmojiSuggestion.query).getString();
        if (font.width(pinnedText) > width - 8) {
            pinnedText = Component.translatable("emoji-chat.menu.literal_short").getString();
        }
        guiGraphics.drawString(font, pinnedText, x + 4, pinnedY + (rowHeight - 8) / 2, 0xFFA0A0A0);
    }
}
