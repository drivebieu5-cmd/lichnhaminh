package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calendar.VietnameseLunarCalendar
import com.example.data.db.TimetableEntry
import com.example.data.model.AppSettings
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftCard
import com.example.ui.theme.KidOneAccentLight
import com.example.ui.theme.KidTwoAccentLight
import java.util.Calendar

private val QUICK_SUBJECTS = listOf(
    "Toán", "Tiếng Việt", "Tiếng Anh", "Ngữ văn", "Khoa học",
    "Tự nhiên & Xã hội", "Lịch sử & Địa lý", "Thể dục", "Mỹ thuật",
    "Âm nhạc", "Tin học", "Đạo đức", "Sinh hoạt lớp"
)

@Composable
fun TimetableScreen(
    settings: AppSettings,
    allEntries: List<TimetableEntry>,
    onSaveEntry: (TimetableEntry) -> Unit,
    onDeleteEntry: (TimetableEntry) -> Unit,
    onUpdateKidProfile: (Int, String, String) -> Unit,
    onReadKidDay: (Int, Int) -> Unit,
    onReadBothKidsDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember {
        VietnameseLunarCalendar.toIsoDayOfWeek(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }

    var selectedProfile by remember { mutableIntStateOf(1) }
    var selectedDay by remember { mutableIntStateOf(todayIso) }
    var editingEntry by remember { mutableStateOf<TimetableEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val activeName = if (selectedProfile == 1) settings.kid1Name else settings.kid2Name
    val activeClass = if (selectedProfile == 1) settings.kid1ClassName else settings.kid2ClassName
    val activeAccent = if (selectedProfile == 1) KidOneAccentLight else KidTwoAccentLight

    val dayEntries = remember(allEntries, selectedProfile, selectedDay) {
        allEntries.filter { it.profileId == selectedProfile && it.dayOfWeek == selectedDay }
    }
    val morningEntries = remember(dayEntries) {
        dayEntries.filter { it.session == TimetableEntry.SESSION_MORNING }
    }
    val afternoonEntries = remember(dayEntries) {
        dayEntries.filter { it.session == TimetableEntry.SESSION_AFTERNOON }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Thời khóa biểu hai con",
                    subtitle = "Lưu trên máy • Đọc riêng từng con hoặc cả hai",
                    icon = Icons.Rounded.School,
                    trailing = {
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.testTag("edit_kid_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Sửa tên hồ sơ")
                        }
                    }
                )
            }

            // Two Kid Profile Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileTabCard(
                        title = settings.kid1Name,
                        subtitle = settings.kid1ClassName.ifBlank { "Hồ sơ 1" },
                        accent = KidOneAccentLight,
                        selected = selectedProfile == 1,
                        onClick = { selectedProfile = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kid_1_tab")
                    )
                    ProfileTabCard(
                        title = settings.kid2Name,
                        subtitle = settings.kid2ClassName.ifBlank { "Hồ sơ 2" },
                        accent = KidTwoAccentLight,
                        selected = selectedProfile == 2,
                        onClick = { selectedProfile = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kid_2_tab")
                    )
                }
            }

            // Day of Week Selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..7).forEach { isoDay ->
                        val isToday = isoDay == todayIso
                        val label = VietnameseLunarCalendar.isoDayLabel(isoDay, short = true) +
                            if (isToday) " •" else ""
                        FilterChip(
                            selected = selectedDay == isoDay,
                            onClick = { selectedDay = isoDay },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selectedDay == isoDay || isToday) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = activeAccent,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // Quick Read Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onReadKidDay(selectedProfile, selectedDay) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("read_selected_kid_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Đọc $activeName")
                    }
                    OutlinedButton(
                        onClick = { onReadBothKidsDay(selectedDay) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("read_both_kids_button")
                    ) {
                        Icon(Icons.Rounded.Group, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Đọc cả hai")
                    }
                }
            }

            // Morning Session
            item {
                SessionTitleBar(
                    title = "Buổi sáng • ${VietnameseLunarCalendar.isoDayLabel(selectedDay)}",
                    icon = Icons.Rounded.WbSunny,
                    count = morningEntries.size,
                    onAdd = {
                        editingEntry = TimetableEntry(
                            profileId = selectedProfile,
                            dayOfWeek = selectedDay,
                            session = TimetableEntry.SESSION_MORNING,
                            periodNumber = (morningEntries.maxOfOrNull { it.periodNumber } ?: 0) + 1,
                            startTime = "07:00",
                            subjectName = "",
                            supplies = ""
                        )
                        showAddDialog = true
                    }
                )
            }

            if (morningEntries.isEmpty()) {
                item {
                    EmptySessionCard("Chưa có môn học buổi sáng")
                }
            } else {
                items(morningEntries, key = { it.id }) { entry ->
                    TimetableEntryCard(
                        entry = entry,
                        accent = activeAccent,
                        onEdit = {
                            editingEntry = entry
                            showAddDialog = true
                        },
                        onDelete = { onDeleteEntry(entry) }
                    )
                }
            }

            // Afternoon Session
            item {
                SessionTitleBar(
                    title = "Buổi chiều • ${VietnameseLunarCalendar.isoDayLabel(selectedDay)}",
                    icon = Icons.Rounded.NightsStay,
                    count = afternoonEntries.size,
                    onAdd = {
                        editingEntry = TimetableEntry(
                            profileId = selectedProfile,
                            dayOfWeek = selectedDay,
                            session = TimetableEntry.SESSION_AFTERNOON,
                            periodNumber = (afternoonEntries.maxOfOrNull { it.periodNumber } ?: 0) + 1,
                            startTime = "13:30",
                            subjectName = "",
                            supplies = ""
                        )
                        showAddDialog = true
                    }
                )
            }

            if (afternoonEntries.isEmpty()) {
                item {
                    EmptySessionCard("Chưa có môn học buổi chiều")
                }
            } else {
                items(afternoonEntries, key = { it.id }) { entry ->
                    TimetableEntryCard(
                        entry = entry,
                        accent = activeAccent,
                        onEdit = {
                            editingEntry = entry
                            showAddDialog = true
                        },
                        onDelete = { onDeleteEntry(entry) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingEntry = TimetableEntry(
                    profileId = selectedProfile,
                    dayOfWeek = selectedDay,
                    session = TimetableEntry.SESSION_MORNING,
                    periodNumber = (morningEntries.maxOfOrNull { it.periodNumber } ?: 0) + 1,
                    startTime = "07:00",
                    subjectName = "",
                    supplies = ""
                )
                showAddDialog = true
            },
            containerColor = activeAccent,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_subject_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Thêm môn học")
        }
    }

    if (showAddDialog && editingEntry != null) {
        TimetableEntryDialog(
            initial = editingEntry!!,
            onDismiss = { showAddDialog = false },
            onSave = { updated ->
                onSaveEntry(updated)
                showAddDialog = false
            }
        )
    }

    if (showProfileDialog) {
        EditKidProfileDialog(
            profileId = selectedProfile,
            currentName = activeName,
            currentClass = activeClass,
            onDismiss = { showProfileDialog = false },
            onSave = { name, cls ->
                onUpdateKidProfile(selectedProfile, name, cls)
                showProfileDialog = false
            }
        )
    }
}

@Composable
private fun ProfileTabCard(
    title: String,
    subtitle: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SessionTitleBar(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$title ($count)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        TextButton(onClick = onAdd, modifier = Modifier.height(48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Thêm")
        }
    }
}

@Composable
private fun EmptySessionCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun TimetableEntryCard(
    entry: TimetableEntry,
    accent: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    SoftCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "T${entry.periodNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.subjectName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (entry.startTime.isNotBlank()) {
                    Text(
                        text = "Vào lớp: ${entry.startTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (entry.supplies.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Backpack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = entry.supplies,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Sửa môn ${entry.subjectName}")
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Xóa môn ${entry.subjectName}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimetableEntryDialog(
    initial: TimetableEntry,
    onDismiss: () -> Unit,
    onSave: (TimetableEntry) -> Unit
) {
    var session by remember { mutableStateOf(initial.session) }
    var periodText by remember { mutableStateOf(initial.periodNumber.toString()) }
    var startTime by remember { mutableStateOf(initial.startTime) }
    var subjectName by remember { mutableStateOf(initial.subjectName) }
    var supplies by remember { mutableStateOf(initial.supplies) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial.id == 0L) "Thêm môn học" else "Sửa môn học")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = session == TimetableEntry.SESSION_MORNING,
                        onClick = {
                            session = TimetableEntry.SESSION_MORNING
                            if (startTime == "13:30") startTime = "07:00"
                        },
                        label = { Text("Buổi sáng") },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = session == TimetableEntry.SESSION_AFTERNOON,
                        onClick = {
                            session = TimetableEntry.SESSION_AFTERNOON
                            if (startTime == "07:00") startTime = "13:30"
                        },
                        label = { Text("Buổi chiều") },
                        modifier = Modifier.height(48.dp)
                    )
                }

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = { subjectName = it },
                    label = { Text("Tên môn học") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_name_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    QUICK_SUBJECTS.take(7).forEach { subj ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { subjectName = subj }
                        ) {
                            Text(
                                text = subj,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = periodText,
                        onValueChange = { periodText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Tiết số") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it.take(5) },
                        label = { Text("Giờ vào lớp") },
                        placeholder = { Text("07:00") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }

                OutlinedTextField(
                    value = supplies,
                    onValueChange = { supplies = it },
                    label = { Text("Sách vở & dụng cụ cần mang") },
                    placeholder = { Text("VD: SGK, vở bài tập, compa, áo thể dục") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supplies_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanSubject = subjectName.trim()
                    if (cleanSubject.isNotEmpty()) {
                        onSave(
                            initial.copy(
                                session = session,
                                periodNumber = (periodText.toIntOrNull() ?: 1).coerceIn(1, 12),
                                startTime = startTime.trim(),
                                subjectName = cleanSubject,
                                supplies = supplies.trim()
                            )
                        )
                    }
                },
                enabled = subjectName.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_subject_button")
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}

@Composable
private fun EditKidProfileDialog(
    profileId: Int,
    currentName: String,
    currentClass: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var className by remember { mutableStateOf(currentClass) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thông tin con thứ ${if (profileId == 1) "nhất" else "hai"}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên gọi (dùng khi đọc)") },
                    placeholder = { Text("VD: Bé An, Minh Khôi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    label = { Text("Lớp / trường") },
                    placeholder = { Text("VD: Lớp 3A") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, className) }) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
