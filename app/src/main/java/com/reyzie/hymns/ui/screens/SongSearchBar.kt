package com.reyzie.hymns.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reyzie.hymns.ui.christmas.lists.CHRISTMAS_FIELD_CORNER_DP
import com.reyzie.hymns.ui.christmas.lists.ChristmasFieldShape
import com.reyzie.hymns.ui.christmas.lists.christmasGlass
import com.reyzie.hymns.ui.christmas.lists.isChristmasLook
import com.reyzie.hymns.ui.voice.VoiceSearchButton
import com.reyzie.hymns.utils.HapticFeedbackManager

/** Placeholder for the hymn and keerthane search bars. */
internal const val SONG_SEARCH_PLACEHOLDER = "Number, title, meter or lyrics"

/**
 * The rounded search bar above a hymn or keerthane list: clear button, then the voice search mic
 * (spoken words go to [onQueryChange] live, the same as typing).
 */
@Composable
internal fun SongSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val christmasLook = isChristmasLook()
    val iconTint = MaterialTheme.colorScheme.primary
    Surface(
        color = if (christmasLook) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (christmasLook) Modifier.christmasGlass(ChristmasFieldShape, CHRISTMAS_FIELD_CORNER_DP, high = true) else Modifier),
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(SONG_SEARCH_PLACEHOLDER, style = MaterialTheme.typography.bodyMedium, maxLines = 1) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = iconTint) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            HapticFeedbackManager.smoothClick(context)
                            onClear()
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = iconTint)
                        }
                    }
                    VoiceSearchButton(onText = onQueryChange, tint = iconTint)
                }
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            singleLine = true,
            maxLines = 1,
            textStyle = MaterialTheme.typography.bodyLarge,
        )
    }
}
