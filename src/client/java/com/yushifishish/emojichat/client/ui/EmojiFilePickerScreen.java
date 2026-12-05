package com.yushifishish.emojichat.client.ui;

import com.yushifishish.emojichat.client.EmojiFiles;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public class EmojiFilePickerScreen extends Screen {
    private static final int ROW_H = 16;
    private final EmojiManagerScreen parent;
    private final List<Path> roots = new ArrayList<>();
    private Path current;
    private List<Path> items = List.of();
    private int scroll;
    private int listX;
    private int listY;
    private int listW;
    private int listRows;

    public EmojiFilePickerScreen(EmojiManagerScreen parent) {
        super(Component.translatable("emoji-chat.pick.title"));
        this.parent = parent;
        addRoot(EmojiFiles.folder());
        addRoot(Path.of("/sdcard/Download"));
        addRoot(Path.of("/sdcard/Pictures"));
        addRoot(Path.of("/sdcard/DCIM"));
        this.current = this.roots.isEmpty() ? Path.of(".") : this.roots.get(0);
        refresh();
    }

    private void addRoot(Path path) {
        try {
            if (Files.isDirectory(path)) {
                this.roots.add(path);
            }
        } catch (Exception ignored) {
        }
    }

    private void refresh() {
        List<Path> found = new ArrayList<>();
        if (Files.isDirectory(this.current)) {
            try (Stream<Path> stream = Files.list(this.current)) {
                stream.filter(path -> !path.getFileName().toString().startsWith("."))
                        .sorted(Comparator.comparingInt((Path path) -> Files.isDirectory(path) ? 0 : 1)
                                .thenComparing((Path path) -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                        .forEach(path -> {
                            if (Files.isDirectory(path) || EmojiRules.extensionOfFile(path.getFileName().toString()) != null) {
                                found.add(path);
                            }
                        });
            } catch (Exception ignored) {
            }
        }
        this.items = found;
        this.scroll = 0;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

        int rootX = 10;
        for (Path root : this.roots) {
            String label = root.getFileName() == null ? root.toString() : root.getFileName().toString();
            int width = Math.min(110, this.font.width(label) + 12);
            boolean hovered = mouseX >= rootX && mouseX <= rootX + width && mouseY >= 26 && mouseY <= 42;
            guiGraphics.fill(rootX, 26, rootX + width, 42, hovered ? 0xFF3A6EA8 : 0xFF232833);
            guiGraphics.drawString(this.font, label, rootX + 6, 31, 0xFFFFFFFF);
            rootX += width + 6;
        }
        guiGraphics.drawString(this.font, Component.literal(this.current.toString()), 10, 48, 0xFF6E7480);

        this.listX = 10;
        this.listY = 60;
        this.listW = this.width - 20;
        int rows = Math.max(1, (this.height - this.listY - 12) / ROW_H);
        this.listRows = rows;
        int maxScroll = Math.max(0, this.items.size() - rows);
        this.scroll = Math.max(0, Math.min(maxScroll, this.scroll));

        for (int i = 0; i < rows; i++) {
            int index = this.scroll + i;
            if (index >= this.items.size()) {
                break;
            }
            Path path = this.items.get(index);
            int y = this.listY + i * ROW_H;
            boolean hovered = mouseX >= this.listX && mouseX <= this.listX + this.listW && mouseY >= y && mouseY < y + ROW_H;
            if (hovered) {
                guiGraphics.fill(this.listX, y, this.listX + this.listW, y + ROW_H - 1, 0x30FFFFFF);
            }
            boolean directory = Files.isDirectory(path);
            String label = path.getFileName().toString() + (directory ? "/" : "");
            guiGraphics.drawString(this.font, label, this.listX + 4, y + 4, directory ? 0xFFFFD966 : 0xFFE6E9EF);
        }
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int rootX = 10;
        for (Path root : this.roots) {
            String label = root.getFileName() == null ? root.toString() : root.getFileName().toString();
            int width = Math.min(110, this.font.width(label) + 12);
            if (mouseX >= rootX && mouseX <= rootX + width && mouseY >= 26 && mouseY <= 42) {
                this.current = root;
                refresh();
                return true;
            }
            rootX += width + 6;
        }
        if (mouseX >= this.listX && mouseX <= this.listX + this.listW && mouseY >= this.listY) {
            int row = (int) ((mouseY - this.listY) / ROW_H);
            int index = this.scroll + row;
            if (index >= 0 && index < this.items.size()) {
                Path path = this.items.get(index);
                if (Files.isDirectory(path)) {
                    this.current = path;
                    refresh();
                } else {
                    this.parent.setPickedFile(path);
                    this.minecraft.setScreen(this.parent);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, this.items.size() - this.listRows);
        if (scrollY != 0) {
            this.scroll = Math.max(0, Math.min(maxScroll, this.scroll + (scrollY > 0 ? -1 : 1)));
        }
        return true;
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
