package com.yushifishish.emojichat.network;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record EmojiSyncPayload(String name, String owner, byte[] data) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EmojiSyncPayload> TYPE =
			new CustomPacketPayload.Type<>(EmojiChat.id("sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EmojiSyncPayload> CODEC =
			StreamCodec.composite(
					ByteBufCodecs.stringUtf8(EmojiRules.MAX_NAME_LENGTH), EmojiSyncPayload::name,
					ByteBufCodecs.stringUtf8(32), EmojiSyncPayload::owner,
					ByteBufCodecs.byteArray(EmojiRules.MAX_BYTES), EmojiSyncPayload::data,
					EmojiSyncPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
