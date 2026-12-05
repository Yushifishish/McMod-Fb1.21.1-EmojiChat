package com.yushifishish.emojichat.client.ui;

import com.yushifishish.emojichat.client.EmojiChatClient;
import com.yushifishish.emojichat.client.EmojiChatConfig;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EmojiConsentScreen extends Screen {
    private final Screen parent;

    public EmojiConsentScreen(Screen parent) {
        super(Component.translatable("emoji-chat.consent.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(Component.translatable("emoji-chat.consent.accept"), button -> this.accept())
                .bounds(this.width / 2 - 80, this.height - 42, 160, 20).build());
    }

    private void accept() {
        EmojiChatConfig config = EmojiChatClient.config();
        config.acceptedTerms = true;
        AutoConfig.getConfigHolder(EmojiChatConfig.class).save();
        this.minecraft.setScreen(new EmojiImportScreen(this.parent));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 34, 0xFFFF7AB8);
        int y = 64;
        for (int i = 1; i <= 5; i++) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("emoji-chat.consent.line" + i),
                    this.width / 2, y, 0xFFD0D4DC);
            y += 16;
        }
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
