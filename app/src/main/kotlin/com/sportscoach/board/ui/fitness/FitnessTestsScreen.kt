package com.sportscoach.board.ui.fitness

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sportscoach.board.model.*
import com.sportscoach.board.ui.theme.StatusPresent
import com.sportscoach.board.util.BoardImageExporter
import com.sportscoach.board.util.ScheduleFormatter
import java.util.Locale

@Composable
fun FitnessTestsScreen(
    snapshot: CoachBoardSnapshot,
    onAddFitnessRecord: (athleteId: String, testType: FitnessTestType, value: Double, date: String, notes: String) -> Unit,
    onDeleteFitnessRecord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTest by remember { mutableStateOf(FitnessTestType.SPRINT_40M) }
    var showLogDialog by remember { mutableStateOf(false) }

    val athleteMap = remember(snapshot.athletes) { snapshot.athletes.associateBy { it.id } }

    val recordsForTest = remember(snapshot.fitnessRecords, selectedTest) {
        snapshot.fitnessRecords.filter { it.testType == selectedTest }
    }

    val rankedByAthlete = remember(recordsForTest, selectedTest) {
        val grouped = recordsForTest.groupBy { it.athleteId }
        grouped.entries.mapNotNull { (athleteId, list) ->
            val best = if (selectedTest.higherIsBetter) {
                list.maxByOrNull { it.value }
            } else {
                list.minByOrNull { it.value }
            } ?: return@mapNotNull null

            val sortedByDate = list.sortedByDescending { it.date }
            val latest = sortedByDate.first()
            val previous = sortedByDate.getOrNull(1)
            val delta = previous?.let { latest.value - it.value }
            Triple(athleteId, best, delta)
        }.sortedWith { a, b ->
            if (selectedTest.higherIsBetter) b.second.value.compareTo(a.second.value)
            else a.second.value.compareTo(b.second.value)
        }
    }

    val teamAverage = remember(rankedByAthlete) {
        if (rankedByAthlete.isEmpty()) null
        else rankedByAthlete.map { it.second.value }.average()
    }

    val teamBest = rankedByAthlete.firstOrNull()?.second?.value

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showLogDialog = true },
                icon = { Icon(Icons.Rounded.AddChart, contentDescription = "Log Fitness Test") },
                text = { Text("Log Test") },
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FitnessTestType.entries) { testType ->
                        FilterChip(
                            selected = selectedTest == testType,
                            onClick = { selectedTest = testType },
                            label = { Text(testType.label) }
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    selectedTest.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    if (selectedTest.higherIsBetter) "Higher score is better (${selectedTest.unit})"
                                    else "Faster / lower time is better (${selectedTest.unit})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                )
                            }

                            FilledTonalButton(
                                onClick = {
                                    val summary = ScheduleFormatter.formatFitnessSummary(
                                        selectedTest,
                                        snapshot.athletes,
                                        snapshot.fitnessRecords
                                    )
                                    BoardImageExporter.shareText(
                                        context,
                                        "Fitness Benchmark: ${selectedTest.label}",
                                        summary
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatBox(
                                label = "Team Best",
                                value = teamBest?.let { "${formatMetric(it)} ${selectedTest.unit}" } ?: "--",
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatBox(
                                label = "Squad Avg",
                                value = teamAverage?.let { "${formatMetric(it)} ${selectedTest.unit}" } ?: "--",
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatBox(
                                label = "Logs",
                                value = recordsForTest.size.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Personal Bests Leaderboard",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (rankedByAthlete.isEmpty()) {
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
                            Text("No results logged for ${selectedTest.label} yet.")
                        }
                    }
                }
            } else {
                items(rankedByAthlete.indices.toList(), key = { idx -> rankedByAthlete[idx].first }) { index ->
                    val (athleteId, bestRecord, delta) = rankedByAthlete[index]
                    val athlete = athleteMap[athleteId]
                    val improved = delta != null && (
                        (selectedTest.higherIsBetter && delta > 0.0) ||
                            (!selectedTest.higherIsBetter && delta < 0.0)
                        )

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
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
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index == 0) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${index + 1}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (index == 0) MaterialTheme.colorScheme.onSecondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    athlete?.let { "#${it.jerseyNumber} ${it.name}" } ?: "Athlete",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "PB on ${bestRecord.date}" +
                                        if (bestRecord.notes.isNotBlank()) " · ${bestRecord.notes}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${formatMetric(bestRecord.value)} ${selectedTest.unit}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (delta != null && delta != 0.0) {
                                    val sign = if (delta > 0) "+" else ""
                                    Text(
                                        "$sign${formatMetric(delta)} ${selectedTest.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (improved) StatusPresent else MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (recordsForTest.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Recent Test History",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(recordsForTest, key = { it.id }) { record ->
                    val athlete = athleteMap[record.athleteId]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${athlete?.name ?: "Athlete"} — ${formatMetric(record.value)} ${record.testType.unit}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    record.date + if (record.notes.isNotBlank()) " · ${record.notes}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteFitnessRecord(record.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete Test Entry",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        LogFitnessTestDialog(
            athletes = snapshot.athletes,
            initialTestType = selectedTest,
            onDismiss = { showLogDialog = false },
            onSave = { athleteId, testType, value, date, notes ->
                selectedTest = testType
                onAddFitnessRecord(athleteId, testType, value, date, notes)
                showLogDialog = false
            }
        )
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.tertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LogFitnessTestDialog(
    athletes: List<Athlete>,
    initialTestType: FitnessTestType,
    onDismiss: () -> Unit,
    onSave: (athleteId: String, testType: FitnessTestType, value: Double, date: String, notes: String) -> Unit
) {
    var selectedAthlete by remember { mutableStateOf(athletes.firstOrNull()) }
    var selectedTest by remember { mutableStateOf(initialTestType) }
    var valueText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(ScheduleFormatter.todayIsoDate()) }
    var notesText by remember { mutableStateOf("") }
    var showAthleteMenu by remember { mutableStateOf(false) }
    var showTestMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Fitness Test", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (athletes.isEmpty()) {
                    Text("Please add an athlete in the Attendance tab first.")
                } else {
                    Box {
                        OutlinedButton(
                            onClick = { showAthleteMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                selectedAthlete?.let { "#${it.jerseyNumber} ${it.name}" } ?: "Select Athlete",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showAthleteMenu,
                            onDismissRequest = { showAthleteMenu = false }
                        ) {
                            athletes.forEach { athlete ->
                                DropdownMenuItem(
                                    text = { Text("#${athlete.jerseyNumber} ${athlete.name}") },
                                    onClick = {
                                        selectedAthlete = athlete
                                        showAthleteMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        OutlinedButton(
                            onClick = { showTestMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "${selectedTest.label} (${selectedTest.unit})",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showTestMenu,
                            onDismissRequest = { showTestMenu = false }
                        ) {
                            FitnessTestType.entries.forEach { test ->
                                DropdownMenuItem(
                                    text = { Text("${test.label} (${test.unit})") },
                                    onClick = {
                                        selectedTest = test
                                        showTestMenu = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text("Score (${selectedTest.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedAthlete != null && valueText.toDoubleOrNull() != null,
                onClick = {
                    val ath = selectedAthlete ?: return@Button
                    val value = valueText.toDoubleOrNull() ?: return@Button
                    onSave(
                        ath.id,
                        selectedTest,
                        value,
                        dateText.trim().ifEmpty { ScheduleFormatter.todayIsoDate() },
                        notesText.trim()
                    )
                }
            ) {
                Text("Save Result")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatMetric(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}
