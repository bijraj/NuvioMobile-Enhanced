package com.nuvio.app.features.details

import com.nuvio.app.core.ui.heroBackgroundScrollScale
import com.nuvio.app.core.ui.heroDesktopBackgroundScrollTranslationY
import com.nuvio.app.core.ui.heroScrollFade
import kotlin.test.Test
import kotlin.test.assertEquals

class DetailScrolledBackgroundTest {

    @Test
    fun `cinematic artwork stays visible before scrolling or measuring the hero`() {
        assertEquals(0f, heroScrollFade(offsetPx = 0f, heroHeightPx = 660f))
        assertEquals(0f, heroScrollFade(offsetPx = -40f, heroHeightPx = 660f))
        assertEquals(0f, heroScrollFade(offsetPx = 200f, heroHeightPx = 0f))
    }

    @Test
    fun `cinematic fade accelerates toward the bottom of the hero`() {
        assertEquals(0.25f, heroScrollFade(offsetPx = 330f, heroHeightPx = 660f))
        assertEquals(1f, heroScrollFade(offsetPx = 660f, heroHeightPx = 660f))
        assertEquals(1f, heroScrollFade(offsetPx = 900f, heroHeightPx = 660f))
    }

    @Test
    fun `desktop background follows only part of the scroll distance`() {
        assertEquals(0f, heroDesktopBackgroundScrollTranslationY(0f))
        assertEquals(38f, heroDesktopBackgroundScrollTranslationY(100f), 0.001f)
    }

    @Test
    fun `artwork zoom is capped during overscroll in either direction`() {
        assertEquals(1f, heroBackgroundScrollScale(0f))
        assertEquals(1.1f, heroBackgroundScrollScale(-50f), 0.001f)
        assertEquals(1.3f, heroBackgroundScrollScale(-500f))
        assertEquals(1.3f, heroBackgroundScrollScale(3600f))
    }
}
