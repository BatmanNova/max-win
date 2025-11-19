package com.lootOverlayCustomizer;

import net.runelite.client.config.*;

@ConfigGroup(LootOverlayCustomizerConfig.GROUP)
public interface LootOverlayCustomizerConfig extends Config
{
	String GROUP = "lootOverlayCustomizer";

	@ConfigItem(
			keyName = "imagePath",
			name = "Image File Path",
			description = "Full system paths separated by a semicolon (;). Supports .png, .jpg, .gif. <br>Example: C:\\img1.gif;C:\\img2.png",
			position = 0
	)
	default String imagePath()
	{
		return "";
	}
	@ConfigItem(
			keyName = "enableImage",
			name = "Enable Image",
			description = "Display an image when a drop occurs",
			position = 1
	)
	default boolean enableImage() {
		return true;
	}

	@ConfigItem(
			keyName = "soundPath",
			name = "Sound File Path",
			description = "Full system path to the .wav file (e.g. C:\\Users\\Name\\Music\\fanfare.wav)",
			position = 2
	)
	default String soundPath()
	{
		return "";
	}

	@Range(
			min = 0,
			max = 100
	)
	@ConfigItem(
			keyName = "audioVolume",
			name = "Audio Volume",
			description = "Volume percentage (0-100)",
			position = 3
	)
	default int audioVolume()
	{
		return 50;
	}

	@ConfigItem(
			keyName = "enableSound",
			name = "Enable Sound",
			description = "Full system paths to .wav files separated by a semicolon (;).",
			position = 4
	)
	default boolean enableSound() {
		return false;
	}

	@Range(
			min = 1,
			max = 30
	)
	@ConfigItem(
			keyName = "displayDuration",
			name = "Duration (Seconds)",
			description = "How long the image and sound last.",
			position = 5
	)
	default int displayDuration()
	{
		return 5;
	}

}
