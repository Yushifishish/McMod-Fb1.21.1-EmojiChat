package com.yushifishish.emojichat.client;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class EmojiPackImporter {
    private final List<ResourceLocation> queue = new ArrayList<>();
    private int index;
    private int imported;
    private int skipped;

    public static EmojiPackImporter scan() {
        EmojiPackImporter importer = new EmojiPackImporter();
        try {
            ResourceManager manager = Minecraft.getInstance().getResourceManager();
            Map<ResourceLocation, Resource> found = manager.listResources("emoji",
                    location -> EmojiRules.extensionOfFile(location.getPath()) != null);
            Set<String> existing = new LinkedHashSet<>();
            for (EmojiFiles.Entry entry : EmojiFiles.list()) {
                existing.add(entry.name());
            }
            Set<String> seen = new LinkedHashSet<>();
            for (ResourceLocation location : found.keySet()) {
                String path = location.getPath();
                String fileName = path.substring(path.lastIndexOf('/') + 1);
                String name = EmojiRules.stripExtension(fileName);
                if (name == null || !EmojiRules.isValidName(name) || !seen.add(name) || existing.contains(name)) {
                    continue;
                }
                importer.queue.add(location);
            }
        } catch (Exception e) {
            EmojiChat.LOGGER.error("Failed to scan resource packs for emojis", e);
        }
        return importer;
    }

    public int total() {
        return this.queue.size();
    }

    public int imported() {
        return this.imported;
    }

    public int skipped() {
        return this.skipped;
    }

    public float progress() {
        return this.queue.isEmpty() ? 1.0F : (float) this.index / this.queue.size();
    }

    public boolean done() {
        return this.index >= this.queue.size();
    }

    public void step(int count) {
        for (int i = 0; i < count && this.index < this.queue.size(); i++, this.index++) {
            ResourceLocation location = this.queue.get(this.index);
            String path = location.getPath();
            String fileName = path.substring(path.lastIndexOf('/') + 1);
            String name = EmojiRules.stripExtension(fileName);
            try {
                Resource resource = Minecraft.getInstance().getResourceManager().getResource(location).orElse(null);
                if (resource == null) {
                    this.skipped++;
                    continue;
                }
                byte[] data;
                try (InputStream stream = resource.open()) {
                    data = stream.readAllBytes();
                }
                if (!EmojiRules.isValidImage(data)) {
                    this.skipped++;
                    continue;
                }
                Path folder = EmojiFiles.folder();
                Files.createDirectories(folder);
                Files.write(folder.resolve(name + "." + EmojiRules.extensionOf(data)), data);
                this.imported++;
            } catch (Exception e) {
                this.skipped++;
            }
        }
    }
}
