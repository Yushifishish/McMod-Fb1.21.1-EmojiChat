package com.yushifishish.emojichat.client.ui;

import com.yushifishish.emojichat.client.EmojiTextureManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class EmojiViewScreen extends Screen {
    private final String emojiName;

    public EmojiViewScreen(String emojiName) {
        super(Component.literal(emojiName));
        this.emojiName = emojiName;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int size = Math.min(this.width, this.height) - 80;
        int x = (this.width - size) / 2;
        int y = (this.height - size) / 2;
        ResourceLocation texture = EmojiTextureManager.getTexture(this.emojiName);
        guiGraphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0xFF3A3F4B);
        guiGraphics.fill(x, y, x + size, y + size, 0xFF101218);
        if (texture != null) {
            guiGraphics.blit(texture, x, y, 0, 0, size, size, size, size);
        }
        guiGraphics.drawCenteredString(this.font, Component.literal(this.emojiName), this.width / 2, 16, 0xFFFFFFFF);
        guiGraphics.drawCenteredString(this.font, Component.translatable("emoji-chat.ui.esc_hint"),
                this.width / 2, this.height - 24, 0xFF6E7480);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
