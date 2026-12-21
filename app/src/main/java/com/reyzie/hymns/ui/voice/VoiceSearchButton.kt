package com.reyzie.hymns.ui.voice

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.reyzie.hymns.ui.christmas.chrome.FestiveAlertDialog
import com.reyzie.hymns.utils.HapticFeedbackManager

private const val PREFS_NAME = "settings_prefs"
private const val LANGUAGE_PREF_KEY = "voice_search_language"
private const val PULSE_SCALE = 1.18f
private const val PULSE_DURATION_MS = 650
private val ListeningRed = Color(0xFFE53935)

/**
 * A mic for a search bar, with a small chip that switches the spoken language (ಕ / EN).
 * Words are handed to [onText] live while they are spoken, so results filter as the person
 * talks. Meant for a TextField's `trailingIcon`.
 *
 * @param onText Receives the search text: `""` when listening starts (to clear the field), then
 *   the words heard so far each time they change. Set the search query from it.
 * @param tint Colour of the chip and the idle mic; use the search bar's icon colour
 *   (usually `MaterialTheme.colorScheme.primary`). The mic turns red while listening.
 */
@Composable
fun VoiceSearchButton(
    onText: (String) -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val controller = remember { VoiceSearchController(context) }
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var language by remember {
        mutableStateOf(VoiceSearchLanguage.fromStorage(prefs.getString(LANGUAGE_PREF_KEY, null)))
    }
    var showSettingsPrompt by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val beginListening = {
        onText("")
        keyboard?.hide()
        focusManager.clearFocus()
        HapticFeedbackManager.lightClick(context)
        controller.start(language, onText)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        when {
            granted -> beginListening()
            isPermanentlyDenied(context) -> showSettingsPrompt = true
        }
    }

    StopWhenLeaving(controller)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        LanguageChip(language = language, tint = tint) {
            controller.stop()
            val next = language.next
            language = next
            prefs.edit { putString(LANGUAGE_PREF_KEY, next.storageValue) }
            HapticFeedbackManager.selection(context)
        }
        MicButton(isListening = controller.isListening, language = language, tint = tint) {
            when {
                controller.isListening -> {
                    controller.stop()
                    HapticFeedbackManager.selection(context)
                }
                hasMicPermission(context) -> beginListening()
                else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    VoiceSearchDialogs(
        state = controller.state,
        showSettingsPrompt = showSettingsPrompt,
        onDismiss = {
            showSettingsPrompt = false
            controller.acknowledgeProblem()
        },
        onOpenSettings = {
            showSettingsPrompt = false
            controller.acknowledgeProblem()
            openAppSettings(context)
        },
    )
}

/** Stops listening when the screen is paused and frees the recognizer when it goes away. */
@Composable
private fun StopWhenLeaving(controller: VoiceSearchController) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) controller.stop()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.release()
        }
    }
}

@Composable
private fun LanguageChip(language: VoiceSearchLanguage, tint: Color, onClick: () -> Unit) {
    val description = "Voice search language: ${language.displayName}. Tap to switch to ${language.next.displayName}"
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(
            text = language.shortLabel,
            color = tint,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .defaultMinSize(minWidth = 28.dp)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MicButton(
    isListening: Boolean,
    language: VoiceSearchLanguage,
    tint: Color,
    onClick: () -> Unit,
) {
    val pulse = rememberInfiniteTransition(label = "voicePulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = PULSE_SCALE,
        animationSpec = infiniteRepeatable(tween(PULSE_DURATION_MS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "voicePulseScale",
    )
    IconButton(onClick = onClick) {
        Icon(
            imageVector = if (isListening) Icons.Filled.Mic else Icons.Outlined.Mic,
            contentDescription = if (isListening) "Stop voice search" else "Search by voice in ${language.displayName}",
            tint = if (isListening) ListeningRed else tint,
            modifier = Modifier.scale(if (isListening) pulseScale else 1f),
        )
    }
}

@Composable
private fun VoiceSearchDialogs(
    state: VoiceSearchState,
    showSettingsPrompt: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (showSettingsPrompt || state == VoiceSearchState.PermissionDenied) {
        FestiveAlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Allow voice search") },
            text = { Text("Turn on Microphone for CSI Hymns in Settings to search by voice.") },
            confirmButton = { TextButton(onClick = onOpenSettings) { Text("Open Settings") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } },
        )
    } else if (state is VoiceSearchState.Unavailable) {
        FestiveAlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Voice search") },
            text = { Text(state.message) },
            confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        )
    }
}

private fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

/** After a refusal, Android only stops offering the rationale once the person chose "Don't ask again". */
private fun isPermanentlyDenied(context: Context): Boolean {
    val activity = context.findActivity() ?: return false
    return !activity.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.e("VoiceSearch", "Could not open app settings", e)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
