package com.yushifishish.emojichat.client.ui;

import com.yushifishish.emojichat.client.EmojiFiles;
import com.yushifishish.emojichat.client.EmojiTextureManager;
import com.yushifishish.emojichat.client.EmojiUsage;
import com.yushifishish.emojichat.client.LocalEmojiLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Path;
import java.util.List;

public class EmojiManagerScreen extends Screen {
    private static final int PINK = 0xFFFF7AB8;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int YELLOW = 0xFFFFD966;
    private static final int GREY = 0xFFA8ADB8;
    private static final int DIM = 0xFF6E7480;
    private static final int LEFT_BG = 0xFF1A1D24;
    private static final int RIGHT_BG = 0xFF101218;
    private static final int ROW_A = 0x14FFFFFF;
    private static final int ROW_B = 0x08FFFFFF;
    private static final int ACCENT = 0xFF3A6EA8;
    private static final int DANGER = 0xFFB34A4A;
    private static final int ROW_H = 36;

    private static final int MODE_NONE = 0;
    private static final int MODE_MANAGE = 1;
    private static final int MODE_ADD = 2;
    private static final int MODE_OTHERS = 5;

    private static final String[] BUTTON_KEYS = {
            "emoji-chat.ui.manage",
            "emoji-chat.ui.add",
            "emoji-chat.ui.folder",
            "emoji-chat.ui.refresh",
            "emoji-chat.ui.others"
    };

    private final Screen parent;
    private int mode = MODE_NONE;
    private int scroll;
    private List<EmojiFiles.Entry> entries = List.of();
    private EditBox importBox;
    private String pendingDelete = "";
    private long pendingDeleteAt;
    private String toast = "";
    private long toastAt;

    private int listX;
    private int listY;
    private int listW;
    private int visibleRows = 1;

    public EmojiManagerScreen(Screen parent) {
        super(Component.translatable("emoji-chat.ui.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.entries = EmojiFiles.list();
        int leftW = this.leftWidth();
        int boxX = leftW + 14;
        this.importBox = new EditBox(this.font, boxX, 84,
                Math.max(60, this.width - boxX - 96), 18,
                Component.translatable("emoji-chat.ui.import_hint"));
        this.importBox.setMaxLength(512);
        this.importBox.setVisible(false);
        this.addRenderableWidget(this.importBox);
    }

    private int leftWidth() {
        return Math.max(120, this.width / 3);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        int leftW = this.leftWidth();
        guiGraphics.fill(0, 0, leftW, this.height, LEFT_BG);
        guiGraphics.fill(leftW, 0, this.width, this.height, RIGHT_BG);
        guiGraphics.fill(leftW - 1, 0, leftW, this.height, 0xFF2A2F39);

        this.renderLeft(guiGraphics, leftW, mouseX, mouseY);
        this.renderRight(guiGraphics, leftW, mouseX, mouseY);

        this.importBox.setVisible(this.mode == MODE_ADD);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderToast(guiGraphics);
    }

    private void renderLeft(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(2.0F, 2.0F, 1.0F);
        guiGraphics.drawString(this.font, "Emoji", 8, 14, PINK, false);
        guiGraphics.drawString(this.font, "Chat", 8 + this.font.width("Emoji") + 4, 14, WHITE, false);
        guiGraphics.pose().popPose();

        for (int i = 0; i < BUTTON_KEYS.length; i++) {
            int bx = 10;
            int by = 80 + i * 30;
            int bw = leftW - 20;
            int bh = 22;
            boolean hovered = inside(mouseX, mouseY, bx, by, bw, bh);
            boolean active = (i == 0 && this.mode == MODE_MANAGE)
                    || (i == 1 && this.mode == MODE_ADD)
                    || (i == 4 && this.mode == MODE_OTHERS);
            guiGraphics.fill(bx, by, bx + bw, by + bh, active ? ACCENT : (hovered ? 0xFF2C3340 : 0xFF232833));
            guiGraphics.fill(bx, by, bx + bw, by + 1, 0xFF3D4450);
            Component label = Component.translatable(BUTTON_KEYS[i]);
            guiGraphics.drawString(this.font, label, bx + 8, by + (bh - 8) / 2, WHITE);
        }

        int fy = this.height - 18;
        int bx = 12;
        guiGraphics.drawString(this.font, "by ", bx, fy, DIM);
        bx += this.font.width("by ");
        guiGraphics.drawString(this.font, "FishishOuO", bx, fy, PINK);
        bx += this.font.width("FishishOuO");
        guiGraphics.drawString(this.font, " & ", bx, fy, DIM);
        bx += this.font.width(" & ");
        guiGraphics.drawString(this.font, "skaegg", bx, fy, YELLOW);
    }

    private void renderRight(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        switch (this.mode) {
            case MODE_MANAGE -> this.renderList(guiGraphics, leftW, mouseX, mouseY);
            case MODE_ADD -> this.renderAdd(guiGraphics, leftW, mouseX, mouseY);
            case MODE_NONE -> {
                Component empty = Component.translatable("emoji-chat.ui.empty").withStyle(ChatFormatting.ITALIC);
                guiGraphics.drawCenteredString(this.font, empty,
                        leftW + (this.width - leftW) / 2, this.height / 2, GREY);
            }
            default -> {
            }
        }
    }

    private void renderList(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        int x = leftW + 10;
        int w = this.width - x - 10;
        int top = 10;
        int maxRows = Math.max(1, (this.height - top - 18) / ROW_H);
        this.listX = x;
        this.listY = top;
        this.listW = w;
        this.visibleRows = maxRows;
        int maxScroll = Math.max(0, this.entries.size() - maxRows);
        this.scroll = Math.max(0, Math.min(maxScroll, this.scroll));

        for (int i = 0; i < maxRows; i++) {
            int index = this.scroll + i;
            if (index >= this.entries.size()) {
                break;
            }
            EmojiFiles.Entry entry = this.entries.get(index);
            int y = top + i * ROW_H;
            guiGraphics.fill(x, y, x + w, y + ROW_H - 2, index % 2 == 0 ? ROW_A : ROW_B);

            ResourceLocation texture = EmojiTextureManager.getTexture(entry.name());
            guiGraphics.fill(x + 4, y + 5, x + 30, y + 31, 0xFF000000);
            if (texture != null) {
                guiGraphics.blit(texture, x + 5, y + 6, 0, 0, 24, 24, 24, 24);
            }
            guiGraphics.drawString(this.font, entry.format(), x + 36, y + 6, DIM);
            guiGraphics.drawString(this.font, entry.name(), x + 36, y + 18, WHITE);

            boolean pending = entry.name().equals(this.pendingDelete);
            String usage = pending
                    ? Component.translatable("emoji-chat.ui.delete_confirm").getString()
                    : Component.translatable("emoji-chat.ui.use_times", EmojiUsage.get(entry.name())).getString();
            guiGraphics.drawString(this.font, usage, x + w - 148, y + 13, pending ? 0xFFFF8080 : GREY);

            int editX = x + w - 58;
            int deleteX = x + w - 32;
            int buttonY = y + 10;
            this.drawSmallButton(guiGraphics, editX, buttonY, 22, 16,
                    Component.translatable("emoji-chat.ui.edit_short").getString(), false,
                    inside(mouseX, mouseY, editX, buttonY, 22, 16));
            this.drawSmallButton(guiGraphics, deleteX, buttonY, 22, 16,
                    Component.translatable("emoji-chat.ui.delete_short").getString(), true,
                    inside(mouseX, mouseY, deleteX, buttonY, 22, 16));
        }
    }

    private void renderAdd(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        int x = leftW + 14;
        int w = this.width - x - 14;
        guiGraphics.drawString(this.font, Component.translatable("emoji-chat.ui.add_hint"),
                x, 30, GREY);
        guiGraphics.drawString(this.font, Component.translatable("emoji-chat.ui.add_hint2"),
                x, 46, DIM);
        guiGraphics.drawString(this.font, Component.translatable("emoji-chat.ui.import_hint"),
                x, 68, DIM);

        int buttonX = x + w - 74;
        boolean hovered = inside(mouseX, mouseY, buttonX, 82, 74, 20);
        guiGraphics.fill(buttonX, 82, buttonX + 74, 102, hovered ? ACCENT : 0xFF232833);
        Component label = Component.translatable("emoji-chat.ui.import");
        guiGraphics.drawString(this.font, label, buttonX + (74 - this.font.width(label)) / 2, 88, WHITE);
    }

    private void renderToast(GuiGraphics guiGraphics) {
        if (this.toast.isEmpty() || Util.getMillis() > this.toastAt) {
            return;
        }
        int w = this.font.width(this.toast) + 12;
        int x = (this.width - w) / 2;
        int y = this.height - 34;
        guiGraphics.fill(x, y, x + w, y + 14, 0xC0000000);
        guiGraphics.drawString(this.font, this.toast, x + 6, y + 3, WHITE);
    }

    private void drawSmallButton(GuiGraphics guiGraphics, int x, int y, int w, int h,
                                 String label, boolean danger, boolean hovered) {
        int fill = hovered ? (danger ? 0xFFD06A6A : ACCENT) : (danger ? DANGER : 0xFF2C3340);
        guiGraphics.fill(x, y, x + w, y + h, fill);
        guiGraphics.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, WHITE);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int leftW = this.leftWidth();
        for (int i = 0; i < BUTTON_KEYS.length; i++) {
            if (inside(mouseX, mouseY, 10, 80 + i * 30, leftW - 20, 22)) {
                this.onLeftButton(i);
                return true;
            }
        }
        if (this.mode == MODE_MANAGE) {
            int maxRows = this.visibleRows;
            for (int i = 0; i < maxRows; i++) {
                int index = this.scroll + i;
                if (index >= this.entries.size()) {
                    break;
                }
                EmojiFiles.Entry entry = this.entries.get(index);
                int y = this.listY + i * ROW_H;
                int editX = this.listX + this.listW - 58;
                int deleteX = this.listX + this.listW - 32;
                if (inside(mouseX, mouseY, editX, y + 10, 22, 16)) {
                    this.minecraft.setScreen(new EmojiRenameScreen(this, entry.name()));
                    return true;
                }
                if (inside(mouseX, mouseY, deleteX, y + 10, 22, 16)) {
                    this.handleDelete(entry);
                    return true;
                }
            }
        }
        if (this.mode == MODE_ADD) {
            int x = leftW + 14;
            int w = this.width - x - 14;
            if (inside(mouseX, mouseY, x + w - 74, 82, 74, 20)) {
                this.doImport();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.mode == MODE_MANAGE) {
            int maxScroll = Math.max(0, this.entries.size() - this.visibleRows);
            if (scrollY != 0) {
                this.scroll = Math.max(0, Math.min(maxScroll, this.scroll + (scrollY > 0 ? -1 : 1)));
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void onLeftButton(int index) {
        switch (index) {
            case 0 -> {
                this.entries = EmojiFiles.list();
                this.scroll = 0;
                this.mode = MODE_MANAGE;
            }
            case 1 -> {
                this.mode = MODE_ADD;
                this.importBox.setValue("");
            }
            case 2 -> this.openFolder();
            case 3 -> this.refresh();
            default -> this.mode = MODE_OTHERS;
        }
    }

    private void openFolder() {
        try {
            Util.getPlatform().openPath(EmojiFiles.folder());
        } catch (Throwable t) {
            Minecraft.getInstance().keyboardHandler.setClipboard(EmojiFiles.folder().toString());
            this.toast(Component.translatable("emoji-chat.ui.folder_failed").getString());
        }
    }

    private void refresh() {
        LocalEmojiLoader.reload();
        this.entries = EmojiFiles.list();
        this.toast(Component.translatable("emoji-chat.ui.refreshed").getString());
    }

    private void doImport() {
        String value = this.importBox.getValue().trim();
        try {
            Path source = Path.of(value);
            if (EmojiFiles.importFrom(source)) {
                LocalEmojiLoader.reload();
                this.entries = EmojiFiles.list();
                this.toast(Component.translatable("emoji-chat.ui.imported", value).getString());
            } else {
                this.toast(Component.translatable("emoji-chat.ui.import_failed", value).getString());
            }
        } catch (Exception e) {
            this.toast(Component.translatable("emoji-chat.ui.import_failed", value).getString());
        }
    }

    private void handleDelete(EmojiFiles.Entry entry) {
        long now = Util.getMillis();
        if (entry.name().equals(this.pendingDelete) && now - this.pendingDeleteAt < 3000L) {
            if (EmojiFiles.delete(entry.name())) {
                EmojiTextureManager.remove(entry.name());
                EmojiUsage.remove(entry.name());
                this.pendingDelete = "";
                this.entries = EmojiFiles.list();
                this.toast(Component.translatable("emoji-chat.ui.deleted", entry.name()).getString());
            }
        } else {
            this.pendingDelete = entry.name();
            this.pendingDeleteAt = now;
        }
    }

    public void onRenamed(String oldName, String newName) {
        EmojiTextureManager.remove(oldName);
        EmojiUsage.rename(oldName, newName);
        LocalEmojiLoader.reload();
        this.entries = EmojiFiles.list();
        this.toast(Component.translatable("emoji-chat.ui.renamed", newName).getString());
    }

    private void toast(String message) {
        this.toast = message;
        this.toastAt = Util.getMillis() + 2500L;
    }

    @Override
    public void onClose() {
        EmojiUsage.save();
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
