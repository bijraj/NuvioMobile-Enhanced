package com.nuvio.app.features.streams

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class StreamsContextMenuTest {
    private val stream = StreamItem(
        addonName = "Videos",
        addonId = "addon:videos",
        sourceName = "Source A",
        url = "https://example.com/movie.mp4",
    )

    @Test
    fun `pin action targets the selected source even if another source has the same link`() {
        val alternate = stream.copy(sourceName = "Source B")
        val group = AddonStreamGroup(stream.addonName, stream.addonId, listOf(stream, alternate))
        val selectedKey = PinnedStreamSourcesRepository.sourceKeyFor(alternate)

        val split = splitPinnedSources(listOf(group), listOf(selectedKey))

        assertEquals(listOf(alternate), split.pinnedGroups.single().streams)
        assertEquals(listOf(stream), split.remainingGroups.single().streams)
    }

    @Test
    fun `pin action falls back to the addon for an unnamed source`() {
        val unnamed = stream.copy(sourceName = " ")
        assertEquals(unnamed.addonId, PinnedStreamSourcesRepository.sourceKeyFor(unnamed))
    }

    @Test
    fun `repeated links in a section have separate action targets`() {
        val first = streamCardRenderKey("videos", sourceIndex = 0, itemIndex = 0, stream = stream)
        val second = streamCardRenderKey("videos", sourceIndex = 0, itemIndex = 1, stream = stream)
        val otherSource = streamCardRenderKey("videos", sourceIndex = 1, itemIndex = 0, stream = stream)
        assertNotEquals(first, second)
        assertNotEquals(first, otherSource)
    }
}
