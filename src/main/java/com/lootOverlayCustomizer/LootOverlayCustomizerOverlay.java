package com.lootOverlayCustomizer;

import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;

import javax.inject.Inject;
import java.awt.*;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class LootOverlayCustomizerOverlay extends Overlay {
    private final Client client;
    private final LootOverlayCustomizerConfig config;
    private List<Image> activeImages;
    private Instant displayTime;

    @Inject
    private LootOverlayCustomizerOverlay(Client client, LootOverlayCustomizerConfig config) {
        this.client = client;
        this.config = config;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ALWAYS_ON_TOP);
        setPriority(OverlayPriority.HIGH);
    }

    public void showLoot(List<Image> images) {
        this.activeImages = images;
        this.displayTime = Instant.now();
    }

    @Override
    public Dimension render(Graphics2D graphics) {
        if (activeImages == null || activeImages.isEmpty() || displayTime == null) {
            return null;
        }

        long durationSeconds = config.displayDuration();
        if (Duration.between(displayTime, Instant.now()).getSeconds() >= durationSeconds) {
            activeImages = null;
            displayTime = null;
            return null;
        }

        Rectangle bounds = graphics.getClipBounds();

        if (bounds == null) {
            bounds = new Rectangle(0, 0, client.getCanvas().getWidth(), client.getCanvas().getHeight());
        }

        for (Image img : activeImages) {
            if (img != null) {
                graphics.drawImage(img, bounds.x, bounds.y, bounds.width, bounds.height, client.getCanvas());
            }
        }

        return new Dimension(bounds.width, bounds.height);
    }
}
