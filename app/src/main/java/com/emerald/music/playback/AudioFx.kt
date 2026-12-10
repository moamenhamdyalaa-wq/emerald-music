package com.emerald.music.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AudioFx {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var appContext: Context? = null
    private var sessionId: Int = -1

    val enabled = MutableStateFlow(false)
    val presetName = MutableStateFlow("Flat")
    val bandLevels = MutableStateFlow<List<Float>>(List(5) { 0f })
    val bandLabels = MutableStateFlow<List<String>>(emptyList())
    val bassStrength = MutableStateFlow(0f)
    val virtualizerStrength = MutableStateFlow(0f)
    val available = MutableStateFlow(false)
    val presets = MutableStateFlow<List<String>>(emptyList())

    fun attach(context: Context, audioSessionId: Int) {
        appContext = context.applicationContext
        if (audioSessionId == sessionId && equalizer != null) return
        release()
        sessionId = audioSessionId
        if (audioSessionId <= 0) {
            available.value = false
            return
        }
        try {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            val range = eq.bandLevelRange
            val count = eq.numberOfBands.toInt()
            val labels = (0 until count).map { index ->
                val hz = eq.getCenterFreq(index.toShort()) / 1000
                if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"
            }
            bandLabels.value = labels
            val presetNames = (0 until eq.numberOfPresets.toInt()).map {
                runCatching { eq.getPresetName(it.toShort()) }.getOrDefault("Preset $it")
            }
            presets.value = presetNames
            bandLevels.value = (0 until count).map { index ->
                normalise(eq.getBandLevel(index.toShort()), range[0], range[1])
            }
            bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
            available.value = true
            restore(context)
            applyAll()
        } catch (t: Throwable) {
            available.value = false
        }
    }

    private fun normalise(level: Short, min: Short, max: Short): Float {
        if (max <= min) return 0f
        return ((level - min).toFloat() / (max - min).toFloat()) * 200f - 100f
    }

    private fun denormalise(value: Float, min: Short, max: Short): Short =
        (min + ((value + 100f) / 200f) * (max - min)).toInt().toShort()

    fun setEnabled(value: Boolean) {
        enabled.value = value
        applyAll()
        persist()
    }

    fun setPreset(name: String) {
        val eq = equalizer ?: return
        presetName.value = name
        val index = presets.value.indexOf(name)
        if (index >= 0) {
            runCatching { eq.usePreset(index.toShort()) }
            val range = eq.bandLevelRange
            bandLevels.value = (0 until eq.numberOfBands.toInt()).map { band ->
                normalise(eq.getBandLevel(band.toShort()), range[0], range[1])
            }
        }
        applyAll()
        persist()
    }

    fun setBand(index: Int, level: Float) {
        val eq = equalizer ?: return
        val levels = bandLevels.value.toMutableList()
        if (index !in levels.indices) return
        levels[index] = level
        bandLevels.value = levels
        val range = eq.bandLevelRange
        runCatching { eq.setBandLevel(index.toShort(), denormalise(level, range[0], range[1])) }
        presetName.value = "Custom"
        persist()
    }

    fun setBass(strength: Float) {
        bassStrength.value = strength
        applyAll()
        persist()
    }

    fun setVirtualizer(strength: Float) {
        virtualizerStrength.value = strength
        applyAll()
        persist()
    }

    private fun applyAll() {
        val on = enabled.value
        equalizer?.let { eq ->
            runCatching { eq.enabled = on }
            if (on) {
                val range = eq.bandLevelRange
                bandLevels.value.forEachIndexed { index, level ->
                    runCatching { eq.setBandLevel(index.toShort(), denormalise(level, range[0], range[1])) }
                }
            }
        }
        bassBoost?.let { bass ->
            runCatching {
                bass.enabled = on && bassStrength.value > 0f
                bass.setStrength((bassStrength.value / 100f * 1000f).toInt().toShort())
            }
        }
        virtualizer?.let { virt ->
            runCatching {
                virt.enabled = on && virtualizerStrength.value > 0f
                virt.setStrength((virtualizerStrength.value / 100f * 1000f).toInt().toShort())
            }
        }
    }

    private fun persist() {
        val context = appContext ?: return
        context.getSharedPreferences("emerald_audiofx", Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", enabled.value)
            .putString("preset", presetName.value)
            .putString("bands", bandLevels.value.joinToString(","))
            .putFloat("bass", bassStrength.value)
            .putFloat("virtualizer", virtualizerStrength.value)
            .apply()
    }

    private fun restore(context: Context) {
        val sp = context.getSharedPreferences("emerald_audiofx", Context.MODE_PRIVATE)
        enabled.value = sp.getBoolean("enabled", false)
        presetName.value = sp.getString("preset", "Flat") ?: "Flat"
        bassStrength.value = sp.getFloat("bass", 0f)
        virtualizerStrength.value = sp.getFloat("virtualizer", 0f)
        val bands = sp.getString("bands", "") ?: ""
        if (bands.isNotBlank()) {
            val parsed = bands.split(",").mapNotNull { it.toFloatOrNull() }
            if (parsed.isNotEmpty() && parsed.size == bandLevels.value.size) {
                bandLevels.value = parsed
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        sessionId = -1
    }
}
