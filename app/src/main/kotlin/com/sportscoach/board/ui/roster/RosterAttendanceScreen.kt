package com.sportscoach.board.ui.roster

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sportscoach.board.model.*
import com.sportscoach.board.ui.theme.StatusAbsent
import com.sportscoach.board.ui.theme.StatusExcused
import com.sportscoach.board.ui.theme.StatusLate
import com.sportscoach.board.ui.theme.StatusPresent
import java.util.UUID

@Composable
fun RosterAttendanceScreen(
    snapshot: CoachBoardSnapshot,
    selectedSessionId: String?,
    onSelectSession: (String) -> Unit,
    onSetAttendance: (sessionId: String, athleteId: String, status: AttendanceStatus) -> Unit,
    onMarkAllPresent: (sessionId: String) -> Unit,
    onSaveAthlete: (Athlete) -> Unit,
    onDeleteAthlete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSessionDropdown by remember { mutableStateOf(false) }
    var editingAthlete by remember { mutableStateOf<Athlete?>(null) }
    var isAddingAthlete by remember { mutableStateOf(false) }
    var inspectingAthlete by remember { mutableStateOf<Athlete?>(null) }

    val activeSession = remember(snapshot.sessions, selectedSessionId) {
        snapshot.sessions.firstOrNull { it.id == selectedSessionId }
            ?: snapshot.sessions.firstOrNull()
    }

    val sessionAttendanceMap = remember(snapshot.attendance, activeSession) {
        if (activeSession == null) emptyMap()
        else snapshot.attendance
            .filter { it.sessionId == activeSession.id }
            .associate { it.athleteId to it.status }
    }

    val filteredAthletes = remember(snapshot.athletes, searchQuery) {
        if (searchQuery.isBlank()) snapshot.athletes
        else snapshot.athletes.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.position.contains(searchQuery, ignoreCase = true) ||
                it.jerseyNumber.toString().contains(searchQuery)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    isAddingAthlete = true
                    editingAthlete = null
                },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = "Add Athlete") },
                text = { Text("Add Athlete") },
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
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Session Roll Call",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (activeSession != null && snapshot.athletes.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = { onMarkAllPresent(activeSession.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("All Present", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Box {
                            OutlinedButton(
                                onClick = { showSessionDropdown = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                )
                            ) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    activeSession?.let { "${it.date} · ${it.title}" } ?: "No training sessions",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = showSessionDropdown,
                                onDismissRequest = { showSessionDropdown = false }
                            ) {
                                snapshot.sessions.forEach { session ->
                                    DropdownMenuItem(
                                        text = { Text("${session.date} · ${session.title}") },
                                        onClick = {
                                            onSelectSession(session.id)
                                            showSessionDropdown = false
                                        }
                                    )
                                }
                            }
                        }

                        if (activeSession != null) {
                            val presentCount = sessionAttendanceMap.values.count { it == AttendanceStatus.PRESENT }
                            val lateCount = sessionAttendanceMap.values.count { it == AttendanceStatus.LATE }
                            val absentCount = sessionAttendanceMap.values.count { it == AttendanceStatus.ABSENT }
                            val excusedCount = sessionAttendanceMap.values.count { it == AttendanceStatus.EXCUSED }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AttendanceCountPill("Present", presentCount, StatusPresent, Modifier.weight(1f))
                                AttendanceCountPill("Late", lateCount, StatusLate, Modifier.weight(1f))
                                AttendanceCountPill("Absent", absentCount, StatusAbsent, Modifier.weight(1f))
                                AttendanceCountPill("Excused", excusedCount, StatusExcused, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search athlete name, #jersey, or position") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filteredAthletes.isEmpty()) {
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
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No matching athletes found.", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            } else {
                items(filteredAthletes, key = { it.id }) { athlete ->
                    val athleteRecords = snapshot.attendance.filter { it.athleteId == athlete.id }
                    val attendanceRate = if (athleteRecords.isEmpty()) {
                        100
                    } else {
                        val attended = athleteRecords.count {
                            it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE
                        }
                        (attended * 100) / athleteRecords.size
                    }

                    AthleteAttendanceCard(
                        athlete = athlete,
                        currentStatus = sessionAttendanceMap[athlete.id],
                        overallRatePercent = attendanceRate,
                        canMarkAttendance = activeSession != null,
                        onSelectStatus = { status ->
                            activeSession?.let { onSetAttendance(it.id, athlete.id, status) }
                        },
                        onInspect = { inspectingAthlete = athlete }
                    )
                }
            }
        }
    }

    if (isAddingAthlete || editingAthlete != null) {
        AthleteEditorDialog(
            initial = editingAthlete,
            onDismiss = {
                isAddingAthlete = false
                editingAthlete = null
            },
            onSave = { athlete ->
                onSaveAthlete(athlete)
                isAddingAthlete = false
                editingAthlete = null
            }
        )
    }

    inspectingAthlete?.let { athlete ->
        AthleteDetailDialog(
            athlete = athlete,
            snapshot = snapshot,
            onDismiss = { inspectingAthlete = null },
            onEdit = {
                inspectingAthlete = null
                editingAthlete = athlete
                isAddingAthlete = false
            },
            onDelete = {
                inspectingAthlete = null
                onDeleteAthlete(athlete.id)
            }
        )
    }
}

@Composable
private fun AttendanceCountPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AthleteAttendanceCard(
    athlete: Athlete,
    currentStatus: AttendanceStatus?,
    overallRatePercent: Int,
    canMarkAttendance: Boolean,
    onSelectStatus: (AttendanceStatus) -> Unit,
    onInspect: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "#${athlete.jerseyNumber}",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    athlete.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${athlete.position} · ${athlete.squadGroup} · ${overallRatePercent}% att.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (canMarkAttendance) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AttendanceStatus.entries.forEach { status ->
                        val isSelected = currentStatus == status
                        val activeColor = when (status) {
                            AttendanceStatus.PRESENT -> StatusPresent
                            AttendanceStatus.LATE -> StatusLate
                            AttendanceStatus.ABSENT -> StatusAbsent
                            AttendanceStatus.EXCUSED -> StatusExcused
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) activeColor else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { onSelectStatus(status) }
                        ) {
                            Text(
                                status.shortLabel,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthleteEditorDialog(
    initial: Athlete?,
    onDismiss: () -> Unit,
    onSave: (Athlete) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var jersey by remember { mutableStateOf(initial?.jerseyNumber?.toString() ?: "") }
    var position by remember { mutableStateOf(initial?.position ?: "") }
    var squadGroup by remember { mutableStateOf(initial?.squadGroup ?: "First Team") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Athlete" else "Edit Athlete", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jersey,
                        onValueChange = { jersey = it.filter(Char::isDigit) },
                        label = { Text("Jersey #") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = position,
                        onValueChange = { position = it },
                        label = { Text("Position") },
                        placeholder = { Text("e.g. CM, PG") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                OutlinedTextField(
                    value = squadGroup,
                    onValueChange = { squadGroup = it },
                    label = { Text("Squad / Group") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = Athlete(
                        id = initial?.id ?: "ath_${UUID.randomUUID().toString().take(8)}",
                        name = name.trim().ifEmpty { "New Player" },
                        jerseyNumber = jersey.toIntOrNull() ?: 99,
                        position = position.trim().ifEmpty { "UTL" },
                        squadGroup = squadGroup.trim().ifEmpty { "First Team" }
                    )
                    onSave(saved)
                }
            ) {
                Text("Save")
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
private fun AthleteDetailDialog(
    athlete: Athlete,
    snapshot: CoachBoardSnapshot,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val attendanceRecords = snapshot.attendance.filter { it.athleteId == athlete.id }
    val fitnessRecords = snapshot.fitnessRecords.filter { it.athleteId == athlete.id }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("#${athlete.jerseyNumber} ${athlete.name}", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${athlete.position} · ${athlete.squadGroup}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider()
                Text("Attendance Summary", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (attendanceRecords.isEmpty()) {
                    Text("No sessions marked yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    val present = attendanceRecords.count { it.status == AttendanceStatus.PRESENT }
                    val late = attendanceRecords.count { it.status == AttendanceStatus.LATE }
                    val absent = attendanceRecords.count { it.status == AttendanceStatus.ABSENT }
                    Text(
                        "$present Present · $late Late · $absent Absent (${attendanceRecords.size} total)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                HorizontalDivider()
                Text("Recent Fitness Tests", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (fitnessRecords.isEmpty()) {
                    Text("No fitness tests recorded yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    fitnessRecords.take(4).forEach { rec ->
                        Text(
                            "• ${rec.testType.label}: ${rec.value} ${rec.testType.unit} (${rec.date})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onEdit) {
                Text("Edit")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDelete) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}
