package com.nuvio.app.features.player.desktop

import com.nuvio.app.core.storage.DesktopCache
import java.io.File

/** Same rendering order as Enhanced's mobile mpv presets. */
internal object DesktopAnimeShaders {
    private const val CLAMP = "Anime4K_Clamp_Highlights.glsl"
    private const val RESTORE_S = "Anime4K_Restore_CNN_S.glsl"
    private const val RESTORE_M = "Anime4K_Restore_CNN_M.glsl"
    private const val DARKEN = "Anime4K_Darken_HQ.glsl"
    private const val THIN = "Anime4K_Thin_HQ.glsl"
    private const val UPSCALE_S = "Anime4K_Upscale_CNN_x2_S.glsl"
    private const val UPSCALE_M = "Anime4K_Upscale_CNN_x2_M.glsl"
    private const val DOWNSCALE_X2 = "Anime4K_AutoDownscalePre_x2.glsl"
    private const val DOWNSCALE_X4 = "Anime4K_AutoDownscalePre_x4.glsl"
    private const val SHARPEN = "Nuvio_Line_Sharpen.glsl"
    private val presets = mapOf(
        1 to listOf(RESTORE_S, DARKEN, THIN, UPSCALE_S, SHARPEN),
        2 to listOf(CLAMP, RESTORE_M, UPSCALE_M, DOWNSCALE_X2, DOWNSCALE_X4, UPSCALE_S),
        3 to listOf(CLAMP, RESTORE_M, UPSCALE_M, DOWNSCALE_X2, DOWNSCALE_X4, RESTORE_S, UPSCALE_S, SHARPEN),
    )

    private val directory by lazy {
        val resources = presets.values.flatten().distinct().associateWith { name ->
            requireNotNull(DesktopAnimeShaders::class.java.getResource("/anime4k/$name"))
        }
        DesktopCache.installVersionedResources("player/anime4k", resources)
    }

    fun chain(preset: Int): String =
        presets[preset].orEmpty().joinToString(File.pathSeparator) { directory.resolve(it).toString() }
}
