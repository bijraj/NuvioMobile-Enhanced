package com.nuvio.app.features.profiles

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.controller.ControllerFocusEngine
import com.nuvio.app.controller.ControllerFocusZone
import com.nuvio.app.controller.ControllerManager
import com.nuvio.app.controller.RegisterControllerHandler
import com.nuvio.app.controller.controllerFocusable
import com.nuvio.app.core.ui.nuvio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_back
import nuvio.composeapp.generated.resources.compose_profile_add_profile
import nuvio.composeapp.generated.resources.pin_backspace
import nuvio.composeapp.generated.resources.pin_enter_for
import nuvio.composeapp.generated.resources.pin_incorrect
import nuvio.composeapp.generated.resources.pin_locked_try_again
import nuvio.composeapp.generated.resources.profile_label_number
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun SidebarProfileSwitcherStack(
    onProfileSelected: (NuvioProfile) -> Unit,
    onAddProfileRequested: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profileState by ProfileRepository.state.collectAsStateWithLifecycle()
    val activeProfile = profileState.activeProfile
    val profiles = profileState.profiles
    val avatars by AvatarRepository.avatars.collectAsStateWithLifecycle()
    var pinProfile by remember { mutableStateOf<NuvioProfile?>(null) }

    LaunchedEffect(Unit) {
        AvatarRepository.fetchAvatars()
        AvatarRepository.refreshAvatars()
    }

    fun chooseProfile(profile: NuvioProfile) {
        if (profile.profileIndex == activeProfile?.profileIndex) {
            onDismissRequest()
            return
        }
        if (profile.pinEnabled) {
            pinProfile = profile
        } else {
            onProfileSelected(profile)
            onDismissRequest()
        }
    }

    // B closes the PIN step first, then the switcher; without this the app-level back handler
    // would navigate away from the screen underneath the popup.
    RegisterControllerHandler(
        key = "profile_switcher",
        onBack = {
            if (pinProfile != null) {
                pinProfile = null
            } else {
                onDismissRequest()
            }
            true
        },
    )

    // When the popup is opened with the controller/keyboard, move the spatial focus into it so the
    // next A press selects a profile instead of toggling the popup closed again.
    LaunchedEffect(profiles, pinProfile) {
        if (!ControllerManager.isNavigationActive.value) return@LaunchedEffect
        delay(80)
        val targetId = pinProfile?.let { "pin_key_5" }
            ?: profiles.firstOrNull { it.profileIndex == activeProfile?.profileIndex }
                ?.let { "profile_switch_${it.profileIndex}" }
            ?: profiles.firstOrNull()?.let { "profile_switch_${it.profileIndex}" }
            ?: "profile_switch_add"
        ControllerFocusEngine.requestFocus(targetId, triggerScroll = false)
    }

    Box(modifier = modifier) {
        if (pinProfile == null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                profiles.forEach { profile ->
                    SidebarProfileSwitcherRow(
                        profile = profile,
                        avatars = avatars,
                        isActive = profile.profileIndex == activeProfile?.profileIndex,
                        onClick = { chooseProfile(profile) },
                    )
                }

                if (profiles.size < MAX_PROFILES) {
                    SidebarAddProfileRow(
                        onClick = {
                            onDismissRequest()
                            onAddProfileRequested()
                        },
                    )
                }
            }
        } else {
            pinProfile?.let { profile ->
                SidebarCompactPinEntry(
                    profileName = profile.name,
                    onVerified = {
                        onProfileSelected(profile)
                        pinProfile = null
                        onDismissRequest()
                    },
                    onCancel = { pinProfile = null },
                    verifyPin = { pin ->
                        ProfileRepository.verifyPin(profile.profileIndex, pin)
                    },
                )
            }
        }
    }
}

@Composable
private fun SidebarProfileSwitcherRow(
    profile: NuvioProfile,
    avatars: List<AvatarCatalogItem>,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(tokens.shapes.compactCard)
            .background(
                if (isActive) {
                    tokens.colors.overlaySelected
                } else {
                    tokens.colors.surface.copy(alpha = 0f)
                },
            )
            .clickable(onClick = onClick)
            .controllerFocusable(
                id = "profile_switch_${profile.profileIndex}",
                zone = ControllerFocusZone.Overlay,
                groupKey = "profile_switcher",
                selectLabel = profile.name,
                onSelect = onClick,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center,
        ) {
            ActiveProfileMiniAvatar(
                profile = profile,
                avatars = avatars,
                selected = isActive,
                size = 26,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = profile.name.ifBlank {
                stringResource(Res.string.profile_label_number, profile.profileIndex)
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = if (isActive) tokens.colors.textPrimary else tokens.colors.textMuted,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (profile.pinEnabled) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = tokens.colors.textMuted,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun SidebarAddProfileRow(
    onClick: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(tokens.shapes.compactCard)
            .clickable(onClick = onClick)
            .controllerFocusable(
                id = "profile_switch_add",
                zone = ControllerFocusZone.Overlay,
                groupKey = "profile_switcher",
                selectLabel = stringResource(Res.string.compose_profile_add_profile),
                onSelect = onClick,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(tokens.shapes.avatar)
                .background(tokens.colors.surfaceCard),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(Res.string.compose_profile_add_profile),
                tint = tokens.colors.textMuted,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.compose_profile_add_profile),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = tokens.colors.textMuted,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SidebarCompactPinEntry(
    profileName: String,
    onVerified: () -> Unit,
    onCancel: () -> Unit,
    verifyPin: suspend (String) -> PinVerifyResult,
) {
    val tokens = MaterialTheme.nuvio
    var pin by remember(profileName) { mutableStateOf("") }
    var error by remember(profileName) { mutableStateOf<String?>(null) }
    var isVerifying by remember(profileName) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }

    fun submitDigit(digit: String) {
        if (pin.length < 4 && !isVerifying) {
            error = null
            pin += digit
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (pin.length == 4) {
                isVerifying = true
                scope.launch {
                    val result = verifyPin(pin)
                    if (result.unlocked) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onVerified()
                    } else {
                        error = if (result.retryAfterSeconds > 0) {
                            getString(Res.string.pin_locked_try_again, result.retryAfterSeconds)
                        } else {
                            getString(Res.string.pin_incorrect)
                        }
                        pin = ""
                    }
                    isVerifying = false
                }
            }
        }
    }

    fun deleteDigit() {
        if (pin.isNotEmpty() && !isVerifying) {
            pin = pin.dropLast(1)
            error = null
        }
    }

    LaunchedEffect(profileName) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val digit = event.utf16CodePoint.takeIf { it in '0'.code..'9'.code }?.toChar()?.toString()
                when {
                    digit != null -> {
                        submitDigit(digit)
                        true
                    }
                    event.key == Key.Backspace || event.key == Key.Delete -> {
                        deleteDigit()
                        true
                    }
                    event.key == Key.Escape -> {
                        onCancel()
                        true
                    }
                    else -> false
                }
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(tokens.shapes.avatar)
                    .background(tokens.colors.surfaceCard)
                    .clickable(onClick = onCancel)
                    .controllerFocusable(
                        id = "pin_cancel",
                        zone = ControllerFocusZone.Overlay,
                        groupKey = "pin_keypad",
                        selectLabel = stringResource(Res.string.action_back),
                        onSelect = onCancel,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    tint = tokens.colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = stringResource(Res.string.pin_enter_for, profileName),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { index ->
                val filled = index < pin.length
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(tokens.shapes.avatar)
                        .then(
                            if (filled) {
                                Modifier.background(tokens.colors.accent)
                            } else {
                                Modifier.border(tokens.borders.thin, tokens.colors.borderDefault, tokens.shapes.avatar)
                            },
                        ),
                )
            }
        }

        AnimatedVisibility(
            visible = error != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Text(
                text = error.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.colors.danger,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        SidebarCompactPinKeypad(
            onDigit = ::submitDigit,
            onBackspace = ::deleteDigit,
        )
    }
}

@Composable
private fun SidebarCompactPinKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "⌫"),
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(modifier = Modifier.size(30.dp))
                        "⌫" -> {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(tokens.shapes.avatar)
                                    .background(tokens.colors.surface)
                                    .clickable(onClick = onBackspace)
                                    .controllerFocusable(
                                        id = "pin_key_backspace",
                                        zone = ControllerFocusZone.Overlay,
                                        groupKey = "pin_keypad",
                                        selectLabel = stringResource(Res.string.pin_backspace),
                                        onSelect = onBackspace,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = stringResource(Res.string.pin_backspace),
                                    tint = tokens.colors.textPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(tokens.shapes.avatar)
                                    .background(tokens.colors.surface)
                                    .clickable { onDigit(key) }
                                    .controllerFocusable(
                                        id = "pin_key_$key",
                                        zone = ControllerFocusZone.Overlay,
                                        groupKey = "pin_keypad",
                                        selectLabel = key,
                                        onSelect = { onDigit(key) },
                                        onSecondaryAction = { onBackspace() },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.colors.textPrimary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
