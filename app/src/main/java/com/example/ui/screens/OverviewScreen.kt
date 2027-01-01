package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.calendar.VietnameseLunarCalendar
import com.example.data.db.TimetableEntry
import com.example.data.model.AppSettings
import com.example.data.model.WeatherForecast
import com.example.tts.MorningBriefingBuilder
import com.example.ui.AppTab
import com.example.ui.components.InfoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftCard
import com.example.ui.components.weatherIconFor
import com.example.ui.components.weatherTintFor
import com.example.ui.theme.KidOneAccentLight
import com.example.ui.theme.KidTwoAccentLight
import com.example.ui.theme.RainBlue
import com.example.weather.WeatherDescriptions
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OverviewScreen(
    settings: AppSettings,
    weather: WeatherForecast?,
    allEntries: List<TimetableEntry>,
    isSpeaking: Boolean,
    isRefreshingWeather: Boolean,
    hasVietnameseVoice: Boolean,
    nextAlarmMillis: Long?,
    onReadNow: () -> Unit,
    onReadTest: () -> Unit,
    onStopSpeaking: () -> Unit,
    onReadKid: (Int) -> Unit,
    onRefreshWeather: () -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val delayToNextMinute = 60_000L - (nowMillis % 60_000L)
            delay(delayToNextMinute.coerceAtLeast(1_000L))
        }
    }

    val nowCal = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val lunar = remember(nowCal.get(Calendar.DAY_OF_YEAR), nowCal.get(Calendar.YEAR)) {
        VietnameseLunarCalendar.getInfo(nowCal)
    }
    val todayIsoDay = VietnameseLunarCalendar.toIsoDayOfWeek(nowCal.get(Calendar.DAY_OF_WEEK))
    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }

    val kid1Today = remember(allEntries, todayIsoDay) {
        allEntries.filter { it.profileId == 1 && it.dayOfWeek == todayIsoDay }
    }
    val kid2Today = remember(allEntries, todayIsoDay) {
        allEntries.filter { it.profileId == 2 && it.dayOfWeek == todayIsoDay }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Morning Hero Banner with generated Quang Ngai sunrise artwork
        item {
            MorningHeroCard(
                timeText = timeText,
                gregorianLine = "${lunar.dayOfWeekLabel}, ${lunar.solarDay}/${lunar.solarMonth}/${lunar.solarYear}",
                lunarLine = "Âm lịch: ${lunar.lunarDay}/${lunar.lunarMonth}${if (lunar.isLeapMonth) " nhuận" else ""} • ${lunar.canChiYear}",
                festivalNote = lunar.festivalNote,
                alarmEnabled = settings.alarmEnabled,
                alarmTimeLabel = "%02d:%02d".format(settings.alarmHour, settings.alarmMinute),
                nextAlarmMillis = nextAlarmMillis,
                onAlarmClick = { onNavigateTab(AppTab.SETTINGS) },
                onLunarClick = { onNavigateTab(AppTab.LUNAR) }
            )
        }

        // 2. Primary Voice Read Action Card
        item {
            SoftCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.GraphicEq else Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isSpeaking) "Đang đọc bản tin..." else "Bản tin giọng nói buổi sáng",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (hasVietnameseVoice) {
                                        "Sẵn sàng đọc giờ, lịch, thời tiết & thời khóa biểu"
                                    } else {
                                        "Cần cài gói giọng tiếng Việt trong Cài đặt"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isSpeaking) {
                            Button(
                                onClick = onStopSpeaking,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("stop_reading_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Dừng đọc")
                            }
                        } else {
                            Button(
                                onClick = onReadNow,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(50.dp)
                                    .testTag("read_now_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Đọc ngay")
                            }
                            OutlinedButton(
                                onClick = onReadTest,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("read_test_button")
                            ) {
                                Text("Đọc thử")
                            }
                        }
                    }
                }
            }
        }

        // 3. Today's Weather Summary Card
        item {
            OverviewWeatherCard(
                locationName = settings.weatherLocationName,
                weather = weather,
                isRefreshing = isRefreshingWeather,
                onRefresh = onRefreshWeather,
                onOpenWeather = { onNavigateTab(AppTab.WEATHER) }
            )
        }

        // 4. Today's Timetables for Both Children
        item {
            SectionHeader(
                title = "Lịch học hôm nay",
                subtitle = "${lunar.dayOfWeekLabel} • Chạm để xem hoặc thêm môn học",
                icon = Icons.Rounded.School,
                trailing = {
                    FilledTonalButton(
                        onClick = { onNavigateTab(AppTab.TIMETABLE) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Quản lý")
                    }
                }
            )
        }

        item {
            KidTodayPreviewCard(
                kidName = settings.kid1Name,
                className = settings.kid1ClassName,
                accentColor = KidOneAccentLight,
                entries = kid1Today,
                enabledForMorning = settings.readKid1,
                onReadKid = { onReadKid(1) },
                onOpenTimetable = { onNavigateTab(AppTab.TIMETABLE) }
            )
        }

        item {
            KidTodayPreviewCard(
                kidName = settings.kid2Name,
                className = settings.kid2ClassName,
                accentColor = KidTwoAccentLight,
                entries = kid2Today,
                enabledForMorning = settings.readKid2,
                onReadKid = { onReadKid(2) },
                onOpenTimetable = { onNavigateTab(AppTab.TIMETABLE) }
            )
        }

        // Last alarm run status note
        if (settings.lastAlarmFiredNote.isNotBlank()) {
            item {
                Text(
                    text = "Lần tự động đọc gần nhất: ${settings.lastAlarmFiredNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MorningHeroCard(
    timeText: String,
    gregorianLine: String,
    lunarLine: String,
    festivalNote: String?,
    alarmEnabled: Boolean,
    alarmTimeLabel: String,
    nextAlarmMillis: Long?,
    onAlarmClick: () -> Unit,
    onLunarClick: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_morning_quangngai)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .height(214.dp)
            .clickable { onLunarClick() }
    ) {
        AsyncImage(
            model = R.drawable.img_morning_quangngai,
            contentDescription = "Cảnh bình minh Quảng Ngãi",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Soft left-to-right scrim for crisp readability over the sunrise artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF0153832),
                        0.62f to Color(0xC81E4D45),
                        1.0f to Color(0x381E4D45)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "LỊCH NHÀ MÌNH",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (alarmEnabled) Color(0xE6F5BE6E) else Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onAlarmClick() }
                        .testTag("hero_alarm_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Alarm,
                            contentDescription = "Giờ đọc tự động",
                            tint = if (alarmEnabled) Color(0xFF2B1800) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (alarmEnabled) alarmTimeLabel else "Đang tắt",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (alarmEnabled) Color(0xFF2B1800) else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                Text(
                    text = gregorianLine,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.95f)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = lunarLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFFE5B8),
                    fontWeight = FontWeight.Medium
                )
                AnimatedVisibility(visible = !festivalNote.isNullOrBlank()) {
                    Text(
                        text = festivalNote.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (alarmEnabled && nextAlarmMillis != null) {
                    val nextStr = SimpleDateFormat("HH:mm 'ngày' dd/MM", Locale("vi", "VN"))
                        .format(Date(nextAlarmMillis))
                    Text(
                        text = "Lần đọc tới: $nextStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewWeatherCard(
    locationName: String,
    weather: WeatherForecast?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenWeather: () -> Unit
) {
    SoftCard(modifier = Modifier.clickable { onOpenWeather() }) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (weather != null) weatherIconFor(weather.currentWeatherCode) else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (weather != null) weatherTintFor(weather.currentWeatherCode) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = weather?.locationName ?: locationName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (weather != null && weather.days.isNotEmpty()) {
                            Text(
                                text = WeatherDescriptions.describe(weather.currentWeatherCode),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Chưa có dữ liệu lưu trên máy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (weather != null) {
                    Text(
                        text = "${weather.currentTempC.roundToInt()}°C",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (weather != null && weather.days.isNotEmpty()) {
                val today = weather.days.first()
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoBadge(
                        text = "${today.tempMinC.roundToInt()}° – ${today.tempMaxC.roundToInt()}°",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    InfoBadge(
                        text = "Mưa ${today.rainProbabilityPercent}%",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    InfoBadge(
                        text = "Mây ${today.cloudCoverPercent}%",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = WeatherDescriptions.adviceForToday(today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Cập nhật: ${MorningBriefingBuilder.formatUpdatedTimestamp(weather.updatedAtEpochMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRefreshing) "Đang tải..." else "Cập nhật")
                }
                FilledTonalButton(
                    onClick = onOpenWeather,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Xem dự báo 10 ngày")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun KidTodayPreviewCard(
    kidName: String,
    className: String,
    accentColor: Color,
    entries: List<TimetableEntry>,
    enabledForMorning: Boolean,
    onReadKid: () -> Unit,
    onOpenTimetable: () -> Unit
) {
    val morning = entries.filter { it.session == TimetableEntry.SESSION_MORNING }
    val afternoon = entries.filter { it.session == TimetableEntry.SESSION_AFTERNOON }
    val supplies = entries.map { it.supplies.trim() }.filter { it.isNotBlank() }.distinct()

    SoftCard(modifier = Modifier.clickable { onOpenTimetable() }) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accentColor)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = kidName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (className.isNotBlank()) {
                            Text(
                                text = className + if (!enabledForMorning) " • Tắt đọc sáng" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onReadKid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Đọc lịch $kidName", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Đọc")
                }
            }

            Spacer(Modifier.height(10.dp))
            if (entries.isEmpty()) {
                Text(
                    text = "Chưa có môn học nào hôm nay. Chạm \"Quản lý\" để nhập thời khóa biểu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (morning.isNotEmpty()) {
                    Text(
                        text = "Sáng: " + morning.joinToString(" • ") { "T${it.periodNumber} ${it.subjectName}" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (afternoon.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Chiều: " + afternoon.joinToString(" • ") { "T${it.periodNumber} ${it.subjectName}" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (supplies.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Backpack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Mang theo: ${supplies.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
