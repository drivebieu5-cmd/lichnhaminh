package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.LunarCalendarScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.LichNhaMinhTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LichNhaMinhTheme {
                LichNhaMinhRoot()
            }
        }
    }
}

@Composable
private fun LichNhaMinhRoot(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val allEntries by viewModel.allTimetableEntries.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isRefreshingWeather by viewModel.isRefreshingWeather.collectAsStateWithLifecycle()
    val weatherMessage by viewModel.weatherMessage.collectAsStateWithLifecycle()
    val locationResults by viewModel.locationSearchResults.collectAsStateWithLifecycle()
    val isSearchingLocation by viewModel.isSearchingLocation.collectAsStateWithLifecycle()
    val voices by viewModel.vietnameseVoices.collectAsStateWithLifecycle()
    val hasVietnameseVoice by viewModel.hasVietnameseVoice.collectAsStateWithLifecycle()
    val activeEngine by viewModel.activeEnginePackage.collectAsStateWithLifecycle()
    val ttsStatus by viewModel.ttsStatusMessage.collectAsStateWithLifecycle()
    val nextAlarmMillis by viewModel.nextAlarmMillis.collectAsStateWithLifecycle()
    val uiNotice by viewModel.uiNotice.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    // Request POST_NOTIFICATIONS cleanly on Android 13+ (Mi 12X) once on startup
    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue regardless of grant/deny */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiNotice) {
        val msg = uiNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearUiNotice()
    }

    // Back button returns from secondary tabs to Home overview cleanly
    BackHandler(enabled = selectedTab != AppTab.OVERVIEW) {
        viewModel.selectTab(AppTab.OVERVIEW)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelVi
                                    )
                                },
                                label = { Text(tab.labelVi, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                AnimatedVisibility(visible = isSpeaking && selectedTab != AppTab.OVERVIEW && selectedTab != AppTab.TIMETABLE) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.stopSpeaking() },
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                        icon = { Icon(Icons.Rounded.Stop, contentDescription = null) },
                        text = { Text("Dừng đọc") }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.weight(0.2f))
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelVi
                                    )
                                },
                                label = { Text(tab.labelVi, maxLines = 1) }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 720.dp)
                    when (selectedTab) {
                        AppTab.OVERVIEW -> OverviewScreen(
                            settings = settings,
                            weather = weather,
                            allEntries = allEntries,
                            isSpeaking = isSpeaking,
                            isRefreshingWeather = isRefreshingWeather,
                            hasVietnameseVoice = hasVietnameseVoice,
                            nextAlarmMillis = nextAlarmMillis,
                            onReadNow = { viewModel.readFullBriefingNow() },
                            onReadTest = { viewModel.readTestSample() },
                            onStopSpeaking = { viewModel.stopSpeaking() },
                            onReadKid = { profileId -> viewModel.readKidScheduleToday(profileId) },
                            onRefreshWeather = { viewModel.refreshWeather(ignoreWifiConstraint = true) },
                            onNavigateTab = { viewModel.selectTab(it) },
                            modifier = contentModifier
                        )

                        AppTab.WEATHER -> WeatherScreen(
                            settings = settings,
                            weather = weather,
                            isRefreshing = isRefreshingWeather,
                            statusMessage = weatherMessage,
                            onRefreshNow = { viewModel.refreshWeather(ignoreWifiConstraint = true) },
                            onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                            modifier = contentModifier
                        )

                        AppTab.LUNAR -> LunarCalendarScreen(modifier = contentModifier)

                        AppTab.TIMETABLE -> TimetableScreen(
                            settings = settings,
                            allEntries = allEntries,
                            onSaveEntry = { viewModel.saveTimetableEntry(it) },
                            onDeleteEntry = { viewModel.deleteTimetableEntry(it) },
                            onUpdateKidProfile = { id, name, cls -> viewModel.updateKidProfile(id, name, cls) },
                            onReadKidDay = { id, day -> viewModel.readKidScheduleToday(id, day) },
                            onReadBothKidsDay = { day -> viewModel.readBothKidsSchedulesToday(day) },
                            modifier = contentModifier
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            voices = voices,
                            hasVietnameseVoice = hasVietnameseVoice,
                            activeEnginePackage = activeEngine,
                            ttsStatusMessage = ttsStatus,
                            isSpeaking = isSpeaking,
                            locationResults = locationResults,
                            isSearchingLocation = isSearchingLocation,
                            onSetAlarmEnabled = { viewModel.setAlarmEnabled(it) },
                            onSetAlarmTime = { h, m -> viewModel.setAlarmTime(h, m) },
                            onToggleAlarmDay = { viewModel.toggleAlarmDay(it) },
                            onSetSectionEnabled = { s, en -> viewModel.setSectionEnabled(s, en) },
                            onMoveSectionOrder = { s, up -> viewModel.moveSectionOrder(s, up) },
                            onSetWeatherForecastDays = { viewModel.setWeatherForecastDays(it) },
                            onSetWeatherIntervalHours = { viewModel.setWeatherIntervalHours(it) },
                            onSetWeatherWifiOnly = { viewModel.setWeatherWifiOnly(it) },
                            onSelectLocation = { viewModel.selectLocation(it) },
                            onSearchLocation = { viewModel.searchLocation(it) },
                            onRefreshVoices = { viewModel.refreshVoices() },
                            onSelectGlobalVoice = { viewModel.setGlobalVoice(it) },
                            onSelectSectionVoice = { sec, voice -> viewModel.setSectionVoice(sec, voice) },
                            onPreviewVoice = { viewModel.previewVoice(it) },
                            onRateChange = { viewModel.setSpeechRate(it) },
                            onPitchChange = { viewModel.setSpeechPitch(it) },
                            onVolumeChange = { viewModel.setSpeechVolume(it) },
                            onSetRepeatMode = { viewModel.setRepeatMode(it) },
                            onSetRepeatDelaySeconds = { viewModel.setRepeatDelaySeconds(it) },
                            onReadNow = { viewModel.readFullBriefingNow() },
                            onReadTest = { viewModel.readTestSample() },
                            onStopSpeaking = { viewModel.stopSpeaking() },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.OVERVIEW -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    AppTab.WEATHER -> if (selected) Icons.Rounded.Cloud else Icons.Outlined.Cloud
    AppTab.LUNAR -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.TIMETABLE -> if (selected) Icons.Rounded.School else Icons.Outlined.School
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
