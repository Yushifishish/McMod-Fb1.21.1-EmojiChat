package com.yushifishish.emojichat.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.client.EmojiFiles;
import com.yushifishish.emojichat.client.EmojiTextureManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;

public class EmojiViewScreen extends Screen {
    private static final int MAX_SIZE = 256;

    private final String emojiName;
    private ResourceLocation previewId;
    private String status = "";

    public EmojiViewScreen(String emojiName) {
        super(Component.literal(emojiName));
        this.emojiName = emojiName;
    }

    @Override
    protected void init() {
        byte[] data = EmojiTextureManager.getOriginal(this.emojiName);
        if (data != null) {
            try {
                NativeImage image = NativeImage.read(new ByteArrayInputStream(data));
                DynamicTexture texture = new DynamicTexture(image);
                texture.setFilter(true, false);
                this.previewId = EmojiChat.id("view_preview");
                this.minecraft.getTextureManager().register(this.previewId, texture);
            } catch (Exception e) {
                this.status = Component.translatable("emoji-chat.ui.preview_failed").getString();
            }
        }
        this.addRenderableWidget(Button.builder(Component.translatable("emoji-chat.ui.add_to_library"), button -> this.addToLibrary())
                .bounds(this.width / 2 - 100, this.height - 52, 96, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("emoji-chat.ui.close"), button -> this.onClose())
                .bounds(this.width / 2 + 4, this.height - 52, 96, 20).build());
    }

    private void addToLibrary() {
        String target = EmojiTextureManager.stripSelfOwner(this.emojiName);
        byte[] data = EmojiTextureManager.getOriginal(this.emojiName);
        if (data == null) {
            return;
        }
        if (EmojiFiles.write(target, data)) {
            this.status = Component.translatable("emoji-chat.ui.added", target).getString();
            com.yushifishish.emojichat.client.LocalEmojiLoader.reload();
        } else {
            this.status = Component.translatable("emoji-chat.ui.add_failed").getString();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int size = Math.min(MAX_SIZE, Math.min(this.width, this.height) - 90);
        size = Math.max(32, size);
        int x = (this.width - size) / 2;
        int y = 24;
        guiGraphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0xFF3A3F4B);
        guiGraphics.fill(x, y, x + size, y + size, 0xFF101218);
        if (this.previewId != null) {
            guiGraphics.blit(this.previewId, x, y, 0, 0, size, size, size, size);
        }
        guiGraphics.drawCenteredString(this.font, Component.literal(this.emojiName), this.width / 2, 8, 0xFFFFFFFF);
        if (!this.status.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, Component.literal(this.status), this.width / 2, y + size + 8, 0xFFA8ADB8);
        }
    }

    @Override
    public void onClose() {
        if (this.previewId != null) {
            this.minecraft.getTextureManager().release(this.previewId);
            this.previewId = null;
        }
        this.minecraft.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
