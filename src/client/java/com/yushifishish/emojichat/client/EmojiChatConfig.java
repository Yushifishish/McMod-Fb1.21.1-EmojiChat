package com.yushifishish.emojichat.client;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

@Config(name = "emoji-chat")
public class EmojiChatConfig implements ConfigData {
	@ConfigEntry.Gui.Tooltip
	public boolean enableEmojiSuggestions = true;

	@ConfigEntry.Gui.Tooltip
	public boolean autoUploadOnJoin = true;

	@ConfigEntry.Gui.Tooltip
	public String customEmojiFolder = "config/emoji-chat/custom";

	@ConfigEntry.Gui.Tooltip
	public String tokenPrefix = "yfEmjc_";
}
