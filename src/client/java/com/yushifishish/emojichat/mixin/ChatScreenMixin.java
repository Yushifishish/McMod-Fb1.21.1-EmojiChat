package com.yushifishish.emojichat.mixin;

import com.yushifishish.emojichat.client.EmojiBans;
import com.yushifishish.emojichat.client.EmojiChatClient;
import com.yushifishish.emojichat.client.EmojiChatConfig;
import com.yushifishish.emojichat.client.EmojiTextureManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Unique private static final int MAX_MATCHES = 24;

    @Shadow protected EditBox input;

    @Unique private boolean emojiChat$open;
    @Unique private List<String> emojiChat$matches = List.of();
    @Unique private int emojiChat$selected;
    @Unique private int emojiChat$offset;
    @Unique private int emojiChat$tokenStart = -1;
    @Unique private int emojiChat$suppressedStart = -1;
    @Unique private String emojiChat$query = "";
    @Unique private int emojiChat$listX;
    @Unique private int emojiChat$listY;
    @Unique private int emojiChat$listW;
    @Unique private int emojiChat$listH;
    @Unique private int emojiChat$listRows;
    @Unique private int emojiChat$rowHeight = 12;

    @Inject(method = "render", at = @At("HEAD"))
    private void emojiChat$renderHead(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        this.emojiChat$refresh();
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void emojiChat$keyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (!this.emojiChat$open) {
            return;
        }
        if (this.emojiChat$matches.isEmpty()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.emojiChat$keepLiteral();
                cir.setReturnValue(true);
            }
            return;
        }
        int total = this.emojiChat$matches.size() + 1;
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> {
                this.emojiChat$selected = (this.emojiChat$selected - 1 + total) % total;
                this.emojiChat$scrollToSelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_TAB -> {
                this.emojiChat$selected = (this.emojiChat$selected + 1) % total;
                this.emojiChat$scrollToSelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_PAGE_UP -> {
                this.emojiChat$selected = Math.max(0, this.emojiChat$selected - this.emojiChat$listRows);
                this.emojiChat$scrollToSelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_PAGE_DOWN -> {
                this.emojiChat$selected = Math.min(total - 1, this.emojiChat$selected + this.emojiChat$listRows);
                this.emojiChat$scrollToSelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                this.emojiChat$applySelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_ESCAPE -> {
                this.emojiChat$keepLiteral();
                cir.setReturnValue(true);
            }
            default -> {
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void emojiChat$mouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (!this.emojiChat$open || !this.emojiChat$inside(mouseX, mouseY)) {
            return;
        }
        if (button == 1) {
            this.emojiChat$keepLiteral();
            cir.setReturnValue(true);
            return;
        }
        if (this.emojiChat$matches.isEmpty()) {
            this.emojiChat$keepLiteral();
            cir.setReturnValue(true);
            return;
        }
        int row = (int) ((mouseY - this.emojiChat$listY - 1) / this.emojiChat$rowHeight);
        if (row < this.emojiChat$listRows) {
            this.emojiChat$selected = this.emojiChat$offset + row;
        } else {
            this.emojiChat$selected = this.emojiChat$matches.size();
        }
        this.emojiChat$applySelected();
        cir.setReturnValue(true);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void emojiChat$mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY,
                                         CallbackInfoReturnable<Boolean> cir) {
        if (!this.emojiChat$open || !this.emojiChat$inside(mouseX, mouseY)) {
            return;
        }
        int rows = this.emojiChat$listRows;
        int maxOffset = Math.max(0, this.emojiChat$matches.size() - rows);
        if (maxOffset == 0) {
            return;
        }
        int speed = Math.max(1, EmojiChatClient.config().menuScrollSpeed);
        int direction = scrollY > 0 ? -speed : speed;
        this.emojiChat$offset = Math.max(0, Math.min(maxOffset, this.emojiChat$offset + direction));
        cir.setReturnValue(true);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void emojiChat$renderTail(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!this.emojiChat$open) {
            return;
        }
        EmojiChatConfig config = EmojiChatClient.config();
        boolean classic = config.menuStyle == EmojiChatConfig.MenuStyle.CLASSIC;
        int rowHeight = classic ? 22 : 12;
        int iconSize = classic ? 16 : 8;
        Font font = Minecraft.getInstance().font;
        int screenWidth = guiGraphics.guiWidth();
        int screenHeight = guiGraphics.guiHeight();
        int visible = classic ? 4 : 6;
        int rows = Math.min(this.emojiChat$matches.size(), visible);
        int width = classic ? 120 : 96;
        if (!classic) {
            for (String name : this.emojiChat$matches) {
                width = Math.max(width, font.width(name) + 26);
            }
        }
        width = Math.min(width, 200);
        int height = (rows + 1) * rowHeight + 2;
        int x = Math.max(2, Math.min(this.input.getX(), screenWidth - width - 2));
        int y = this.input.getY() - height - 2;
        if (y < 2) {
            y = this.input.getY() + this.input.getHeight() + 2;
        }
        if (y + height > screenHeight) {
            y = Math.max(2, screenHeight - height - 2);
        }

        this.emojiChat$listX = x;
        this.emojiChat$listY = y;
        this.emojiChat$listW = width;
        this.emojiChat$listH = height;
        this.emojiChat$listRows = rows;
        this.emojiChat$rowHeight = rowHeight;
        this.emojiChat$scrollToSelected();

        guiGraphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF606060);
        guiGraphics.fill(x, y, x + width, y + height, classic ? 0x80000000 : 0xD0101010);

        for (int i = 0; i < rows; i++) {
            int index = this.emojiChat$offset + i;
            int rowY = y + 1 + i * rowHeight;
            boolean hovered = mouseX >= x && mouseX <= x + width && mouseY >= rowY && mouseY < rowY + rowHeight;
            int fillColor = index == this.emojiChat$selected ? 0xFF2F5FA8 : (hovered ? 0x40FFFFFF : 0);
            if (fillColor != 0) {
                guiGraphics.fill(x + 1, rowY, x + width - 1, rowY + rowHeight - 1, fillColor);
            }
            String name = this.emojiChat$matches.get(index);
            ResourceLocation texture = EmojiTextureManager.getTexture(name);
            if (texture != null) {
                guiGraphics.blit(texture, x + 3, rowY + (rowHeight - iconSize) / 2, 0, 0, iconSize, iconSize, iconSize, iconSize);
            }
            String label = classic ? "[" + name + "]" : name;
            guiGraphics.drawString(font, label, x + iconSize + 6, rowY + (rowHeight - 8) / 2, 0xFFFFFFFF);
        }

        if (!classic && this.emojiChat$matches.size() > rows) {
            int barX = x + width - 3;
            int barY = y + 1 + rows * rowHeight;
            int trackHeight = rows * rowHeight;
            int total = this.emojiChat$matches.size();
            int thumbHeight = Math.max(8, trackHeight * rows / total);
            int thumbY = y + 1 + (trackHeight - thumbHeight) * this.emojiChat$offset / Math.max(1, total - rows);
            guiGraphics.fill(barX, y + 1, barX + 2, barY, 0x40FFFFFF);
            guiGraphics.fill(barX, thumbY, barX + 2, thumbY + thumbHeight, 0xFFA0A0A0);
        }

        int pinnedY = y + 1 + rows * rowHeight;
        if (this.emojiChat$matches.isEmpty()) {
            guiGraphics.fill(x + 1, pinnedY - 1, x + width - 1, pinnedY, 0xFF444444);
            guiGraphics.drawString(font, Component.translatable("emoji-chat.menu.empty").withStyle(ChatFormatting.ITALIC),
                    x + 4, pinnedY + (rowHeight - 8) / 2, 0xFF808080);
            return;
        }
        if (this.emojiChat$selected >= this.emojiChat$matches.size()) {
            guiGraphics.fill(x + 1, pinnedY, x + width - 1, pinnedY + rowHeight - 1, 0xFF2F5FA8);
        }
        guiGraphics.fill(x + 1, pinnedY - 1, x + width - 1, pinnedY, 0xFF444444);
        String pinnedText = Component.translatable("emoji-chat.menu.literal", this.emojiChat$query).getString();
        if (font.width(pinnedText) > width - 8) {
            pinnedText = Component.translatable("emoji-chat.menu.literal_short").getString();
        }
        guiGraphics.drawString(font, pinnedText, x + 4, pinnedY + (rowHeight - 8) / 2, 0xFFA0A0A0);
    }

    @Unique
    private boolean emojiChat$inside(double mouseX, double mouseY) {
        return mouseX >= this.emojiChat$listX && mouseX <= this.emojiChat$listX + this.emojiChat$listW
                && mouseY >= this.emojiChat$listY && mouseY <= this.emojiChat$listY + this.emojiChat$listH;
    }

    @Unique
    private void emojiChat$scrollToSelected() {
        int visible = EmojiChatClient.config().menuStyle == EmojiChatConfig.MenuStyle.CLASSIC ? 4 : 6;
        int rows = Math.max(1, Math.min(this.emojiChat$matches.size(), visible));
        int maxOffset = Math.max(0, this.emojiChat$matches.size() - rows);
        int selected = Math.min(this.emojiChat$selected, this.emojiChat$matches.size());
        if (selected < this.emojiChat$offset) {
            this.emojiChat$offset = selected;
        } else if (selected >= this.emojiChat$offset + rows) {
            this.emojiChat$offset = selected - rows + 1;
        }
        this.emojiChat$offset = Math.max(0, Math.min(maxOffset, this.emojiChat$offset));
    }

    @Unique
    private void emojiChat$refresh() {
        this.emojiChat$open = false;
        if (!EmojiChatClient.suggestionsEnabled()) {
            return;
        }
        String text = this.input.getValue();
        int cursor = Math.min(this.input.getCursorPosition(), text.length());
        int start = -1;
        for (int i = cursor - 1; i >= 0 && cursor - i <= 65; i--) {
            char character = text.charAt(i);
            if (character == ']') {
                this.emojiChat$suppressedStart = -1;
                return;
            }
            if (character == '[') {
                start = i;
                break;
            }
            if (character == ' ' || character == '\n' || character == '\t') {
                return;
            }
        }
        if (start < 0) {
            this.emojiChat$suppressedStart = -1;
            return;
        }
        if (this.emojiChat$suppressedStart != start) {
            this.emojiChat$suppressedStart = -1;
        }
        if (this.emojiChat$suppressedStart == start) {
            return;
        }

        String query = text.substring(start + 1, cursor);
        this.emojiChat$tokenStart = start;
        this.emojiChat$query = query;
        this.emojiChat$matches = this.emojiChat$filter(query);
        if (this.emojiChat$selected > this.emojiChat$matches.size()) {
            this.emojiChat$selected = 0;
        }
        this.emojiChat$open = true;
    }

    @Unique
    private List<String> emojiChat$filter(String query) {
        String lower = query.toLowerCase(Locale.ROOT);
        List<String> names = new ArrayList<>();
        for (String name : EmojiTextureManager.getAllNames()) {
            if (EmojiBans.isBanned(name)) {
                continue;
            }
            if (name.toLowerCase(Locale.ROOT).startsWith(lower)) {
                names.add(name);
            }
        }
        if (names.isEmpty()) {
            for (String name : EmojiTextureManager.getAllNames()) {
                if (EmojiBans.isBanned(name)) {
                    continue;
                }
                if (name.toLowerCase(Locale.ROOT).contains(lower)) {
                    names.add(name);
                }
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names.size() > MAX_MATCHES ? new ArrayList<>(names.subList(0, MAX_MATCHES)) : names;
    }

    @Unique
    private void emojiChat$applySelected() {
        if (this.emojiChat$matches.isEmpty() || this.emojiChat$tokenStart < 0) {
            this.emojiChat$close();
            return;
        }
        if (this.emojiChat$selected >= this.emojiChat$matches.size()) {
            this.emojiChat$keepLiteral();
            return;
        }
        String name = this.emojiChat$matches.get(this.emojiChat$selected);
        String text = this.input.getValue();
        int cursor = Math.min(this.input.getCursorPosition(), text.length());
        int start = Math.min(this.emojiChat$tokenStart, cursor);
        String token = "[" + name + "]";
        int end = cursor < text.length() && text.charAt(cursor) == ']' ? cursor + 1 : cursor;
        this.input.setValue(text.substring(0, start) + token + text.substring(end));
        this.input.setCursorPosition(start + token.length());
        this.emojiChat$close();
    }

    @Unique
    private void emojiChat$keepLiteral() {
        this.emojiChat$suppressedStart = this.emojiChat$tokenStart;
        this.emojiChat$close();
    }

    @Unique
    private void emojiChat$close() {
        this.emojiChat$open = false;
        this.emojiChat$matches = List.of();
        this.emojiChat$selected = 0;
        this.emojiChat$offset = 0;
        this.emojiChat$tokenStart = -1;
    }
}
