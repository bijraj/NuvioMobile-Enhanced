package com.nuvio.app.core.ui

import com.nuvio.app.features.player.LinuxFileChooser
import com.nuvio.app.features.player.PortalFileFilter
import com.nuvio.app.features.player.desktop.DesktopHostOs
import com.nuvio.app.features.player.portalParentWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.awt.KeyboardFocusManager
import java.nio.file.Path
import javax.swing.JFileChooser

internal suspend fun pickDesktopFile(
    title: String,
    extensions: List<String>,
    saveAs: String? = null,
): Path? {
    if (DesktopHostOs.current == DesktopHostOs.LINUX && saveAs == null) {
        val parent = withContext(Dispatchers.Swing) { portalParentWindow() }
        val patterns = extensions.flatMap { listOf("*.$it", "*.${it.uppercase()}") }
        val portal = withContext(Dispatchers.IO) {
            runCatching {
                LinuxFileChooser.openFile(title, parent, listOf(PortalFileFilter(title, patterns)))
            }
        }
        // Cancelling the native portal must not open another dialog.
        if (portal.isSuccess) return portal.getOrNull()
    }
    return withContext(Dispatchers.Swing) {
        val owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow as? Frame
        val dialog = FileDialog(owner, title, if (saveAs == null) FileDialog.LOAD else FileDialog.SAVE)
        try {
            if (saveAs != null) dialog.file = saveAs
            dialog.setFilenameFilter { _, file -> file.substringAfterLast('.').lowercase() in extensions }
            dialog.isVisible = true
            dialog.files.firstOrNull()?.toPath()
        } finally {
            dialog.dispose()
        }
    }
}

internal suspend fun pickDesktopDirectory(): Path? = withContext(Dispatchers.Swing) {
    val chooser = JFileChooser().apply {
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        isAcceptAllFileFilterUsed = false
    }
    val owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
    if (chooser.showOpenDialog(owner) == JFileChooser.APPROVE_OPTION) chooser.selectedFile.toPath() else null
}
