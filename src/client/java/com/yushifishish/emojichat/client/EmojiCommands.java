package com.yushifishish.emojichat.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.yushifishish.emojichat.EmojiRules;
import com.yushifishish.emojichat.client.ui.EmojiManagerScreen;
import com.yushifishish.emojichat.client.ui.EmojiViewScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

public final class EmojiCommands {
    private EmojiCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("yushifishish")
                        .then(ClientCommandManager.literal("emojichat")
                                .then(ClientCommandManager.literal("custom")
                                        .executes(context -> list(context.getSource()))
                                        .then(ClientCommandManager.literal("refresh")
                                                .executes(context -> refresh(context.getSource()))))
                                .then(ClientCommandManager.literal("menu")
                                        .executes(context -> menu(context.getSource())))
                                .then(ClientCommandManager.literal("pack")
                                        .executes(context -> packs(context.getSource()))
                                        .then(ClientCommandManager.literal("refresh")
                                                .executes(context -> packRefresh(context.getSource()))))
                                .then(ClientCommandManager.literal("ban")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                                .suggests(EmojiCommands::suggestNames)
                                                .executes(context -> ban(context.getSource(),
                                                        StringArgumentType.getString(context, "name"), true))))
                                .then(ClientCommandManager.literal("permit")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                                .suggests(EmojiCommands::suggestNames)
                                                .executes(context -> ban(context.getSource(),
                                                        StringArgumentType.getString(context, "name"), false))))
                                .then(ClientCommandManager.literal("see")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                                .suggests(EmojiCommands::suggestNames)
                                                .executes(context -> see(context.getSource(),
                                                        StringArgumentType.getString(context, "name")))))
                                .then(ClientCommandManager.literal("add")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                                .suggests(EmojiCommands::suggestNames)
                                                .executes(context -> add(context.getSource(),
                                                        StringArgumentType.getString(context, "name")))))
                                .then(ClientCommandManager.literal("?")
                                        .executes(context -> help(context.getSource())))
                                .then(ClientCommandManager.literal("help")
                                        .executes(context -> help(context.getSource())))));
    }

    private static CompletableFuture<Suggestions> suggestNames(CommandContext<FabricClientCommandSource> context,
                                                               SuggestionsBuilder builder) {
        for (String name : EmojiTextureManager.getAllNames()) {
            builder.suggest(name);
        }
        return builder.buildFuture();
    }

    private static int list(FabricClientCommandSource source) {
        List<String> names = new ArrayList<>(EmojiTextureManager.getAllNames());
        names.sort(String.CASE_INSENSITIVE_ORDER);
        if (names.isEmpty()) {
            source.sendFeedback(Component.translatable("emoji-chat.command.custom_empty").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        StringBuilder builder = new StringBuilder();
        for (String name : names) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            if (EmojiBans.isBanned(name)) {
                builder.append("✕");
            }
            builder.append(name);
        }
        source.sendFeedback(Component.translatable("emoji-chat.command.custom_list", names.size(), builder.toString()));
        return names.size();
    }

    private static int refresh(FabricClientCommandSource source) {
        LocalEmojiLoader.reload();
        source.sendFeedback(Component.translatable("emoji-chat.command.custom_refreshed",
                EmojiTextureManager.getAllNames().size()));
        return 1;
    }

    private static int menu(FabricClientCommandSource source) {
        Minecraft.getInstance().setScreen(new EmojiManagerScreen(null));
        return 1;
    }

    private static int packs(FabricClientCommandSource source) {
        Map<ResourceLocation, Resource> found = resourceManager().listResources("emoji",
                location -> EmojiRules.extensionOfFile(location.getPath()) != null);
        Map<String, Integer> byNamespace = new TreeMap<>();
        for (ResourceLocation location : found.keySet()) {
            byNamespace.merge(location.getNamespace(), 1, Integer::sum);
        }
        if (byNamespace.isEmpty()) {
            source.sendFeedback(Component.translatable("emoji-chat.command.pack_empty").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        for (Map.Entry<String, Integer> entry : byNamespace.entrySet()) {
            source.sendFeedback(Component.translatable("emoji-chat.command.pack_entry",
                    entry.getKey(), entry.getValue()));
        }
        return byNamespace.size();
    }

    private static int packRefresh(FabricClientCommandSource source) {
        EmojiPackImporter importer = EmojiPackImporter.scan();
        while (!importer.done()) {
            importer.step(32);
        }
        LocalEmojiLoader.reload();
        source.sendFeedback(Component.translatable("emoji-chat.command.pack_refreshed",
                importer.imported(), importer.skipped()));
        return importer.imported();
    }

    private static int ban(FabricClientCommandSource source, String name, boolean banned) {
        if (!EmojiRules.isValidName(name)) {
            source.sendFeedback(Component.translatable("emoji-chat.command.bad_name").withStyle(ChatFormatting.RED));
            return 0;
        }
        EmojiBans.set(name, banned);
        source.sendFeedback(Component.translatable(
                banned ? "emoji-chat.command.banned" : "emoji-chat.command.permitted", name));
        return 1;
    }

    private static int see(FabricClientCommandSource source, String name) {
        if (!EmojiTextureManager.has(name)) {
            source.sendFeedback(Component.translatable("emoji-chat.command.missing", name).withStyle(ChatFormatting.RED));
            return 0;
        }
        Minecraft.getInstance().setScreen(new EmojiViewScreen(name));
        return 1;
    }

    private static int add(FabricClientCommandSource source, String name) {
        byte[] data = EmojiTextureManager.getOriginal(name);
        if (data == null) {
            source.sendFeedback(Component.translatable("emoji-chat.command.missing", name).withStyle(ChatFormatting.RED));
            return 0;
        }
        if (EmojiFiles.write(name, data)) {
            LocalEmojiLoader.reload();
            source.sendFeedback(Component.translatable("emoji-chat.command.added", name));
            return 1;
        }
        source.sendFeedback(Component.translatable("emoji-chat.command.add_failed", name).withStyle(ChatFormatting.RED));
        return 0;
    }

    private static int help(FabricClientCommandSource source) {
        for (int i = 1; i <= 9; i++) {
            source.sendFeedback(Component.translatable("emoji-chat.command.help" + i).withStyle(ChatFormatting.GRAY));
        }
        return 1;
    }

    private static ResourceManager resourceManager() {
        return Minecraft.getInstance().getResourceManager();
    }
}
