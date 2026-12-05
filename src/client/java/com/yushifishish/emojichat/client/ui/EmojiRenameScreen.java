package com.yushifishish.emojichat.client.ui;

import com.yushifishish.emojichat.client.EmojiFiles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EmojiRenameScreen extends Screen {
    private final EmojiManagerScreen parent;
    private final String oldName;
    private EditBox nameBox;
    private String error = "";

    public EmojiRenameScreen(EmojiManagerScreen parent, String oldName) {
        super(Component.translatable("emoji-chat.ui.rename_title"));
        this.parent = parent;
        this.oldName = oldName;
    }

    @Override
    protected void init() {
        this.nameBox = new EditBox(this.font, this.width / 2 - 100, this.height / 2 - 10, 200, 20,
                Component.translatable("emoji-chat.ui.rename_title"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setValue(this.oldName);
        this.addRenderableWidget(this.nameBox);

        this.addRenderableWidget(Button.builder(Component.translatable("emoji-chat.ui.rename"), button -> this.apply())
                .bounds(this.width / 2 - 100, this.height / 2 + 18, 96, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("emoji-chat.ui.cancel"), button -> this.onClose())
                .bounds(this.width / 2 + 4, this.height / 2 + 18, 96, 20).build());
    }

    private void apply() {
        String newName = this.nameBox.getValue().trim();
        if (EmojiFiles.rename(this.oldName, newName)) {
            this.parent.onRenamed(this.oldName, newName);
            this.onClose();
        } else {
            this.error = Component.translatable("emoji-chat.ui.rename_failed").getString();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 40, 0xFFFFFFFF);
        guiGraphics.drawCenteredString(this.font, Component.literal(this.oldName), this.width / 2, this.height / 2 - 26, 0xFF9AA0AA);
        if (!this.error.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, Component.literal(this.error), this.width / 2, this.height / 2 + 42, 0xFFFF6B6B);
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
