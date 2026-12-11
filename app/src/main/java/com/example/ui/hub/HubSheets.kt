package com.example.ui.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.HandSide
import com.example.model.PipAspectPreset
import com.example.model.PipSizePreset
import com.example.model.PipState
import com.example.model.ThumbArcState
import com.example.ui.theme.AmberOnPrimary
import com.example.ui.theme.CharcoalContainer
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalHigh
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaWhite
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.GoldTelemetry
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TungstenMuted
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStreamUrlSheet(
    onDismiss: () -> Unit,
    onSubmitUrl: (url: String, title: String) -> String?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = CinemaWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(HairlineBorder),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Add Network Stream URL",
                style = MaterialTheme.typography.headlineSmall,
                color = CinemaWhite,
            )
            Text(
                text = "Supports direct MP4, WebM, and adaptive HLS (.m3u8) video links.",
                style = MaterialTheme.typography.bodySmall,
                color = TungstenMuted,
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = {
                    urlInput = it
                    validationError = null
                },
                label = { Text("Stream URL (https://...)") },
                placeholder = { Text("https://example.com/stream.m3u8") },
                singleLine = true,
                isError = validationError != null,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            clipboard.getText()?.text?.let { pasted ->
                                urlInput = pasted.trim()
                                validationError = null
                            }
                        },
                        modifier = Modifier.testTag("paste_url_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste URL from clipboard",
                            tint = CinemaAmber,
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaAmber,
                    unfocusedBorderColor = HairlineBorder,
                    focusedLabelColor = CinemaAmber,
                    unfocusedLabelColor = TungstenMuted,
                    cursorColor = CinemaAmber,
                    focusedTextColor = CinemaWhite,
                    unfocusedTextColor = CinemaWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_url_input"),
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonError,
                )
            }

            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                label = { Text("Custom Title (Optional)") },
                placeholder = { Text("e.g., Sunset Drone Footage") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaAmber,
                    unfocusedBorderColor = HairlineBorder,
                    focusedLabelColor = CinemaAmber,
                    unfocusedLabelColor = TungstenMuted,
                    cursorColor = CinemaAmber,
                    focusedTextColor = CinemaWhite,
                    unfocusedTextColor = CinemaWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_title_input"),
            )

            // Quick-fill test stream pill for effortless testing
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CharcoalContainer)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                    .clickable {
                        urlInput = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
                        titleInput = "Sintel (Open Movie)"
                        validationError = null
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("fill_sample_stream_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "TRY SAMPLE:",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaAmber,
                )
                Text(
                    text = "Sintel HD MP4 Stream",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaWhite,
                )
            }

            Button(
                onClick = {
                    val err = onSubmitUrl(urlInput, titleInput)
                    if (err != null) {
                        validationError = err
                    } else {
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaAmber,
                    contentColor = AmberOnPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_stream_url_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play & Save Stream", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErgonomicsPipSettingsSheet(
    thumbArcState: ThumbArcState,
    pipState: PipState,
    onDismiss: () -> Unit,
    onSelectHandSide: (HandSide) -> Unit,
    onThumbBiasChange: (Float, Boolean) -> Unit,
    onSelectPipSizePreset: (PipSizePreset) -> Unit,
    onPipWidthChange: (Float, Boolean) -> Unit,
    onSelectPipAspect: (PipAspectPreset) -> Unit,
    onToggleAutoSystemPip: (Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = CinemaWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(HairlineBorder),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Single-Hand & PiP Ergonomics",
                style = MaterialTheme.typography.headlineSmall,
                color = CinemaWhite,
            )

            // 1. Handedness Toggle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FLOATING THUMB-ARC EDGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TungstenMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HandSide.entries.forEach { side ->
                        val selected = thumbArcState.handSide == side
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) CinemaAmber else CharcoalContainer)
                                .border(
                                    1.dp,
                                    if (selected) GoldTelemetry else HairlineBorder,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectHandSide(side) }
                                .testTag("settings_hand_${side.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${side.label}-Handed",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) AmberOnPrimary else CinemaWhite,
                            )
                        }
                    }
                }
            }

            // 2. Thumb Vertical Reach Height
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "THUMB-ARC VERTICAL HEIGHT",
                        style = MaterialTheme.typography.labelSmall,
                        color = TungstenMuted,
                    )
                    Text(
                        text = "${(thumbArcState.verticalBias * 100).toInt()}%",
                        style = MonoTelemetryStyle,
                        color = GoldTelemetry,
                    )
                }
                Slider(
                    value = thumbArcState.verticalBias,
                    onValueChange = { onThumbBiasChange(it, false) },
                    onValueChangeFinished = { onThumbBiasChange(thumbArcState.verticalBias, true) },
                    valueRange = 0.22f..0.82f,
                    colors = SliderDefaults.colors(
                        thumbColor = CinemaAmber,
                        activeTrackColor = CinemaAmber,
                        inactiveTrackColor = CharcoalHigh,
                    ),
                    modifier = Modifier.testTag("settings_thumb_bias_slider"),
                )
            }

            // 3. Default In-App PiP Size
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "IN-APP PIP WINDOW SIZE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TungstenMuted,
                    )
                    Text(
                        text = "${pipState.inAppWidthDp.toInt()} dp",
                        style = MonoTelemetryStyle,
                        color = GoldTelemetry,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PipSizePreset.entries.forEach { preset ->
                        val active = abs(pipState.inAppWidthDp - preset.widthDp) < 16f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) CinemaAmber else CharcoalElevated)
                                .clickable { onSelectPipSizePreset(preset) }
                                .testTag("settings_pip_size_${preset.shortLabel}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${preset.shortLabel} · ${preset.displayLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AmberOnPrimary else CinemaWhite,
                            )
                        }
                    }
                }

                Slider(
                    value = pipState.inAppWidthDp,
                    onValueChange = { onPipWidthChange(it, false) },
                    onValueChangeFinished = { onPipWidthChange(pipState.inAppWidthDp, true) },
                    valueRange = PipState.MIN_PIP_WIDTH_DP..PipState.MAX_PIP_WIDTH_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = CinemaAmber,
                        activeTrackColor = CinemaAmber,
                        inactiveTrackColor = CharcoalHigh,
                    ),
                    modifier = Modifier.testTag("settings_pip_width_slider"),
                )
            }

            // 4. PiP Aspect Ratio (Applies to In-App & Android System PiP)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PIP ASPECT RATIO (IN-APP & SYSTEM)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TungstenMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PipAspectPreset.entries.forEach { aspect ->
                        val active = pipState.aspectPreset == aspect
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) CinemaAmber else CharcoalElevated)
                                .clickable { onSelectPipAspect(aspect) }
                                .testTag("settings_pip_aspect_${aspect.label}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = aspect.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AmberOnPrimary else CinemaWhite,
                            )
                        }
                    }
                }
            }

            // 5. Auto-Enter System PiP Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CharcoalContainer)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Enter Android System PiP",
                        style = MaterialTheme.typography.titleSmall,
                        color = CinemaWhite,
                    )
                    Text(
                        text = "Automatically shrink into system PiP when swiping home during playback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TungstenMuted,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = pipState.autoEnterSystemPip,
                    onCheckedChange = onToggleAutoSystemPip,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmberOnPrimary,
                        checkedTrackColor = CinemaAmber,
                        uncheckedTrackColor = CharcoalHigh,
                    ),
                    modifier = Modifier.testTag("settings_auto_pip_switch"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
