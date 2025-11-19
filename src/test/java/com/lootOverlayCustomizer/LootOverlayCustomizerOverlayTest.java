package com.lootOverlayCustomizer;

import net.runelite.api.Client;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LootOverlayCustomizerOverlayTest
{
    @Mock
    private Client client;

    @Mock
    private LootOverlayCustomizerConfig config;

    @Mock
    private Graphics2D graphics;

    @Mock
    private Canvas canvas;

    @InjectMocks
    private LootOverlayCustomizerOverlay overlay;

    @BeforeEach
    void setUp()
    {
        // Allow the overlay to access the canvas (required for scaling logic)
        lenient().when(client.getCanvas()).thenReturn(canvas);
    }

    @Test
    void testRenderInactive()
    {
        // We haven't called showLoot, so render should return null
        Dimension result = overlay.render(graphics);
        assertNull(result);
    }

    @Test
    void testRenderActiveWithClipBounds()
    {
        // 1. Setup
        when(config.displayDuration()).thenReturn(5);

        // Create a dummy image
        Image dummyImg = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        List<Image> images = Collections.singletonList(dummyImg);

        // 2. Activate
        overlay.showLoot(images);

        // 3. Define the visible window area (simulating what Java passes us)
        Rectangle visibleArea = new Rectangle(0, 0, 1920, 1080);
        when(graphics.getClipBounds()).thenReturn(visibleArea);

        // 4. Render
        Dimension result = overlay.render(graphics);

        // 5. Verify
        assertNotNull(result);

        // Verify it drew using the EXACT bounds from the clip (fixing the scaling issue)
        verify(graphics).drawImage(eq(dummyImg), eq(0), eq(0), eq(1920), eq(1080), any());
    }

    @Test
    void testRenderExpired() throws InterruptedException
    {
        // 1. Setup Config with 0 duration
        when(config.displayDuration()).thenReturn(0);

        // 2. Activate
        Image dummyImg = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        overlay.showLoot(Collections.singletonList(dummyImg));

        // Sleep tiny amount to ensure time passes
        Thread.sleep(10);

        // 3. Render
        Dimension result = overlay.render(graphics);

        // 4. Verify it stopped
        assertNull(result, "Render should return null when duration has expired");
    }
}