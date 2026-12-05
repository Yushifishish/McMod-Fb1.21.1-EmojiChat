package com.yushifishish.emojichat.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import com.yushifishish.emojichat.client.EmojiBans;
import com.yushifishish.emojichat.client.EmojiChatClient;
import com.yushifishish.emojichat.client.EmojiChatConfig;
import com.yushifishish.emojichat.client.EmojiFiles;
import com.yushifishish.emojichat.client.EmojiPackImporter;
import com.yushifishish.emojichat.client.EmojiTextureManager;
import com.yushifishish.emojichat.client.EmojiUsage;
import com.yushifishish.emojichat.client.LocalEmojiLoader;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class EmojiManagerScreen extends Screen {
    private static final int PINK = 0xFFFF7AB8;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int CYAN = 0xFF55FFFF;
    private static final int GREY = 0xFFA8ADB8;
    private static final int DIM = 0xFF6E7480;
    private static final int LEFT_BG = 0xFF1A1D24;
    private static final int RIGHT_BG = 0xFF101218;
    private static final int ROW_A = 0x14FFFFFF;
    private static final int ROW_B = 0x08FFFFFF;
    private static final int ACCENT = 0xFF3A6EA8;
    private static final int DANGER = 0xFFB34A4A;
    private static final int ROW_H = 36;
    private static final int BOX = 96;

    private static final int MODE_NONE = 0;
    private static final int MODE_MANAGE = 1;
    private static final int MODE_ADD = 2;
    private static final int MODE_ADD_CONSENT = 3;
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
    private EditBox nameBox;
    private Path pickedFile;
    private ResourceLocation previewId;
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
        int centerX = this.leftWidth() + (this.width - this.leftWidth()) / 2;
        this.nameBox = new EditBox(this.font, centerX - 90, 172, 180, 18,
                Component.translatable("emoji-chat.ui.name"));
        this.nameBox.setMaxLength(EmojiRules.MAX_NAME_LENGTH);
        this.nameBox.setVisible(false);
        this.addRenderableWidget(this.nameBox);
    }

    private int leftWidth() {
        return Math.max(120, this.width / 3);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean showName = this.mode == MODE_ADD && this.pickedFile != null;
        this.nameBox.setVisible(showName);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int leftW = this.leftWidth();
        guiGraphics.fill(0, 0, leftW, this.height, LEFT_BG);
        guiGraphics.fill(leftW, 0, this.width, this.height, RIGHT_BG);
        guiGraphics.fill(leftW - 1, 0, leftW, this.height, 0xFF2A2F39);

        this.renderLeft(guiGraphics, leftW, mouseX, mouseY);
        this.renderRight(guiGraphics, leftW, mouseX, mouseY);

        if (showName) {
            this.nameBox.render(guiGraphics, mouseX, mouseY, partialTick);
        }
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
                    || (i == 1 && (this.mode == MODE_ADD || this.mode == MODE_ADD_CONSENT))
                    || (i == 4 && this.mode == MODE_OTHERS);
            guiGraphics.fill(bx, by, bx + bw, by + bh, active ? ACCENT : (hovered ? 0xFF2C3340 : 0xFF232833));
            guiGraphics.fill(bx, by, bx + bw, by + 1, 0xFF3D4450);
            guiGraphics.drawString(this.font, Component.translatable(BUTTON_KEYS[i]), bx + 8, by + 7, WHITE, true);
        }

        int fy = this.height - 18;
        int bx = 12;
        guiGraphics.drawString(this.font, "by ", bx, fy, DIM);
        bx += this.font.width("by ");
        guiGraphics.drawString(this.font, "FishishOuO", bx, fy, PINK);
        bx += this.font.width("FishishOuO");
        guiGraphics.drawString(this.font, " & ", bx, fy, DIM);
        bx += this.font.width(" & ");
        guiGraphics.drawString(this.font, "skaegg", bx, fy, CYAN);
    }

    private void renderRight(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        switch (this.mode) {
            case MODE_MANAGE -> this.renderList(guiGraphics, leftW, mouseX, mouseY);
            case MODE_ADD -> this.renderUpload(guiGraphics, leftW, mouseX, mouseY);
            case MODE_ADD_CONSENT -> this.renderUploadConsent(guiGraphics, leftW, mouseX, mouseY);
            case MODE_OTHERS -> this.renderSettings(guiGraphics, leftW, mouseX, mouseY);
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
            boolean banned = EmojiBans.isBanned(entry.name());
            guiGraphics.drawString(this.font, "." + entry.format().toLowerCase(), x + 36, y + 6, PINK);
            guiGraphics.drawString(this.font, entry.name(), x + 36, y + 18, banned ? 0xFF6E7480 : WHITE);

            boolean pending = entry.name().equals(this.pendingDelete);
            String usage = pending
                    ? Component.translatable("emoji-chat.ui.delete_confirm").getString()
                    : Component.translatable("emoji-chat.ui.use_times", EmojiUsage.get(entry.name())).getString();
            guiGraphics.drawString(this.font, usage, x + w - 148, y + 13, pending ? 0xFFFF8080 : GREY);

            int banX = x + w - 84;
            int editX = x + w - 58;
            int deleteX = x + w - 32;
            int buttonY = y + 10;
            this.drawSmallButton(guiGraphics, banX, buttonY, 22, 16,
                    Component.translatable(banned ? "emoji-chat.ui.unban_short" : "emoji-chat.ui.ban_short").getString(),
                    false, inside(mouseX, mouseY, banX, buttonY, 22, 16));
            this.drawSmallButton(guiGraphics, editX, buttonY, 22, 16,
                    Component.translatable("emoji-chat.ui.edit_short").getString(), false,
                    inside(mouseX, mouseY, editX, buttonY, 22, 16));
            this.drawSmallButton(guiGraphics, deleteX, buttonY, 22, 16,
                    Component.translatable("emoji-chat.ui.delete_short").getString(), true,
                    inside(mouseX, mouseY, deleteX, buttonY, 22, 16));
        }

        if (this.entries.size() > maxRows) {
            int barX = x + 1;
            int trackHeight = maxRows * ROW_H - 2;
            int total = this.entries.size();
            int thumbHeight = Math.max(10, trackHeight * maxRows / total);
            int thumbY = top + (trackHeight - thumbHeight) * this.scroll / Math.max(1, total - maxRows);
            guiGraphics.fill(barX, top, barX + 2, top + trackHeight, 0x40FFFFFF);
            guiGraphics.fill(barX, thumbY, barX + 2, thumbY + thumbHeight, 0xFFA0A0A0);
        }
    }

    private void renderUpload(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        int centerX = leftW + (this.width - leftW) / 2;
        int boxX = centerX - BOX / 2;
        int boxY = 46;

        guiGraphics.drawCenteredString(this.font, Component.translatable("emoji-chat.ui.legal"),
                centerX, 24, DIM);

        guiGraphics.fill(boxX - 1, boxY - 1, boxX + BOX + 1, boxY + BOX + 1, 0xFF3A3F4B);
        guiGraphics.fill(boxX, boxY, boxX + BOX, boxY + BOX, 0xFF1B1F27);
        if (this.pickedFile == null) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("emoji-chat.ui.pick"),
                    centerX, boxY + BOX / 2 - 4, GREY);
        } else if (this.previewId != null) {
            guiGraphics.blit(this.previewId, boxX, boxY, 0, 0, BOX, BOX, BOX, BOX);
        }

        String sizeText = this.pickedFile == null ? "—" : sizeLabel();
        String formatText = this.pickedFile == null ? "—" : "." + extensionLabel();
        guiGraphics.drawString(this.font, sizeText, boxX - 10 - this.font.width(sizeText), boxY + BOX / 2 - 4, WHITE);
        guiGraphics.drawString(this.font, formatText, boxX + BOX + 10, boxY + BOX / 2 - 4, PINK);

        guiGraphics.drawCenteredString(this.font, Component.translatable("emoji-chat.ui.formats"),
                centerX, boxY + BOX + 10, DIM);

        int nameY = boxY + BOX + 30;
        if (this.pickedFile != null) {
            guiGraphics.drawString(this.font, Component.translatable("emoji-chat.ui.name"),
                    centerX - 90, nameY - 10, DIM);
        }

        int buttonY = nameY + 26;
        this.drawButton(guiGraphics, centerX - 126, buttonY, 76, 20,
                Component.translatable("emoji-chat.ui.import_pack"), 0xFF2C3340,
                inside(mouseX, mouseY, centerX - 126, buttonY, 76, 20));
        this.drawButton(guiGraphics, centerX - 42, buttonY, 76, 20,
                Component.translatable("emoji-chat.ui.done"), ACCENT,
                inside(mouseX, mouseY, centerX - 42, buttonY, 76, 20));
        this.drawButton(guiGraphics, centerX + 42, buttonY, 76, 20,
                Component.translatable("emoji-chat.ui.cancel"), 0xFF2C3340,
                inside(mouseX, mouseY, centerX + 42, buttonY, 76, 20));
    }

    private void renderUploadConsent(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        int centerX = leftW + (this.width - leftW) / 2;
        guiGraphics.drawCenteredString(this.font, Component.translatable("emoji-chat.upload.title"),
                centerX, 30, PINK);
        int y = 60;
        for (int i = 1; i <= 5; i++) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("emoji-chat.upload.line" + i),
                    centerX, y, 0xFFD0D4DC);
            y += 16;
        }
        int buttonY = y + 14;
        this.drawButton(guiGraphics, centerX - 84, buttonY, 168, 20,
                Component.translatable("emoji-chat.consent.accept"), ACCENT,
                inside(mouseX, mouseY, centerX - 84, buttonY, 168, 20));
    }

    private static final int SETTING_START = 18;
    private static final int SETTING_ROW = 30;

    private void renderSettings(GuiGraphics guiGraphics, int leftW, int mouseX, int mouseY) {
        EmojiChatConfig config = EmojiChatClient.config();
        int x = leftW + 16;
        int w = this.width - x - 16;
        int y = SETTING_START;

        guiGraphics.drawString(this.font, Component.translatable("emoji-chat.ui.setting_style"), x, y + 5, WHITE);
        int styleX = x + w - 164;
        this.drawButton(guiGraphics, styleX, y, 78, 18, Component.translatable("emoji-chat.ui.classic"),
                config.menuStyle == EmojiChatConfig.MenuStyle.CLASSIC ? ACCENT : 0xFF2C3340,
                inside(mouseX, mouseY, styleX, y, 78, 18));
        this.drawButton(guiGraphics, styleX + 84, y, 78, 18, Component.translatable("emoji-chat.ui.compact"),
                config.menuStyle == EmojiChatConfig.MenuStyle.COMPACT ? ACCENT : 0xFF2C3340,
                inside(mouseX, mouseY, styleX + 84, y, 78, 18));

        this.drawStepper(guiGraphics, x, y + SETTING_ROW, w,
                Component.translatable("emoji-chat.ui.setting_scroll").getString(),
                String.valueOf(config.menuScrollSpeed), mouseX, mouseY);
        this.drawStepper(guiGraphics, x, y + SETTING_ROW * 2, w,
                Component.translatable("emoji-chat.ui.setting_scale").getString(),
                config.emojiScalePercent + "%", mouseX, mouseY);
        this.drawStepper(guiGraphics, x, y + SETTING_ROW * 3, w,
                Component.translatable("emoji-chat.ui.setting_padding").getString(),
                String.valueOf(config.emojiPaddingLines), mouseX, mouseY);

        this.drawToggle(guiGraphics, x, y + SETTING_ROW * 4, w,
                Component.translatable("emoji-chat.ui.setting_suggest").getString(),
                config.enableEmojiSuggestions, mouseX, mouseY);
        this.drawToggle(guiGraphics, x, y + SETTING_ROW * 5, w,
                Component.translatable("emoji-chat.ui.setting_upload").getString(),
                config.autoUploadOnJoin, mouseX, mouseY);
    }

    private void drawStepper(GuiGraphics guiGraphics, int x, int y, int w, String label, String value,
                             int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, label, x, y + 5, WHITE);
        int minusX = x + w - 96;
        int plusX = x + w - 26;
        this.drawSmallButton(guiGraphics, minusX, y, 20, 16, "-", false,
                inside(mouseX, mouseY, minusX, y, 20, 16));
        this.drawSmallButton(guiGraphics, plusX, y, 20, 16, "+", false,
                inside(mouseX, mouseY, plusX, y, 20, 16));
        int valueX = minusX + 24;
        int valueW = plusX - valueX;
        guiGraphics.drawString(this.font, value, valueX + (valueW - this.font.width(value)) / 2, y + 4, GREY);
    }

    private void drawToggle(GuiGraphics guiGraphics, int x, int y, int w, String label, boolean on,
                            int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, label, x, y + 5, WHITE);
        int bx = x + w - 60;
        this.drawButton(guiGraphics, bx, y, 60, 18,
                Component.translatable(on ? "emoji-chat.ui.on" : "emoji-chat.ui.off"),
                on ? ACCENT : 0xFF2C3340, inside(mouseX, mouseY, bx, y, 60, 18));
    }

    private void saveConfig() {
        AutoConfig.getConfigHolder(EmojiChatConfig.class).save();
    }

    private void importPack() {
        EmojiPackImporter importer = EmojiPackImporter.scan();
        while (!importer.done()) {
            importer.step(32);
        }
        LocalEmojiLoader.reload();
        this.entries = EmojiFiles.list();
        this.toast(Component.translatable("emoji-chat.ui.import_pack_done", importer.imported()).getString());
    }

    private void drawButton(GuiGraphics guiGraphics, int x, int y, int w, int h, Component label, int color, boolean hovered) {
        guiGraphics.fill(x, y, x + w, y + h, hovered ? 0xFF4A7FBC : color);
        guiGraphics.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, WHITE);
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
            for (int i = 0; i < this.visibleRows; i++) {
                int index = this.scroll + i;
                if (index >= this.entries.size()) {
                    break;
                }
                EmojiFiles.Entry entry = this.entries.get(index);
                int y = this.listY + i * ROW_H;
                int banX = this.listX + this.listW - 84;
                int editX = this.listX + this.listW - 58;
                int deleteX = this.listX + this.listW - 32;
                if (inside(mouseX, mouseY, banX, y + 10, 22, 16)) {
                    EmojiBans.set(entry.name(), !EmojiBans.isBanned(entry.name()));
                    return true;
                }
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

        if (this.mode == MODE_ADD_CONSENT) {
            int centerX = leftW + (this.width - leftW) / 2;
            if (inside(mouseX, mouseY, centerX - 84, 60 + 5 * 16 + 14, 168, 20)) {
                EmojiChatClient.config().acceptedUploadTerms = true;
                AutoConfig.getConfigHolder(EmojiChatConfig.class).save();
                this.mode = MODE_ADD;
                return true;
            }
        }

        if (this.mode == MODE_ADD) {
            int centerX = leftW + (this.width - leftW) / 2;
            int boxX = centerX - BOX / 2;
            if (inside(mouseX, mouseY, boxX, 46, BOX, BOX)) {
                this.minecraft.setScreen(new EmojiFilePickerScreen(this));
                return true;
            }
            int nameY = 46 + BOX + 30;
            int buttonY = nameY + 26;
            if (inside(mouseX, mouseY, centerX - 126, buttonY, 76, 20)) {
                this.importPack();
                return true;
            }
            if (inside(mouseX, mouseY, centerX - 42, buttonY, 76, 20)) {
                this.finishUpload();
                return true;
            }
            if (inside(mouseX, mouseY, centerX + 42, buttonY, 76, 20)) {
                this.cancelUpload();
                return true;
            }
        }

        if (this.mode == MODE_OTHERS) {
            EmojiChatConfig config = EmojiChatClient.config();
            int x = leftW + 16;
            int w = this.width - x - 16;
            int styleX = x + w - 164;
            if (inside(mouseX, mouseY, styleX, SETTING_START, 78, 18)) {
                config.menuStyle = EmojiChatConfig.MenuStyle.CLASSIC;
                this.saveConfig();
                return true;
            }
            if (inside(mouseX, mouseY, styleX + 84, SETTING_START, 78, 18)) {
                config.menuStyle = EmojiChatConfig.MenuStyle.COMPACT;
                this.saveConfig();
                return true;
            }
            int minusX = x + w - 96;
            int plusX = x + w - 26;
            int row1 = SETTING_START + SETTING_ROW;
            int row2 = SETTING_START + SETTING_ROW * 2;
            int row3 = SETTING_START + SETTING_ROW * 3;
            if (inside(mouseX, mouseY, minusX, row1, 20, 16)) {
                config.menuScrollSpeed = Math.max(1, config.menuScrollSpeed - 1);
                this.saveConfig();
                return true;
            }
            if (inside(mouseX, mouseY, plusX, row1, 20, 16)) {
                config.menuScrollSpeed = Math.min(5, config.menuScrollSpeed + 1);
                this.saveConfig();
                return true;
            }
            if (inside(mouseX, mouseY, minusX, row2, 20, 16)) {
                config.emojiScalePercent = Math.max(100, config.emojiScalePercent - 50);
                this.saveConfig();
                return true;
            }
            if (inside(mouseX, mouseY, plusX, row2, 20, 16)) {
                config.emojiScalePercent = Math.min(500, config.emojiScalePercent + 50);
                this.saveConfig();
                return true;
            }
            if (inside(mouseX, mouseY, minusX, row3, 20, 16)) {
                config.emojiPaddingLines = Math.max(0, config.emojiPaddingLines - 1);
                this.saveConfig();
                return true;
            }
            if (inside(mouseX, mouseY, plusX, row3, 20, 16)) {
                config.emojiPaddingLines = Math.min(4, config.emojiPaddingLines + 1);
                this.saveConfig();
                return true;
            }
            int toggleX = x + w - 60;
            if (inside(mouseX, mouseY, toggleX, SETTING_START + SETTING_ROW * 4, 60, 18)) {
                config.enableEmojiSuggestions = !config.enableEmojiSuggestions;
                this.saveConfig();
                return true;
            }
            if (inside(mouseX, mouseY, toggleX, SETTING_START + SETTING_ROW * 5, 60, 18)) {
                config.autoUploadOnJoin = !config.autoUploadOnJoin;
                this.saveConfig();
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
                if (EmojiChatClient.config().acceptedUploadTerms) {
                    this.mode = MODE_ADD;
                    this.entries = EmojiFiles.list();
                } else {
                    this.mode = MODE_ADD_CONSENT;
                }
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

    public void setPickedFile(Path path) {
        this.pickedFile = path;
        try {
            byte[] data = Files.readAllBytes(path);
            NativeImage image = NativeImage.read(new ByteArrayInputStream(data));
            if (this.previewId != null) {
                Minecraft.getInstance().getTextureManager().release(this.previewId);
            }
            this.previewId = EmojiChat.id("preview");
            Minecraft.getInstance().getTextureManager().register(this.previewId, new DynamicTexture(image));
            String stem = EmojiRules.stripExtension(path.getFileName().toString());
            this.nameBox.setValue(stem == null ? "" : stem);
        } catch (Exception e) {
            this.toast(Component.translatable("emoji-chat.ui.import_failed", path.toString()).getString());
        }
    }

    private String extensionLabel() {
        if (this.pickedFile == null) {
            return "";
        }
        String extension = EmojiRules.extensionOfFile(this.pickedFile.getFileName().toString());
        return extension == null ? "" : extension.toUpperCase();
    }

    private String sizeLabel() {
        if (this.pickedFile == null) {
            return "—";
        }
        try {
            long bytes = Files.size(this.pickedFile);
            if (bytes < 1024) {
                return bytes + "B";
            }
            if (bytes < 1024 * 1024) {
                return (bytes / 1024) + "kB";
            }
            return String.format("%.1fMB", bytes / 1024.0 / 1024.0);
        } catch (Exception e) {
            return "—";
        }
    }

    private void finishUpload() {
        if (this.pickedFile == null) {
            return;
        }
        String name = this.nameBox.getValue().trim();
        if (EmojiFiles.importAs(this.pickedFile, name)) {
            LocalEmojiLoader.reload();
            this.entries = EmojiFiles.list();
            this.toast(Component.translatable("emoji-chat.ui.added", name).getString());
            this.cancelUpload();
            this.mode = MODE_MANAGE;
        } else {
            this.toast(Component.translatable("emoji-chat.ui.add_failed").getString());
        }
    }

    private void cancelUpload() {
        this.pickedFile = null;
        if (this.previewId != null) {
            Minecraft.getInstance().getTextureManager().release(this.previewId);
            this.previewId = null;
        }
        if (this.nameBox != null) {
            this.nameBox.setValue("");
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
        EmojiChatClient.sendRename(oldName, newName);
        EmojiUsage.rename(oldName, newName);
        LocalEmojiLoader.reload();
        this.entries = EmojiFiles.list();
        this.toast(Component.translatable("emoji-chat.ui.renamed", newName).getString());
    }

    private void toast(String message) {
        this.toast = message;
        this.toastAt = Util.getMillis() + 2500L;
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

    @Override
    public void onClose() {
        this.cancelUpload();
        EmojiUsage.save();
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
