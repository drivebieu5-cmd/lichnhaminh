package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calendar.VietnameseLunarCalendar
import com.example.compat.DeviceCompatHelper
import com.example.data.model.AppSettings
import com.example.data.model.BriefingSection
import com.example.data.model.LocationPreset
import com.example.data.model.RepeatMode
import com.example.data.model.VietnamLocations
import com.example.data.model.VoiceInfo
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftCard
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    voices: List<VoiceInfo>,
    hasVietnameseVoice: Boolean,
    activeEnginePackage: String,
    ttsStatusMessage: String,
    isSpeaking: Boolean,
    locationResults: List<LocationPreset>,
    isSearchingLocation: Boolean,
    onSetAlarmEnabled: (Boolean) -> Unit,
    onSetAlarmTime: (Int, Int) -> Unit,
    onToggleAlarmDay: (Int) -> Unit,
    onSetSectionEnabled: (BriefingSection, Boolean) -> Unit,
    onMoveSectionOrder: (BriefingSection, Boolean) -> Unit,
    onSetWeatherForecastDays: (Int) -> Unit,
    onSetWeatherIntervalHours: (Int) -> Unit,
    onSetWeatherWifiOnly: (Boolean) -> Unit,
    onSelectLocation: (LocationPreset) -> Unit,
    onSearchLocation: (String) -> Unit,
    onRefreshVoices: () -> Unit,
    onSelectGlobalVoice: (String) -> Unit,
    onSelectSectionVoice: (BriefingSection, String) -> Unit,
    onPreviewVoice: (String) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSetRepeatMode: (RepeatMode) -> Unit,
    onSetRepeatDelaySeconds: (Int) -> Unit,
    onReadNow: () -> Unit,
    onReadTest: () -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var locationQuery by remember { mutableStateOf("") }

    val notifOk = remember { DeviceCompatHelper.areNotificationsEnabled(context) }
    val exactAlarmOk = remember { DeviceCompatHelper.canScheduleExactAlarms(context) }
    val batteryOk = remember { DeviceCompatHelper.isIgnoringBatteryOptimizations(context) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Cài đặt toàn diện",
                subtitle = "Mọi chức năng đều tùy chỉnh được bằng tiếng Việt",
                icon = Icons.Rounded.Settings
            )
        }

        // Quick Read Now / Test Card
        item {
            SoftCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSpeaking) {
                        Button(
                            onClick = onStopSpeaking,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Dừng đọc")
                        }
                    } else {
                        Button(
                            onClick = onReadNow,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(50.dp)
                                .testTag("settings_read_now")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Đọc ngay")
                        }
                        OutlinedButton(
                            onClick = onReadTest,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("settings_read_test")
                        ) {
                            Text("Đọc thử")
                        }
                    }
                }
            }
        }

        // 1. Morning Alarm Schedule
        item {
            SoftCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Alarm, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Tự động đọc buổi sáng", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Mặc định 06:20 mỗi ngày", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = settings.alarmEnabled,
                            onCheckedChange = onSetAlarmEnabled,
                            modifier = Modifier.testTag("alarm_enable_switch")
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onSetAlarmTime(h, m) },
                                    settings.alarmHour,
                                    settings.alarmMinute,
                                    true
                                ).show()
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Giờ đọc thông báo", style = MaterialTheme.typography.bodyLarge)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "%02d:%02d".format(settings.alarmHour, settings.alarmMinute),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Ngày đọc trong tuần", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..7).forEach { isoDay ->
                            val selected = isoDay in settings.alarmDaysOfWeek
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleAlarmDay(isoDay) },
                                label = { Text(VietnameseLunarCalendar.isoDayLabel(isoDay, short = true)) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))

                    Text("Chế độ đọc lặp lại", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RepeatMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.repeatMode == mode,
                                onClick = { onSetRepeatMode(mode) },
                                label = { Text(mode.labelVi) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    if (settings.repeatMode != RepeatMode.ONCE) {
                        Spacer(Modifier.height(8.dp))
                        Text("Nghỉ giữa các lần đọc", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 20, 30).forEach { sec ->
                                FilterChip(
                                    selected = settings.repeatDelaySeconds == sec,
                                    onClick = { onSetRepeatDelaySeconds(sec) },
                                    label = { Text("${sec}s") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Content Toggles & Reading Order
        item {
            SoftCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FormatListNumbered, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Nội dung & thứ tự đọc", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Bật/tắt và sắp xếp mục nào đọc trước", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    settings.readOrder.forEachIndexed { idx, section ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(24.dp)
                            )
                            Text(
                                text = settings.sectionDisplayLabel(section),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onMoveSectionOrder(section, true) },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Đưa lên")
                            }
                            IconButton(
                                onClick = { onMoveSectionOrder(section, false) },
                                enabled = idx < settings.readOrder.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Đưa xuống")
                            }
                            Switch(
                                checked = settings.isSectionEnabled(section),
                                onCheckedChange = { onSetSectionEnabled(section, it) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Vietnamese Voices Section
        item {
            VoiceSettingsSection(
                settings = settings,
                voices = voices,
                hasVietnameseVoice = hasVietnameseVoice,
                activeEnginePackage = activeEnginePackage,
                ttsStatusMessage = ttsStatusMessage,
                onRefreshVoices = onRefreshVoices,
                onSelectGlobalVoice = onSelectGlobalVoice,
                onSelectSectionVoice = onSelectSectionVoice,
                onPreviewVoice = onPreviewVoice,
                onRateChange = onRateChange,
                onPitchChange = onPitchChange,
                onVolumeChange = onVolumeChange
            )
        }

        // 4. Weather & Battery-friendly Network Settings
        item {
            SoftCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudSync, null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Thời tiết & tiết kiệm pin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Hiện tại: ${settings.weatherLocationName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Số ngày dự báo sẽ đọc", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 7, 10).forEach { days ->
                            FilterChip(
                                selected = settings.weatherForecastDays == days,
                                onClick = { onSetWeatherForecastDays(days) },
                                label = { Text("$days ngày") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Chu kỳ tự cập nhật", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 6, 12, 24).forEach { h ->
                            FilterChip(
                                selected = settings.weatherUpdateIntervalHours == h,
                                onClick = { onSetWeatherIntervalHours(h) },
                                label = { Text("${h}g") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Chỉ tự cập nhật qua Wi-Fi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Tắt để cho phép cập nhật bằng 4G/dữ liệu di động", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.weatherWifiOnly,
                            onCheckedChange = onSetWeatherWifiOnly
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))

                    Text("Đổi địa điểm thời tiết", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = locationQuery,
                            onValueChange = { locationQuery = it },
                            placeholder = { Text("Tìm tỉnh/thành (VD: Bình Định)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { onSearchLocation(locationQuery) },
                            enabled = !isSearchingLocation && locationQuery.trim().length >= 2,
                            modifier = Modifier.height(52.dp)
                        ) {
                            if (isSearchingLocation) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = "Tìm địa điểm")
                            }
                        }
                    }

                    if (locationResults.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        locationResults.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectLocation(preset)
                                        locationQuery = ""
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${preset.name} • ${preset.province}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Địa điểm nhanh", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        VietnamLocations.presets.forEach { preset ->
                            FilterChip(
                                selected = settings.weatherLocationName == preset.name,
                                onClick = { onSelectLocation(preset) },
                                label = { Text(preset.name) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Xiaomi Mi 8 SE / Mi 12X (MIUI / HyperOS) Compatibility Card
        item {
            SoftCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhoneAndroid, null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Tương thích Xiaomi (Mi 8 SE / Mi 12X)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(DeviceCompatHelper.deviceSummary(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    CompatStatusRow(
                        label = "Quyền thông báo (Android 13+ / Mi 12X)",
                        granted = notifOk,
                        buttonLabel = "Mở",
                        onClick = { DeviceCompatHelper.openNotificationSettings(context) }
                    )
                    CompatStatusRow(
                        label = "Báo thức chính xác 06:20",
                        granted = exactAlarmOk,
                        buttonLabel = "Cấp quyền",
                        onClick = { DeviceCompatHelper.openExactAlarmSettings(context) }
                    )
                    CompatStatusRow(
                        label = "Không giới hạn tiết kiệm pin",
                        granted = batteryOk,
                        buttonLabel = "Mở",
                        onClick = { DeviceCompatHelper.openBatteryOptimizationSettings(context) }
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Lưu ý cho MIUI / HyperOS (Xiaomi Mi 8 SE & Mi 12X):\n" +
                            "• Bật \"Tự khởi chạy\" (Autostart) để khôi phục lịch đọc sau khi tắt/mở máy.\n" +
                            "• Chọn \"Không hạn chế\" trong mục Tiết kiệm pin của ứng dụng để đảm bảo 06:20 máy vẫn đọc đúng giờ.\n" +
                            "• Ứng dụng KHÔNG chạy dịch vụ nền liên tục; chỉ thức dậy đúng giờ hẹn rồi tự dừng ngay sau khi đọc xong.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { DeviceCompatHelper.openXiaomiAutostartSettings(context) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Notifications, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tự khởi chạy")
                        }
                        OutlinedButton(
                            onClick = { DeviceCompatHelper.openAppDetails(context) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cài đặt app")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun CompatStatusRow(
    label: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (granted) SuccessGreen else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.height(48.dp)
        ) {
            Text(buttonLabel, style = MaterialTheme.typography.labelSmall)
        }
    }
}
