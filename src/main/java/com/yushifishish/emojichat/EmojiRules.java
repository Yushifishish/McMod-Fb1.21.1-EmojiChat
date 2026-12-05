package com.yushifishish.emojichat;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class EmojiRules {
	public static final int MAX_NAME_LENGTH = 32;
	public static final int MAX_BYTES = 128 * 1024;
	public static final int MAX_EMOJIS = 96;
	public static final List<String> EXTENSIONS = List.of("png", "jpg", "jpeg");
	public static final String DEFAULT_PREFIX = "yfEmjc_";

	private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
	private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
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

	public static String extensionOf(byte[] data) {
		if (matches(data, PNG_SIGNATURE)) {
			return "png";
		}
		if (matches(data, JPEG_SIGNATURE)) {
			return "jpg";
		}
		return null;
	}

	public static boolean isValidImage(byte[] data) {
		if (data == null || data.length < 8 || data.length > MAX_BYTES) {
			return false;
		}
		return extensionOf(data) != null;
	}

	private static boolean matches(byte[] data, byte[] signature) {
		if (data.length < signature.length) {
			return false;
		}
		for (int i = 0; i < signature.length; i++) {
			if (data[i] != signature[i]) {
				return false;
			}
		}
		return true;
	}

	public static String stripExtension(String fileName) {
		String lower = fileName.toLowerCase(Locale.ROOT);
		for (String extension : EXTENSIONS) {
			if (lower.endsWith("." + extension)) {
				return fileName.substring(0, fileName.length() - extension.length() - 1);
			}
		}
		return null;
	}

	public static String extensionOfFile(String fileName) {
		String lower = fileName.toLowerCase(Locale.ROOT);
		for (String extension : EXTENSIONS) {
			if (lower.endsWith("." + extension)) {
				return extension;
			}
		}
		return null;
	}
}
