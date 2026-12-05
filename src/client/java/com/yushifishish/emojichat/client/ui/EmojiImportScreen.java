package com.yushifishish.emojichat.client.ui;

import com.yushifishish.emojichat.client.EmojiPackImporter;
import com.yushifishish.emojichat.client.LocalEmojiLoader;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EmojiImportScreen extends Screen {
    private final Screen parent;
    private final EmojiPackImporter importer;
    private long doneAt;

    public EmojiImportScreen(Screen parent) {
        super(Component.translatable("emoji-chat.import.title"));
        this.parent = parent;
        this.importer = EmojiPackImporter.scan();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 40, 0xFFFFFFFF);

        int barWidth = Math.min(220, this.width - 40);
        int barX = (this.width - barWidth) / 2;
        int barY = this.height / 2 - 4;
        guiGraphics.fill(barX - 1, barY - 1, barX + barWidth + 1, barY + 11, 0xFF3A3F4B);
        guiGraphics.fill(barX, barY, barX + (int) (barWidth * this.importer.progress()), barY + 10, 0xFF3A6EA8);

        Component status = Component.translatable("emoji-chat.import.status",
                this.importer.imported(), this.importer.total());
        guiGraphics.drawCenteredString(this.font, status, this.width / 2, barY + 24, 0xFFA8ADB8);

        if (this.importer.done()) {
            if (this.doneAt == 0L) {
                this.doneAt = Util.getMillis();
                LocalEmojiLoader.reload();
            } else if (Util.getMillis() - this.doneAt > 600L) {
                this.minecraft.setScreen(this.parent);
            }
        } else {
            this.importer.step(4);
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
