package com.lootOverlayCustomizer;

import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.IOException;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LootOverlayCustomizerPluginTest
{
	@Mock
	private Client client;

	@Mock
	private LootOverlayCustomizerConfig config;

	@Mock
	private OverlayManager overlayManager;

	@Mock
	private LootOverlayCustomizerOverlay overlay;

	@InjectMocks
	private LootOverlayCustomizerPlugin plugin;

	private File tempImageFile;

	@BeforeEach
	void setUp() throws IOException
	{
		// 1. Create a temporary dummy file so the plugin's file.exists() check passes
		tempImageFile = File.createTempFile("test_loot", ".png");

		// 2. Use lenient().when(...) because not every test will trigger the image loading logic.
		//    (e.g., testIgnoredMessage returns before calling config.imagePath())
		lenient().when(config.imagePath()).thenReturn(tempImageFile.getAbsolutePath());
		lenient().when(config.soundPath()).thenReturn("");
	}

	@AfterEach
	void tearDown()
	{
		// Clean up the temp file
		if (tempImageFile != null && tempImageFile.exists())
		{
			tempImageFile.delete();
		}
	}

	@Test
	void testCollectionLogTrigger()
	{
		// Arrange
		when(client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM)).thenReturn(1);
		ChatMessage event = new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", "New item added to your collection log: Twisted Bow", "", 0);

		// Act
		plugin.onChatMessage(event);

		// Assert
		// Verify that the overlay was told to show images
		verify(overlay, times(1)).showLoot(anyList());
	}

	@Test
	void testValuableDropTrigger()
	{
		// Arrange
		// This regex string mimics the in-game message logic
		String dropMessage = "<col=ef1020>Valuable drop: Abyssal whip (2,400,000 coins)</col>";
		ChatMessage event = new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", dropMessage, "", 0);

		// Act
		plugin.onChatMessage(event);

		// Assert
		verify(overlay, times(1)).showLoot(anyList());
	}

	@Test
	void testPetTrigger()
	{
		// Arrange
		String petMsg = "You have a funny feeling like you're being followed";
		ChatMessage event = new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", petMsg, "", 0);

		// Act
		plugin.onChatMessage(event);

		// Assert
		verify(overlay, times(1)).showLoot(anyList());
	}

	@Test
	void testIgnoredMessage()
	{
		// Arrange
		ChatMessage event = new ChatMessage(null, ChatMessageType.PUBLICCHAT, "PlayerObj", "Hi testing", "", 0);

		// Act
		plugin.onChatMessage(event);

		// Assert
		verify(overlay, never()).showLoot(anyList());
	}

	@Test
	void testCollectionLogDisabled()
	{
		// Arrange
		// Simulate the Collection Log popup being disabled in game settings
		when(client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM)).thenReturn(0);
		ChatMessage event = new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", "New item added to your collection log: Twisted Bow", "", 0);

		// Act
		plugin.onChatMessage(event);

		// Assert
		verify(overlay, never()).showLoot(anyList());
	}
}