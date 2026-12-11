package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.HandSide
import com.example.model.PipAspectPreset
import com.example.model.PipSizePreset
import com.example.model.PipState
import com.example.model.UserPreferencesData
import com.example.model.VideoItem
import com.example.model.VideoSourceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.kinoDataStore: DataStore<Preferences> by preferencesDataStore(name = "kinoarc_prefs")

class KinoPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAND_SIDE = stringPreferencesKey("hand_side")
        val THUMB_VERTICAL_BIAS = floatPreferencesKey("thumb_vertical_bias")
        val PIP_WIDTH_DP = floatPreferencesKey("pip_width_dp")
        val PIP_ASPECT_PRESET = stringPreferencesKey("pip_aspect_preset")
        val AUTO_ENTER_SYSTEM_PIP = booleanPreferencesKey("auto_enter_system_pip")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val SAVED_VIDEOS_JSON = stringPreferencesKey("saved_videos_json")
    }

    val preferencesFlow: Flow<UserPreferencesData> = context.kinoDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val handSide = runCatching {
                HandSide.valueOf(prefs[Keys.HAND_SIDE] ?: HandSide.RIGHT.name)
            }.getOrDefault(HandSide.RIGHT)

            val aspectPreset = runCatching {
                PipAspectPreset.valueOf(prefs[Keys.PIP_ASPECT_PRESET] ?: PipAspectPreset.WIDE_16_9.name)
            }.getOrDefault(PipAspectPreset.WIDE_16_9)

            val pipWidth = (prefs[Keys.PIP_WIDTH_DP] ?: PipSizePreset.MEDIUM.widthDp)
                .coerceIn(PipState.MIN_PIP_WIDTH_DP, PipState.MAX_PIP_WIDTH_DP)

            val savedVideos = decodeVideoList(prefs[Keys.SAVED_VIDEOS_JSON])

            UserPreferencesData(
                handSide = handSide,
                thumbVerticalBias = (prefs[Keys.THUMB_VERTICAL_BIAS] ?: 0.58f).coerceIn(0.22f, 0.82f),
                pipWidthDp = pipWidth,
                pipAspectPreset = aspectPreset,
                autoEnterSystemPip = prefs[Keys.AUTO_ENTER_SYSTEM_PIP] ?: true,
                defaultSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.25f, 3.0f),
                savedVideos = savedVideos,
            )
        }

    suspend fun saveHandSide(handSide: HandSide) {
        context.kinoDataStore.edit { it[Keys.HAND_SIDE] = handSide.name }
    }

    suspend fun saveThumbVerticalBias(bias: Float) {
        context.kinoDataStore.edit { it[Keys.THUMB_VERTICAL_BIAS] = bias.coerceIn(0.22f, 0.82f) }
    }

    suspend fun savePipWidthDp(widthDp: Float) {
        context.kinoDataStore.edit {
            it[Keys.PIP_WIDTH_DP] = widthDp.coerceIn(PipState.MIN_PIP_WIDTH_DP, PipState.MAX_PIP_WIDTH_DP)
        }
    }

    suspend fun savePipAspectPreset(preset: PipAspectPreset) {
        context.kinoDataStore.edit { it[Keys.PIP_ASPECT_PRESET] = preset.name }
    }

    suspend fun saveAutoEnterSystemPip(enabled: Boolean) {
        context.kinoDataStore.edit { it[Keys.AUTO_ENTER_SYSTEM_PIP] = enabled }
    }

    suspend fun saveDefaultSpeed(speed: Float) {
        context.kinoDataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.25f, 3.0f) }
    }

    suspend fun saveVideoList(videos: List<VideoItem>) {
        val json = encodeVideoList(videos.take(30))
        context.kinoDataStore.edit { it[Keys.SAVED_VIDEOS_JSON] = json }
    }

    private fun encodeVideoList(videos: List<VideoItem>): String {
        val array = JSONArray()
        videos.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("subtitle", item.subtitle)
                put("uri", item.uri)
                put("sourceType", item.sourceType.name)
                put("durationLabel", item.durationLabel)
                put("resolutionBadge", item.resolutionBadge)
                put("addedAtMillis", item.addedAtMillis)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeVideoList(raw: String?): List<VideoItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri")
                    if (uri.isBlank()) continue
                    val sourceType = runCatching {
                        VideoSourceType.valueOf(obj.optString("sourceType", VideoSourceType.STREAM_URL.name))
                    }.getOrDefault(VideoSourceType.STREAM_URL)
                    add(
                        VideoItem(
                            id = obj.optString("id", "saved_$i"),
                            title = obj.optString("title", "Untitled Video"),
                            subtitle = obj.optString("subtitle", uri),
                            uri = uri,
                            sourceType = sourceType,
                            durationLabel = obj.optString("durationLabel", ""),
                            resolutionBadge = obj.optString("resolutionBadge", sourceType.label),
                            posterResId = null,
                            addedAtMillis = obj.optLong("addedAtMillis", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
