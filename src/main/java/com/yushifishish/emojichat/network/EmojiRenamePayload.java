package com.yushifishish.emojichat.network;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record EmojiRenamePayload(String oldName, String newName) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EmojiRenamePayload> TYPE =
			new CustomPacketPayload.Type<>(EmojiChat.id("rename"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EmojiRenamePayload> CODEC =
			StreamCodec.composite(
					ByteBufCodecs.stringUtf8(EmojiRules.MAX_NAME_LENGTH), EmojiRenamePayload::oldName,
					ByteBufCodecs.stringUtf8(EmojiRules.MAX_NAME_LENGTH), EmojiRenamePayload::newName,
					EmojiRenamePayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
