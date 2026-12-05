package com.yushifishish.emojichat.mixin;

import com.yushifishish.emojichat.client.EmojiBans;
import com.yushifishish.emojichat.client.EmojiHitAreas;
import com.yushifishish.emojichat.client.EmojiChatClient;
import com.yushifishish.emojichat.client.EmojiChatConfig;
import com.yushifishish.emojichat.client.EmojiSuggestion;
import com.yushifishish.emojichat.client.EmojiSuggestionRenderer;
import com.yushifishish.emojichat.client.EmojiTextureManager;
import com.yushifishish.emojichat.client.ui.EmojiViewScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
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
    @Shadow protected EditBox input;

    @Inject(method = "render", at = @At("HEAD"))
    private void emojiChat$renderHead(net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY,
                                     float delta, CallbackInfo ci) {
        EmojiSuggestionRenderer.onScreenRenderStart();
        this.emojiChat$refresh();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void emojiChat$renderTail(net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY,
                                      float delta, CallbackInfo ci) {
        EmojiSuggestionRenderer.drawFromScreen(guiGraphics);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void emojiChat$keyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (!EmojiSuggestion.open) {
            return;
        }
        if (EmojiSuggestion.matches.isEmpty()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.emojiChat$keepLiteral();
                cir.setReturnValue(true);
            }
            return;
        }
        int total = EmojiSuggestion.matches.size() + 1;
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> {
                EmojiSuggestion.selected = (EmojiSuggestion.selected - 1 + total) % total;
                this.emojiChat$scrollToSelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_TAB -> {
                EmojiSuggestion.selected = (EmojiSuggestion.selected + 1) % total;
                this.emojiChat$scrollToSelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_PAGE_UP -> {
                EmojiSuggestion.selected = Math.max(0, EmojiSuggestion.selected - EmojiSuggestion.listRows);
                this.emojiChat$scrollToSelected();
                cir.setReturnValue(true);
            }
            case GLFW.GLFW_KEY_PAGE_DOWN -> {
                EmojiSuggestion.selected = Math.min(total - 1, EmojiSuggestion.selected + EmojiSuggestion.listRows);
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
        if (button == 0) {
            String hit = EmojiHitAreas.hit(mouseX, mouseY);
            if (hit != null) {
                Minecraft.getInstance().setScreen(new EmojiViewScreen(hit));
                cir.setReturnValue(true);
                return;
            }
        }
        if (!EmojiSuggestion.open || !this.emojiChat$inside(mouseX, mouseY)) {
            return;
        }
        if (button == 1 || EmojiSuggestion.matches.isEmpty()) {
            this.emojiChat$keepLiteral();
            cir.setReturnValue(true);
            return;
        }
        int row = (int) ((mouseY - EmojiSuggestion.listY - 1) / EmojiSuggestion.rowHeight);
        if (row < EmojiSuggestion.listRows) {
            EmojiSuggestion.selected = EmojiSuggestion.offset + row;
        } else {
            EmojiSuggestion.selected = EmojiSuggestion.matches.size();
        }
        this.emojiChat$applySelected();
        cir.setReturnValue(true);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void emojiChat$mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY,
                                         CallbackInfoReturnable<Boolean> cir) {
        if (!EmojiSuggestion.open || !this.emojiChat$inside(mouseX, mouseY)) {
            return;
        }
        int rows = EmojiSuggestion.listRows;
        int maxOffset = Math.max(0, EmojiSuggestion.matches.size() - rows);
        if (maxOffset == 0) {
            return;
        }
        int speed = Math.max(1, EmojiChatClient.config().menuScrollSpeed);
        int direction = scrollY > 0 ? -speed : speed;
        EmojiSuggestion.offset = Math.max(0, Math.min(maxOffset, EmojiSuggestion.offset + direction));
        cir.setReturnValue(true);
    }

    @Unique
    private boolean emojiChat$inside(double mouseX, double mouseY) {
        return mouseX >= EmojiSuggestion.listX && mouseX <= EmojiSuggestion.listX + EmojiSuggestion.listW
                && mouseY >= EmojiSuggestion.listY && mouseY <= EmojiSuggestion.listY + EmojiSuggestion.listH;
    }

    @Unique
    private void emojiChat$scrollToSelected() {
        int visible = EmojiChatClient.config().menuStyle == EmojiChatConfig.MenuStyle.CLASSIC ? 4 : 6;
        int rows = Math.max(1, Math.min(EmojiSuggestion.matches.size(), visible));
        int maxOffset = Math.max(0, EmojiSuggestion.matches.size() - rows);
        int selected = Math.min(EmojiSuggestion.selected, EmojiSuggestion.matches.size());
        if (selected < EmojiSuggestion.offset) {
            EmojiSuggestion.offset = selected;
        } else if (selected >= EmojiSuggestion.offset + rows) {
            EmojiSuggestion.offset = selected - rows + 1;
        }
        EmojiSuggestion.offset = Math.max(0, Math.min(maxOffset, EmojiSuggestion.offset));
    }

    @Unique
    private void emojiChat$refresh() {
        EmojiSuggestion.open = false;
        if (!EmojiChatClient.suggestionsEnabled()) {
            return;
        }
        String text = this.input.getValue();
        if (text.startsWith("/")) {
            EmojiSuggestion.suppressedStart = -1;
            return;
        }
        int cursor = Math.min(this.input.getCursorPosition(), text.length());
        int start = -1;
        for (int i = cursor - 1; i >= 0 && cursor - i <= 65; i--) {
            char character = text.charAt(i);
            if (character == ']') {
                EmojiSuggestion.suppressedStart = -1;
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
            EmojiSuggestion.suppressedStart = -1;
            return;
        }
        if (EmojiSuggestion.suppressedStart != start) {
            EmojiSuggestion.suppressedStart = -1;
        }
        if (EmojiSuggestion.suppressedStart == start) {
            return;
        }

        String query = text.substring(start + 1, cursor);
        EmojiSuggestion.tokenStart = start;
        EmojiSuggestion.query = query;
        EmojiSuggestion.matches = this.emojiChat$filter(query);
        if (EmojiSuggestion.selected > EmojiSuggestion.matches.size()) {
            EmojiSuggestion.selected = 0;
        }
        if (EmojiSuggestion.offset > EmojiSuggestion.matches.size()) {
            EmojiSuggestion.offset = 0;
        }

        EmojiSuggestion.inputX = this.input.getX();
        EmojiSuggestion.inputY = this.input.getY();
        EmojiSuggestion.inputHeight = this.input.getHeight();
        EmojiSuggestion.caretX = this.input.getX() + 4
                + Minecraft.getInstance().font.width(text.substring(0, cursor));
        EmojiSuggestion.open = true;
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
        return names.size() > 24 ? new ArrayList<>(names.subList(0, 24)) : names;
    }

    @Unique
    private void emojiChat$applySelected() {
        if (EmojiSuggestion.matches.isEmpty() || EmojiSuggestion.tokenStart < 0) {
            EmojiSuggestion.close();
            return;
        }
        if (EmojiSuggestion.selected >= EmojiSuggestion.matches.size()) {
            this.emojiChat$keepLiteral();
            return;
        }
        String name = EmojiSuggestion.matches.get(EmojiSuggestion.selected);
        String text = this.input.getValue();
        int cursor = Math.min(this.input.getCursorPosition(), text.length());
        int start = Math.min(EmojiSuggestion.tokenStart, cursor);
        String token = "[" + name + "]";
        int end = cursor < text.length() && text.charAt(cursor) == ']' ? cursor + 1 : cursor;
        this.input.setValue(text.substring(0, start) + token + text.substring(end));
        this.input.setCursorPosition(start + token.length());
        EmojiSuggestion.close();
    }

    @Unique
    private void emojiChat$keepLiteral() {
        EmojiSuggestion.suppressedStart = EmojiSuggestion.tokenStart;
        EmojiSuggestion.close();
    }
}
