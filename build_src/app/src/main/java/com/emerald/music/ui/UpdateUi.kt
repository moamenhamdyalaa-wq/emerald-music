package com.emerald.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emerald.music.update.UpdateManager

/** Small banner that sits above the content when a newer release exists. */
@Composable
fun UpdateBanner(
    state: UpdateManager.State,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val available = state as? UpdateManager.State.Available ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Emerald.copy(alpha = 0.16f))
            .clickable { onUpdate() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.SystemUpdate,
            contentDescription = s("Update now"),
            tint = Emerald,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s("New version available") + " · " + available.release.version,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                s("Update now"),
                color = Emerald,
                style = MaterialTheme.typography.bodySmall
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = s("Later"),
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}

/** Download progress line shown while the APK is fetched. */
@Composable
fun UpdateProgress(state: UpdateManager.State, modifier: Modifier = Modifier) {
    when (state) {
        is UpdateManager.State.Downloading -> Column(
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                s("Downloading…") + " ${state.percent}%",
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { state.percent / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = Emerald,
                trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)
            )
        }

        is UpdateManager.State.ReadyToInstall -> Text(
            s("Install"),
            color = Emerald,
            style = MaterialTheme.typography.bodySmall,
            modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        is UpdateManager.State.Failed -> Text(
            s("Could not check for updates") + ": " + state.message,
            color = Color(0xFFE57373),
            style = MaterialTheme.typography.bodySmall,
            modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        else -> Unit
    }
}
