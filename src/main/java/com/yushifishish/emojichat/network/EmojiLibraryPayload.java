package com.yushifishish.emojichat.network;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public record EmojiLibraryPayload(List<String> names) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EmojiLibraryPayload> TYPE =
			new CustomPacketPayload.Type<>(EmojiChat.id("library"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EmojiLibraryPayload> CODEC =
			StreamCodec.composite(
					ByteBufCodecs.stringUtf8(EmojiRules.MAX_NAME_LENGTH)
							.apply(ByteBufCodecs.list()),
					EmojiLibraryPayload::names,
					EmojiLibraryPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
