package com.yushifishish.emojichat.network;

import com.yushifishish.emojichat.EmojiChat;
import com.yushifishish.emojichat.EmojiRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record EmojiRemovePayload(String name) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EmojiRemovePayload> TYPE =
			new CustomPacketPayload.Type<>(EmojiChat.id("remove"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EmojiRemovePayload> CODEC =
			StreamCodec.composite(
					ByteBufCodecs.stringUtf8(EmojiRules.MAX_NAME_LENGTH), EmojiRemovePayload::name,
					EmojiRemovePayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
