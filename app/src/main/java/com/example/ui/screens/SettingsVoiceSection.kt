package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.compat.DeviceCompatHelper
import com.example.data.model.AppSettings
import com.example.data.model.BriefingSection
import com.example.data.model.VoiceInfo
import com.example.ui.components.InfoBadge
import com.example.ui.components.SoftCard
import kotlin.math.roundToInt

/**
 * Modular voice configuration section displaying ONLY actual installed TTS voices on the device,
 * with per-voice live preview, optional per-section voice override, rate/pitch/volume sliders,
 * and direct Vietnamese voice pack installation guidance.
 */
@Composable
fun VoiceSettingsSection(
    settings: AppSettings,
    voices: List<VoiceInfo>,
    hasVietnameseVoice: Boolean,
    activeEnginePackage: String,
    ttsStatusMessage: String,
    onRefreshVoices: () -> Unit,
    onSelectGlobalVoice: (String) -> Unit,
    onSelectSectionVoice: (BriefingSection, String) -> Unit,
    onPreviewVoice: (String) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val context = LocalContext.current
    var showPerSectionVoices by remember { mutableStateOf(false) }

    SoftCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Giọng đọc tiếng Việt trên máy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (activeEnginePackage.isNotBlank()) {
                                "Bộ TTS: $activeEnginePackage"
                            } else "Chưa xác định bộ TTS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onRefreshVoices,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Quét lại giọng", modifier = Modifier.size(18.dp))
                }
            }

            if (ttsStatusMessage.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasVietnameseVoice) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ttsStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasVietnameseVoice) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Missing Vietnamese voice guide
            if (!hasVietnameseVoice || voices.isEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Hướng dẫn cài thêm giọng đọc tiếng Việt:\n" +
                        "1. Mở Cài đặt giọng nói (TTS) trên điện thoại.\n" +
                        "2. Chọn Google Chuyển văn bản sang giọng nói (Speech Services).\n" +
                        "3. Nhấn Cài đặt dữ liệu giọng nói → chọn Tiếng Việt (Việt Nam) để tải các giọng có sẵn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { DeviceCompatHelper.openInstallTtsData(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tải giọng VN")
                }
                OutlinedButton(
                    onClick = { DeviceCompatHelper.openTtsSettings(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cài đặt TTS")
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))

            // System default voice option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectGlobalVoice("") }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = settings.voiceNameGlobal.isBlank(),
                    onClick = { onSelectGlobalVoice("") }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Giọng tiếng Việt mặc định của máy",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tự chọn giọng cục bộ tốt nhất đang có",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { onPreviewVoice("") },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Nghe thử giọng mặc định", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Thử")
                }
            }

            // Actual device voices list
            voices.forEach { voice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectGlobalVoice(voice.name) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.voiceNameGlobal == voice.name,
                        onClick = { onSelectGlobalVoice(voice.name) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = voice.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(2.dp))
                        InfoBadge(
                            text = "${voice.genderHint} • ${voice.localeTag}",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { onPreviewVoice(voice.name) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Nghe thử ${voice.displayName}", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Thử")
                    }
                }
            }

            // Optional per-section voice selector if device has multiple voices
            if (voices.size >= 2) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPerSectionVoices = !showPerSectionVoices }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chọn giọng riêng cho từng nội dung",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showPerSectionVoices) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                AnimatedVisibility(visible = showPerSectionVoices) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BriefingSection.entries.forEach { section ->
                            SectionVoicePickerRow(
                                label = settings.sectionDisplayLabel(section),
                                selectedVoiceName = settings.voiceNameBySection[section].orEmpty(),
                                voices = voices,
                                onSelect = { onSelectSectionVoice(section, it) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            // Rate, Pitch, Volume Sliders
            Text(
                text = "Tốc độ đọc: ${formatRate(settings.speechRate)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = settings.speechRate,
                onValueChange = onRateChange,
                valueRange = 0.6f..1.6f,
                steps = 9
            )

            Text(
                text = "Cao độ giọng nói: ${formatRate(settings.speechPitch)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = settings.speechPitch,
                onValueChange = onPitchChange,
                valueRange = 0.6f..1.5f,
                steps = 8
            )

            Text(
                text = "Âm lượng đọc: ${(settings.speechVolume * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = settings.speechVolume,
                onValueChange = onVolumeChange,
                valueRange = 0.2f..1.0f,
                steps = 7
            )
        }
    }
}

@Composable
private fun SectionVoicePickerRow(
    label: String,
    selectedVoiceName: String,
    voices: List<VoiceInfo>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = voices.firstOrNull { it.name == selectedVoiceName }?.displayName
        ?: "Dùng giọng chung"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        androidx.compose.foundation.layout.Box {
            Button(
                onClick = { expanded = true },
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = selectedLabel.take(18),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("Dùng giọng chung") },
                    onClick = {
                        onSelect("")
                        expanded = false
                    }
                )
                voices.forEach { v ->
                    DropdownMenuItem(
                        text = { Text(v.displayName) },
                        onClick = {
                            onSelect(v.name)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun formatRate(value: Float): String =
    String.format(java.util.Locale.getDefault(), "%.2fx", value)
