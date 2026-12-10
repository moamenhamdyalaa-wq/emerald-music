package com.emerald.music.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.emerald.music.data.MusicRepository
import com.emerald.music.data.Prefs
import com.emerald.music.playback.AudioFx
import com.emerald.music.playback.PlaybackExtras
import com.emerald.music.playback.PlayerManager
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repo: MusicRepository,
    prefs: Prefs,
    onOpenEqualizer: () -> Unit,
    bottomPadding: PaddingValues
) {
    val dark by prefs.darkTheme.collectAsState()
    val lang by prefs.language.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val updateState by com.emerald.music.update.UpdateManager.state.collectAsState()
    val crossfade by prefs.crossfadeMs.collectAsState()
    val scanning by repo.scanning.collectAsState()
    val lastCount by repo.lastScanCount.collectAsState()
    val songs by repo.songs.collectAsState()
    val sleepEnd by PlaybackExtras.sleepEndsAt.collectAsState()
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 18.dp,
            bottom = bottomPadding.calculateBottomPadding() + 48.dp
        )
    ) {
        item {
            Text(
                s("Settings"),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(16.dp))
        }

        item {
            SettingRow(s("Dark theme"), s("Deep black and charcoal with emerald accents")) {
                Switch(checked = dark, onCheckedChange = { prefs.setDarkTheme(it) })
            }
        }

        item {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Text(
                    s("Language"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to s("System language"), "en" to s("English"), "ar" to s("Arabic")).forEach { pair ->
                        val code = pair.first
                        val selected = lang == code
                        GlassCard(corner = 18.dp, onClick = { prefs.setLanguage(code) }) {
                            Text(
                                if (code == "ar") "العربية" else s(pair.second),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingRow(
                s("Updates"),
                s("Version") + " " + com.emerald.music.BuildConfig.VERSION_NAME
            ) {
                TextButton(onClick = {
                    scope.launch {
                        com.emerald.music.update.UpdateManager.check(com.emerald.music.BuildConfig.VERSION_NAME)
                    }
                }) { Text(s("Check for updates")) }
            }
        }

        item {
            when (val st = updateState) {
                is com.emerald.music.update.UpdateManager.State.Available -> Column(
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    Text(
                        s("New version available") + " · " + st.release.version,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = {
                        scope.launch {
                            val file = com.emerald.music.update.UpdateManager.download(
                                context,
                                st.release
                            )
                            if (file != null) {
                                com.emerald.music.update.UpdateManager.install(context, file)
                            }
                        }
                    }) { Text(s("Update now")) }
                }

                is com.emerald.music.update.UpdateManager.State.UpToDate -> Text(
                    s("You have the latest version"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                else -> UpdateProgress(updateState)
            }
        }

        item {
            SettingRow(s("Library"), songsText(songs.size) + " · " + (if (lastCount >= 0) s("last scan found") + " $lastCount" else s("not scanned yet"))) {
                TextButton(onClick = { scope.launch { repo.scan() } }, enabled = !scanning) {
                    Text(if (scanning) s("Scanning…") else s("Rescan"))
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(s("Crossfade"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    if (crossfade == 0) s("Off") else secondsText(crossfade / 1000),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = crossfade.toFloat(),
                    onValueChange = {
                        prefs.setCrossfade(it.toInt())
                        PlayerManager.setCrossfade(it.toInt())
                    },
                    valueRange = 0f..12000f,
                    steps = 11
                )
            }
        }

        item {
            SettingRow(s("Sound studio"), s("Equalizer presets, bass boost, virtualizer")) {
                TextButton(onClick = onOpenEqualizer) { Text(s("Open")) }
            }
        }

        item {
            SettingRow(
                s("Sleep timer"),
                if (sleepEnd == null) s("Not running") else s("Stops playback automatically")
            ) {
                TextButton(onClick = {
                    if (sleepEnd == null) PlayerManager.startSleepTimer(30) else PlayerManager.cancelSleepTimer()
                }) { Text(if (sleepEnd == null) s("Start 30m") else s("Cancel")) }
            }
        }

        item {
            SettingRow(s("Gapless playback"), s("Enabled automatically for supported formats")) { Text("") }
        }

        item {
            Spacer(Modifier.height(20.dp))
            Text(
                s("Emerald Music") + " " + com.emerald.music.BuildConfig.VERSION_NAME + "\n" + s("Local playback only. No account, no tracking, nothing leaves your phone."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    bottomPadding: PaddingValues
) {
    val enabled by AudioFx.enabled.collectAsState()
    val available by AudioFx.available.collectAsState()
    val bands by AudioFx.bandLevels.collectAsState()
    val labels by AudioFx.bandLabels.collectAsState()
    val presets by AudioFx.presets.collectAsState()
    val presetName by AudioFx.presetName.collectAsState()
    val bass by AudioFx.bassStrength.collectAsState()
    val virtualizer by AudioFx.virtualizerStrength.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = bottomPadding.calculateBottomPadding() + 48.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = s("Back"), tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(s("Sound studio"), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        }

        if (!available) {
            Spacer(Modifier.height(16.dp))
            Text(
                s("Audio effects become available once playback starts on this device."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(s("Equalizer"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(if (enabled) s("On") else s("Off"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = enabled, onCheckedChange = { AudioFx.setEnabled(it) })
        }

        if (presets.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { preset ->
                    val selected = preset == presetName
                    GlassCard(corner = 18.dp, onClick = { AudioFx.setPreset(preset) }) {
                        Text(
                            preset,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        bands.forEachIndexed { index, level ->
            Column {
                Row {
                    Text(
                        labels.getOrNull(index) ?: "Band ${index + 1}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${level.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = level,
                    onValueChange = { AudioFx.setBand(index, it) },
                    valueRange = -100f..100f
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(s("Bass boost"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Slider(
            value = bass,
            onValueChange = { AudioFx.setBass(it) },
            valueRange = 0f..100f
        )
        Text(s("Virtualizer"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Slider(
            value = virtualizer,
            onValueChange = { AudioFx.setVirtualizer(it) },
            valueRange = 0f..100f
        )
        Spacer(Modifier.height(30.dp))
    }
}
