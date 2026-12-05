package com.yushifishish.emojichat.network;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record EmojiSyncPayload(String name, byte[] data) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EmojiSyncPayload> TYPE =
			new CustomPacketPayload.Type<>(EmojiChat.id("sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EmojiSyncPayload> CODEC =
			StreamCodec.composite(
					ByteBufCodecs.stringUtf8(EmojiRules.MAX_NAME_LENGTH), EmojiSyncPayload::name,
					ByteBufCodecs.byteArray(EmojiRules.MAX_BYTES), EmojiSyncPayload::data,
					EmojiSyncPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
