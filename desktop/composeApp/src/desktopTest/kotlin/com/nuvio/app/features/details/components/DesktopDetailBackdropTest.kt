package com.nuvio.app.features.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.features.details.MetaDetails
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopDetailBackdropTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun cinematicArtworkTracksScrollAtDesktopWidth() = checkBackdrop(1000)

    @Test
    fun cinematicArtworkTracksScrollAtCompactWidth() = checkBackdrop(860)

    @Test
    fun compactTitleHasContrastWithoutDrawingAnotherBackdrop() {
        compose.setContent {
            NuvioTheme {
                Box(Modifier.size(860.dp, 700.dp).background(Color.White).testTag("scene")) {
                    DetailHero(
                        meta = MetaDetails("id", "movie", "Title", background = "image"),
                        isTablet = true,
                        viewportHeight = 700.dp,
                        cinematicBackground = true,
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Title").assertDoesNotExist()
        compose.onNodeWithText("Title").assertExists()
        val frame = compose.onNodeWithTag("scene").captureToImage().toPixelMap()
        assertEquals(Color.White, frame[100, 160])
        assertTrue(frame[100, 440].red < 0.65f)
        assertEquals(Color.White, frame[100, 680])
    }

    private fun checkBackdrop(width: Int) {
        val file = folder.newFile("backdrop.png")
        val image = BufferedImage(160, 90, BufferedImage.TYPE_INT_RGB)
        for (x in 0 until image.width) for (y in 0 until image.height) {
            image.setRGB(x, y, if (y < 42) 0x226BC2 else 0xC63B30)
        }
        ImageIO.write(image, "png", file)
        val meta = MetaDetails("id", "movie", "Title", background = file.absolutePath)
        val height = 500.dp
        val list = LazyListState()
        var tint: Color? = null
        compose.setContent {
            NuvioTheme {
                Box(Modifier.size(width.dp, 700.dp).testTag("scene")) {
                    DesktopDetailBackdrop(
                        meta = meta,
                        viewportHeight = 700.dp,
                        heroTrailerSourceUrl = null,
                        heroTrailerSourceAudioUrl = null,
                        heroTrailerReady = false,
                        heroTrailerPlayWhenReady = false,
                        heroTrailerMuted = true,
                        cinematic = true,
                        heroHeightPx = with(LocalDensity.current) { height.roundToPx() },
                        listState = list,
                        stretchPx = { 0f },
                        onBackdropLoaded = {},
                        onCinematicColor = { tint = it },
                        onHeroTrailerReady = {},
                        onHeroTrailerEnded = {},
                        onHeroTrailerError = {},
                    )
                    LazyColumn(state = list) {
                        item { Spacer(Modifier.size(width.dp, height)) }
                        item { Spacer(Modifier.size(width.dp, 800.dp)) }
                    }
                }
            }
        }

        fun pixels() = compose.onNodeWithTag("scene").captureToImage().toPixelMap()
        compose.waitUntil(5_000) { tint != null && pixels()[width / 2, 695].red > 0.2f }
        val sampleX = width - 100
        val initial = pixels()
        assertTrue(initial[sampleX, 215].blue > initial[sampleX, 215].red)
        assertTrue(initial[sampleX, 385].red > initial[sampleX, 385].blue)

        compose.runOnIdle { list.requestScrollToItem(0, 150) }
        val shifted = pixels()
        assertTrue(shifted[sampleX, 300].red > initial[sampleX, 300].red)

        compose.runOnIdle { list.requestScrollToItem(1) }
        val blurred = pixels()
        assertTrue(blurred[sampleX, 215] != initial[sampleX, 215])
        assertTrue(blurred[width / 2, 695].red > 0.2f)

        compose.runOnIdle { list.requestScrollToItem(0) }
        val restored = pixels()
        for (y in listOf(215, 385, 526)) {
            assertEquals(initial[sampleX, y].red, restored[sampleX, y].red, 0.02f)
            assertEquals(initial[sampleX, y].blue, restored[sampleX, y].blue, 0.02f)
        }
    }
}
