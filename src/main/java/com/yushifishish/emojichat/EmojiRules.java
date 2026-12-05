package com.yushifishish.emojichat;

import java.util.regex.Pattern;

public final class EmojiRules {
	public static final int MAX_NAME_LENGTH = 32;
	public static final int MAX_BYTES = 128 * 1024;
	public static final int MAX_EMOJIS = 96;
	public static final String DEFAULT_PREFIX = "yfEmjc_";

	private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
	private static final Pattern ILLEGAL = Pattern.compile("[\\s\\[\\]\\\\/:;\"'<>|?*\\u0000-\\u001F]");
	private static final Pattern ROMAN = Pattern.compile("(?i)i+");

	private EmojiRules() {
	}

	public static boolean isValidName(String name) {
		if (name == null || name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
			return false;
		}
		if (ILLEGAL.matcher(name).find()) {
			return false;
		}
		return !ROMAN.matcher(name).matches();
	}

	public static boolean isValidPng(byte[] data) {
		if (data == null || data.length < PNG_SIGNATURE.length || data.length > MAX_BYTES) {
			return false;
		}
		for (int i = 0; i < PNG_SIGNATURE.length; i++) {
			if (data[i] != PNG_SIGNATURE[i]) {
				return false;
			}
		}
		return true;
	}
}
