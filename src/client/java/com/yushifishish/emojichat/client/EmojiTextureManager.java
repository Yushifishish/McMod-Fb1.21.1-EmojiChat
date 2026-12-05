package com.yushifishish.emojichat.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EmojiTextureManager {
    private static final Map<String, ResourceLocation> TEXTURES = new ConcurrentHashMap<>();
    private static final Map<String, byte[]> ORIGINAL_DATA = new ConcurrentHashMap<>();
    private static final Map<String, String> ALIASES = new ConcurrentHashMap<>();
    private static final Map<String, String> BY_HASH = new ConcurrentHashMap<>();
    private static final Map<String, String> OWNERS = new ConcurrentHashMap<>();

    public static void put(String name, byte[] data) {
        put(name, data, "");
    }

    public static void put(String name, byte[] data, String owner) {
        if (!EmojiRules.isValidName(name) || !EmojiRules.isValidImage(data)) {
            return;
        }
        String key = owner.isEmpty() ? name : name + "@" + owner;
        name = key;
        if (!owner.isEmpty()) {
            OWNERS.put(name, owner);
        }
        byte[] current = ORIGINAL_DATA.get(name);
        if (current != null && java.util.Arrays.equals(current, data)) {
            return;
        }
        String hash = hash(data);
        String canonical = BY_HASH.get(hash);
        if (canonical != null && !canonical.equals(name)) {
            ALIASES.put(name, canonical);
            return;
        }
        try {
            ORIGINAL_DATA.put(name, data);
            
            NativeImage image = NativeImage.read(new ByteArrayInputStream(data));
            
            // 👇 核心修复：强制把原图缩放到 96x96！
            int maxSize = 96;
            float ratio = Math.min((float) maxSize / image.getWidth(), (float) maxSize / image.getHeight());
            int newWidth = Math.max(1, (int) (image.getWidth() * ratio));
            int newHeight = Math.max(1, (int) (image.getHeight() * ratio));
            
            NativeImage scaledImage = new NativeImage(newWidth, newHeight, false);
            image.resizeSubRectTo(0, 0, image.getWidth(), image.getHeight(), scaledImage);
            image.close(); // 释放原图内存

            DynamicTexture texture = new DynamicTexture(scaledImage);
            String safePath = UUID.nameUUIDFromBytes(name.getBytes()).toString().replace("-", "");
            ResourceLocation id = EmojiChat.id("emoji/" + safePath);
            
            Minecraft.getInstance().getTextureManager().register(id, texture);
            TEXTURES.put(name, id);
            BY_HASH.put(hash, name);
            if (!owner.isEmpty()) {
                ALIASES.putIfAbsent(name.substring(0, name.length() - owner.length() - 1), name);
            }
            
        } catch (Exception e) {
            EmojiChat.LOGGER.error("Failed to load emoji: " + name, e);
        }
    }

    public static void clear() {
        TextureManager manager = Minecraft.getInstance().getTextureManager();
        for (ResourceLocation id : TEXTURES.values()) {
            manager.release(id);
        }
        TEXTURES.clear();
        ORIGINAL_DATA.clear();
        ALIASES.clear();
        BY_HASH.clear();
        OWNERS.clear();
    }

    public static void removeByName(String name) {
        remove(name);
        for (String key : new ArrayList<>(TEXTURES.keySet())) {
            if (key.startsWith(name + "@")) {
                remove(key);
            }
        }
    }

    public static void remove(String name) {
        ResourceLocation id = TEXTURES.remove(name);
        byte[] data = ORIGINAL_DATA.remove(name);
        if (data != null) {
            BY_HASH.remove(hash(data));
        }
        OWNERS.remove(name);
        ALIASES.remove(name);
        ALIASES.values().removeIf(name::equals);
        if (id != null) {
            Minecraft.getInstance().getTextureManager().release(id);
        }
    }

    private static String hash(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] sum = digest.digest(data);
            StringBuilder builder = new StringBuilder(sum.length * 2);
            for (byte b : sum) {
                builder.append(Character.forDigit((b >> 4) & 0xF, 16));
                builder.append(Character.forDigit(b & 0xF, 16));
            }
            return builder.toString();
        } catch (Exception e) {
            return Integer.toHexString(java.util.Arrays.hashCode(data));
        }
    }

    private static String resolve(String name) {
        String alias = ALIASES.get(name);
        if (alias != null) {
            return alias;
        }
        if (TEXTURES.containsKey(name)) {
            return name;
        }
        int at = name.lastIndexOf('@');
        if (at > 0) {
            String prefix = name.substring(0, at);
            String owner = name.substring(at + 1);
            Minecraft minecraft = Minecraft.getInstance();
            String self = minecraft.player == null ? "" : minecraft.player.getGameProfile().getName();
            if (!self.isEmpty() && owner.equals(self) && TEXTURES.containsKey(prefix)) {
                return prefix;
            }
        }
        return name;
    }

    public static String stripSelfOwner(String name) {
        int at = name.lastIndexOf('@');
        if (at > 0) {
            Minecraft minecraft = Minecraft.getInstance();
            String self = minecraft.player == null ? "" : minecraft.player.getGameProfile().getName();
            if (!self.isEmpty() && name.substring(at + 1).equals(self)) {
                return name.substring(0, at);
            }
        }
        return name;
    }
    public static String ownerOf(String name) { return OWNERS.getOrDefault(resolve(name), ""); }
    public static List<String> getAllNames() { return new ArrayList<>(TEXTURES.keySet()); }
    public static ResourceLocation getTexture(String name) { return TEXTURES.get(resolve(name)); }
    public static byte[] getOriginal(String name) { return ORIGINAL_DATA.get(resolve(name)); }
    public static boolean has(String name) { return TEXTURES.containsKey(resolve(name)); }
}
