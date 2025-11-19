package com.lootOverlayCustomizer;

import com.google.common.collect.ImmutableList;
import com.google.inject.Provides;
import javax.inject.Inject;
import javax.sound.sampled.*;
import javax.swing.ImageIcon;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

import java.awt.*;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@PluginDescriptor(
		name = "Loot Overlay Customizer"
)
public class LootOverlayCustomizerPlugin extends Plugin {
	private static final String COLLECTION_LOG_TEXT = "New item added to your collection log: ";
	private static final Pattern VALUABLE_DROP_PATTERN = Pattern.compile(".*Valuable drop: ([^<>]+?\\(((?:\\d+,?)+) coins\\))(?:</col>)?");
	private static final ImmutableList<String> PET_MESSAGES = ImmutableList.of(
			"You have a funny feeling like you're being followed",
			"You feel something weird sneaking into your backpack",
			"You have a funny feeling like you would have been followed"
	);

	@Inject
	private Client client;

	@Inject
	private LootOverlayCustomizerConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private LootOverlayCustomizerOverlay overlay;

	// Cache a list of images
	private List<Image> cachedImages = new ArrayList<>();
	private String lastLoadedImagePath = "";

	@Override
	protected void startUp() throws Exception {
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown() throws Exception {
		overlayManager.remove(overlay);
		cachedImages.clear();
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		String cleanMessage = Text.removeTags(event.getMessage());
		boolean trigger = event.getMessage().startsWith(COLLECTION_LOG_TEXT)
				&& client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM) == 1;

        Matcher valMatcher = VALUABLE_DROP_PATTERN.matcher(event.getMessage());
		if (valMatcher.find()) {
			trigger = true;
		}

		if (PET_MESSAGES.stream().anyMatch(cleanMessage::contains)) {
			trigger = true;
		}

		if (trigger) {
			triggerAlert();
		}
	}

	private void triggerAlert() {
		// Images
		List<Image> images = getImages();
		if (!images.isEmpty()) {
			overlay.showLoot(images);
		}

		// Sounds
		String soundPathString = config.soundPath();
		if (soundPathString != null && !soundPathString.isEmpty()) {
			String[] paths = soundPathString.split(";");
			for (String path : paths) {
				String cleanPath = path.trim();
				if (!cleanPath.isEmpty()) {
					// new thread per sound so they are played at the same time
					new Thread(() -> playSingleSound(cleanPath)).start();
				}
			}
		}
	}

	private List<Image> getImages() {
		String currentPathString = config.imagePath();

		if (currentPathString == null || currentPathString.isEmpty()) {
			return new ArrayList<>();
		}

		// Only reload if the config string changed
		if (!currentPathString.equals(lastLoadedImagePath)) {
			cachedImages.clear();
			String[] paths = currentPathString.split(";");

			for (String path : paths) {
				String cleanPath = path.trim();
				if (cleanPath.isEmpty()) continue;

				try {
					File f = new File(cleanPath);
					if (f.exists()) {
						System.out.println("Loading file: " + cleanPath);
						// Convert file to URL is safer for ImageIcon
						ImageIcon icon = new ImageIcon(f.toURI().toURL());
						cachedImages.add(icon.getImage());
					}
					else {
                        log.warn("Image path not found: {}", cleanPath);
					}
				}
				catch (Exception e) {
                    log.warn("Error loading image: {}", cleanPath, e);
				}
			}
			lastLoadedImagePath = currentPathString;
		}
		return cachedImages;
	}

	/**
	 * Plays a single WAV file with volume and duration control.
	 */
	private void playSingleSound(String path) {
		File soundFile = new File(path);
		if (!soundFile.exists()) {
            log.warn("Sound file not found: {}", path);
			return;
		}

		try (InputStream fileStream = new FileInputStream(soundFile);
			 InputStream bufferedStream = new BufferedInputStream(fileStream)) {
			AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(bufferedStream);

			DataLine.Info info = new DataLine.Info(Clip.class, audioInputStream.getFormat());
			if (!AudioSystem.isLineSupported(info)) {
                log.warn("Audio format not supported: {}", path);
				return;
			}

			Clip clip = (Clip) AudioSystem.getLine(info);
			clip.open(audioInputStream);

			// --- Volume Control ---
			if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
				FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
				int currentVolume = config.audioVolume();

				if (currentVolume <= 0) {
					gainControl.setValue(gainControl.getMinimum());
				} else {
					float dB = (float) (Math.log10(currentVolume / 100.0) * 20.0);
					dB = Math.max(gainControl.getMinimum(), Math.min(gainControl.getMaximum(), dB));
					gainControl.setValue(dB);
				}
			}

			clip.start();

			// --- Duration Control ---
			long userDurationMs = config.displayDuration() * 1000L;
			long clipDurationMs = clip.getMicrosecondLength() / 1000L;

			// If clip length is unknown (0), fall back to user duration
			if (clipDurationMs <= 0) clipDurationMs = userDurationMs;

			// Sleep for whichever is shorter: the file length OR the user setting
			long sleepTime = Math.min(userDurationMs, clipDurationMs);

			Thread.sleep(sleepTime);

			if (clip.isRunning()) {
				clip.stop();
			}
			clip.close();
		}
		catch (Exception e) {
            log.error("Failed to play sound: {}", path, e);
		}
	}


	@Provides
	LootOverlayCustomizerConfig provideConfig(ConfigManager configManager) {
		return configManager.getConfig(LootOverlayCustomizerConfig.class);
	}
}