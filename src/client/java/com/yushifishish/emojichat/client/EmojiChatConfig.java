package com.yushifishish.emojichat.client;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

@Config(name = "emoji-chat")
public class EmojiChatConfig implements ConfigData {
	public enum MenuStyle {
		CLASSIC,
		COMPACT
	}

	@ConfigEntry.Gui.Tooltip
	public boolean enableEmojiSuggestions = true;

	@ConfigEntry.Gui.Tooltip
	public boolean autoUploadOnJoin = true;

	@ConfigEntry.Gui.Tooltip
	public String customEmojiFolder = "config/emoji-chat/custom";

	@ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
	public MenuStyle menuStyle = MenuStyle.CLASSIC;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 1, max = 5)
	public int menuScrollSpeed = 2;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 100, max = 500)
	public int emojiScalePercent = 400;

	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = 0, max = 4)
	public int emojiPaddingLines = 2;

	@ConfigEntry.Gui.Tooltip
	public boolean acceptedTerms = false;

	@ConfigEntry.Gui.Tooltip
	public boolean acceptedUploadTerms = false;
}
