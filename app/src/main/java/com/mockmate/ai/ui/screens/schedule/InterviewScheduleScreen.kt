package com.mockmate.ai.ui.screens.schedule

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mockmate.ai.core.components.TopBackBar
import com.mockmate.ai.core.di.AppContainer
import com.mockmate.ai.core.theme.BackgroundCream
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SemanticError
import com.mockmate.ai.core.theme.SemanticSuccess
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.InterviewCategory
import com.mockmate.ai.domain.model.ScheduledSession
import com.mockmate.ai.domain.model.ScheduledStatus
import com.mockmate.ai.domain.model.TaskType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

data class ScheduleUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekDays: List<LocalDate> = (0..6).map { LocalDate.now().plusDays(it.toLong()) },
    val allSessions: List<ScheduledSession> = emptyList(),
    val daySessions: List<ScheduledSession> = emptyList()
)

class ScheduleViewModel(private val container: AppContainer) : ViewModel() {
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val weekDays = (0..6).map { LocalDate.now().plusDays(it.toLong()) }

    val uiState: StateFlow<ScheduleUiState> = combine(
        selectedDateFlow,
        container.practiceRepository.observeScheduledSessions()
    ) { date, sessions ->
        val iso = date.toString()
        ScheduleUiState(
            selectedDate = date,
            weekDays = weekDays,
            allSessions = sessions,
            daySessions = sessions.filter { it.dateIso == iso && it.status != ScheduledStatus.CANCELLED }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScheduleUiState())

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun saveSession(session: ScheduledSession) {
        viewModelScope.launch {
            val saved = container.practiceRepository.upsertScheduledSession(session)
            if (saved.reminderEnabled && saved.status == ScheduledStatus.SCHEDULED) {
                container.reminderScheduler.scheduleSessionReminder(
                    sessionId = saved.id,
                    title = saved.title,
                    dateIso = saved.dateIso,
                    timeText = saved.timeText
                )
            } else {
                container.reminderScheduler.cancelSessionReminder(saved.id)
            }
        }
    }

    fun toggleCompleted(session: ScheduledSession) {
        viewModelScope.launch {
            container.practiceRepository.toggleCompleteScheduledSession(session.id)
        }
    }

    fun cancelSession(session: ScheduledSession) {
        viewModelScope.launch {
            container.practiceRepository.cancelScheduledSession(session.id)
            container.reminderScheduler.cancelSessionReminder(session.id)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ScheduleViewModel(container) as T
    }
}

@Composable
fun InterviewScheduleScreen(
    viewModel: ScheduleViewModel,
    onBack: () -> Unit,
    onStartCategory: (InterviewCategory) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingSession by remember { mutableStateOf<ScheduledSession?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    Scaffold(
        containerColor = BackgroundCream,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSession = ScheduledSession(
                        id = UUID.randomUUID().toString(),
                        title = "",
                        description = "",
                        taskType = TaskType.INTERVIEW,
                        category = InterviewCategory.TECHNICAL,
                        dateIso = state.selectedDate.toString(),
                        timeText = "19:00",
                        durationMinutes = 25,
                        reminderEnabled = true,
                        status = ScheduledStatus.SCHEDULED
                    )
                    showEditor = true
                },
                containerColor = LimePrimary,
                contentColor = DarkCharcoal,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Schedule practice")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            TopBackBar(title = "Practice Calendar", onBack = onBack)

            // Clean Weekly Calendar Strip
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = state.selectedDate.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) +
                            " ${state.selectedDate.year}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        state.weekDays.forEach { day ->
                            val selected = day == state.selectedDate
                            val hasEvents = state.allSessions.any {
                                it.dateIso == day.toString() && it.status == ScheduledStatus.SCHEDULED
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) LimePrimary else BackgroundCream)
                                    .clickable { viewModel.selectDate(day) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) DarkCharcoal else TextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${day.dayOfMonth}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkCharcoal
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hasEvents && selected -> DarkCharcoal
                                                hasEvents -> PastelOrange
                                                else -> SurfaceWhite.copy(alpha = 0f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Sessions for ${state.selectedDate}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (state.daySessions.isEmpty()) {
                    item {
                        Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Nothing scheduled for this day yet. Tap + to plan a mock interview or daily practice block.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(state.daySessions, key = { it.id }) { session ->
                        val cardBg = when (session.taskType) {
                            TaskType.INTERVIEW -> PastelBlue
                            TaskType.CODING -> PastelPurple
                            TaskType.DAILY_PRACTICE -> PastelOrange
                            else -> SurfaceWhite
                        }
                        val isDone = session.status == ScheduledStatus.COMPLETED
                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartCategory(session.category) }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        IconButton(onClick = { viewModel.toggleCompleted(session) }) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Complete",
                                                tint = if (isDone) SemanticSuccess else DarkCharcoal
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = session.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = DarkCharcoal,
                                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                            )
                                            Text(
                                                text = "${session.timeText} • ${session.durationMinutes} min • ${session.taskType.displayName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DarkCharcoal.copy(alpha = 0.78f)
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingSession = session
                                            showEditor = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = DarkCharcoal)
                                        }
                                        IconButton(onClick = { viewModel.cancelSession(session) }) {
                                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel", tint = SemanticError)
                                        }
                                    }
                                }
                                if (session.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = session.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkCharcoal.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(start = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor && editingSession != null) {
        ScheduleEditorDialog(
            initial = editingSession!!,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                if (updated.reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.saveSession(updated)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleEditorDialog(
    initial: ScheduledSession,
    onDismiss: () -> Unit,
    onSave: (ScheduledSession) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var timeText by remember { mutableStateOf(initial.timeText) }
    var duration by remember { mutableStateOf(initial.durationMinutes) }
    var taskType by remember { mutableStateOf(initial.taskType) }
    var category by remember { mutableStateOf(initial.category) }
    var reminder by remember { mutableStateOf(initial.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = { Text("Schedule Practice Session", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Session Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes / Focus") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Time (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration.toString(),
                        onValueChange = { duration = it.toIntOrNull()?.coerceIn(5, 180) ?: duration },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskType.entries.forEach { t ->
                        FilterChip(
                            selected = taskType == t,
                            onClick = { taskType = t },
                            label = { Text(t.displayName) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimePrimary, selectedLabelColor = DarkCharcoal)
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InterviewCategory.entries.take(4).forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.displayName) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DarkCharcoal, selectedLabelColor = LimePrimary)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = DarkCharcoal, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("15m Reminder", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = reminder,
                        onCheckedChange = { reminder = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = DarkCharcoal, checkedTrackColor = LimePrimary)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    initial.copy(
                        title = title.trim().ifBlank { "${category.displayName} Practice" },
                        description = description.trim(),
                        timeText = timeText.trim().ifBlank { "19:00" },
                        durationMinutes = duration,
                        taskType = taskType,
                        category = category,
                        reminderEnabled = reminder
                    )
                )
            }) {
                Text("Save", color = DarkCharcoal, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = TextSecondary)
            }
        }
    )
}
