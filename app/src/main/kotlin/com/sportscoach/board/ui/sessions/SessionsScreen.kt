package com.sportscoach.board.ui.sessions

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sportscoach.board.model.*
import com.sportscoach.board.util.BoardImageExporter
import com.sportscoach.board.util.ScheduleFormatter
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(
    snapshot: CoachBoardSnapshot,
    onSaveSession: (TrainingSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onToggleStatus: (String) -> Unit,
    onOpenAttendance: (String) -> Unit,
    onOpenBoard: (SportType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filterStatus by remember { mutableStateOf<SessionStatus?>(null) }
    var editingSession by remember { mutableStateOf<TrainingSession?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var sharePreviewPayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filteredSessions = remember(snapshot.sessions, filterStatus) {
        snapshot.sessions.filter { session ->
            filterStatus == null || session.status == filterStatus
        }
    }

    val plannedCount = snapshot.sessions.count { it.status == SessionStatus.PLANNED }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    isCreatingNew = true
                    editingSession = null
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Plan Session") },
                text = { Text("Plan Session") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CoachOverviewBanner(
                    plannedSessions = plannedCount,
                    athleteCount = snapshot.athletes.size,
                    savedPlays = snapshot.tacticalPlays.size,
                    onShareWeeklySchedule = {
                        val text = ScheduleFormatter.formatWeeklySchedule(snapshot.sessions)
                        sharePreviewPayload = "Team Training Schedule" to text
                    }
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = filterStatus == null,
                            onClick = { filterStatus = null },
                            label = { Text("All (${snapshot.sessions.size})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterStatus == SessionStatus.PLANNED,
                            onClick = { filterStatus = SessionStatus.PLANNED },
                            label = { Text("Planned ($plannedCount)") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterStatus == SessionStatus.COMPLETED,
                            onClick = { filterStatus = SessionStatus.COMPLETED },
                            label = { Text("Completed (${snapshot.sessions.size - plannedCount})") }
                        )
                    }
                }
            }

            if (filteredSessions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.EventNote,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "No training sessions in this view",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Tap Plan Session to build drills and share the schedule with your squad.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredSessions, key = { it.id }) { session ->
                    val attendanceForSession = snapshot.attendance.filter { it.sessionId == session.id }
                    val presentCount = attendanceForSession.count {
                        it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE
                    }
                    SessionCard(
                        session = session,
                        presentCount = presentCount,
                        totalAthletes = snapshot.athletes.size,
                        onToggleStatus = { onToggleStatus(session.id) },
                        onOpenAttendance = { onOpenAttendance(session.id) },
                        onOpenBoard = { onOpenBoard(session.sport) },
                        onShare = {
                            val text = ScheduleFormatter.formatSessionForSharing(session)
                            sharePreviewPayload = session.title to text
                        },
                        onEdit = {
                            isCreatingNew = false
                            editingSession = session
                        },
                        onDelete = { onDeleteSession(session.id) }
                    )
                }
            }
        }
    }

    if (isCreatingNew || editingSession != null) {
        SessionEditorDialog(
            initialSession = editingSession,
            onDismiss = {
                isCreatingNew = false
                editingSession = null
            },
            onSave = { saved ->
                onSaveSession(saved)
                isCreatingNew = false
                editingSession = null
            }
        )
    }

    sharePreviewPayload?.let { (subject, messageText) ->
        ShareScheduleDialog(
            title = subject,
            formattedText = messageText,
            onDismiss = { sharePreviewPayload = null },
            onCopy = {
                copyToClipboard(context, subject, messageText)
                Toast.makeText(context, "Schedule copied to clipboard", Toast.LENGTH_SHORT).show()
            },
            onShare = {
                BoardImageExporter.shareText(context, subject, messageText)
            }
        )
    }
}

@Composable
private fun CoachOverviewBanner(
    plannedSessions: Int,
    athleteCount: Int,
    savedPlays: Int,
    onShareWeeklySchedule: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Coach Command Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Plan drills, sketch plays, and keep players synced.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                FilledTonalButton(
                    onClick = onShareWeeklySchedule,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Share Week", style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPill(
                    label = "Upcoming",
                    value = plannedSessions.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Squad",
                    value = athleteCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Plays",
                    value = savedPlays.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
            .padding(vertical = 8.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SessionCard(
    session: TrainingSession,
    presentCount: Int,
    totalAthletes: Int,
    onToggleStatus: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenBoard: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = onOpenBoard,
                        label = { Text(session.sport.label) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.SportsSoccer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = session.status == SessionStatus.COMPLETED,
                        onClick = onToggleStatus,
                        label = { Text(session.status.label) },
                        leadingIcon = if (session.status == SessionStatus.COMPLETED) {
                            {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null
                    )
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Session")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete Session",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    session.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${session.date} · ${session.startTime} · ${session.location}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Focus: ${session.focusArea} (${session.totalMinutes} min)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (session.drills.isNotEmpty()) {
                val visibleDrills = if (expanded) session.drills else session.drills.take(2)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleDrills.forEachIndexed { idx, drill ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${idx + 1}. ${drill.name}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = if (expanded) 3 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${drill.durationMinutes}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (expanded && drill.notes.isNotBlank()) {
                            Text(
                                "   ${drill.notes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (session.drills.size > 2) {
                        Text(
                            if (expanded) "Show less" else "+${session.drills.size - 2} more drills (tap to expand)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { expanded = !expanded }
                        )
                    }
                }
            }

            if (session.coachNotes.isNotBlank()) {
                Text(
                    "Note: ${session.coachNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenAttendance,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Attendance ($presentCount/$totalAthletes)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share Schedule", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SessionEditorDialog(
    initialSession: TrainingSession?,
    onDismiss: () -> Unit,
    onSave: (TrainingSession) -> Unit
) {
    var title by remember { mutableStateOf(initialSession?.title ?: "") }
    var sport by remember { mutableStateOf(initialSession?.sport ?: SportType.SOCCER) }
    var date by remember { mutableStateOf(initialSession?.date ?: ScheduleFormatter.todayIsoDate()) }
    var startTime by remember { mutableStateOf(initialSession?.startTime ?: "17:30") }
    var location by remember { mutableStateOf(initialSession?.location ?: "Main Turf Pitch") }
    var focusArea by remember { mutableStateOf(initialSession?.focusArea ?: "") }
    var coachNotes by remember { mutableStateOf(initialSession?.coachNotes ?: "") }
    val drills = remember {
        mutableStateListOf<DrillItem>().apply {
            if (initialSession != null) {
                addAll(initialSession.drills)
            } else {
                add(DrillItem("d_new_1", "Dynamic Warmup", 15, "Activation & mobility"))
            }
        }
    }

    var newDrillName by remember { mutableStateOf("") }
    var newDrillDuration by remember { mutableStateOf("20") }
    var newDrillNotes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialSession == null) "Plan Training Session" else "Edit Session",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Session Title") },
                    placeholder = { Text("e.g. Finishing & Counter-Press") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Sport", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SportType.entries.forEach { entry ->
                        FilterChip(
                            selected = sport == entry,
                            onClick = { sport = entry },
                            label = { Text(entry.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Field / Court Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = focusArea,
                    onValueChange = { focusArea = it },
                    label = { Text("Tactical Focus") },
                    placeholder = { Text("e.g. Build-up under pressure") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text(
                    "Drills (${drills.sumOf { it.durationMinutes }} min total)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                drills.forEachIndexed { idx, drill ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${idx + 1}. ${drill.name} (${drill.durationMinutes}m)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (drill.notes.isNotBlank()) {
                                Text(drill.notes, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(
                            onClick = { drills.removeAt(idx) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove Drill", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newDrillName,
                        onValueChange = { newDrillName = it },
                        label = { Text("Add Drill") },
                        singleLine = true,
                        modifier = Modifier.weight(1.7f)
                    )
                    OutlinedTextField(
                        value = newDrillDuration,
                        onValueChange = { newDrillDuration = it.filter(Char::isDigit) },
                        label = { Text("Min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newDrillNotes,
                        onValueChange = { newDrillNotes = it },
                        label = { Text("Drill Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            if (newDrillName.isNotBlank()) {
                                drills.add(
                                    DrillItem(
                                        id = "d_${UUID.randomUUID().toString().take(6)}",
                                        name = newDrillName.trim(),
                                        durationMinutes = newDrillDuration.toIntOrNull()?.coerceIn(1, 180) ?: 15,
                                        notes = newDrillNotes.trim()
                                    )
                                )
                                newDrillName = ""
                                newDrillNotes = ""
                            }
                        }
                    ) {
                        Text("Add")
                    }
                }

                OutlinedTextField(
                    value = coachNotes,
                    onValueChange = { coachNotes = it },
                    label = { Text("Coach Notes for Players") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = TrainingSession(
                        id = initialSession?.id ?: "ses_${UUID.randomUUID().toString().take(8)}",
                        title = title.trim().ifEmpty { "Team Training Session" },
                        sport = sport,
                        date = date.trim().ifEmpty { ScheduleFormatter.todayIsoDate() },
                        startTime = startTime.trim().ifEmpty { "17:30" },
                        location = location.trim().ifEmpty { "Main Field" },
                        focusArea = focusArea.trim().ifEmpty { "Team Tactics & Conditioning" },
                        drills = drills.toList(),
                        coachNotes = coachNotes.trim(),
                        status = initialSession?.status ?: SessionStatus.PLANNED
                    )
                    onSave(saved)
                }
            ) {
                Text("Save Session")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ShareScheduleDialog(
    title: String,
    formattedText: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Share with Players", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Preview ($title):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        formattedText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onShare()
                onDismiss()
            }) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Send")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onCopy) {
                    Text("Copy")
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
