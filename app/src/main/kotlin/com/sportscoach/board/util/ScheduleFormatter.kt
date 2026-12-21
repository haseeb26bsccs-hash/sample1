package com.sportscoach.board.util

import com.sportscoach.board.model.Athlete
import com.sportscoach.board.model.FitnessTestRecord
import com.sportscoach.board.model.FitnessTestType
import com.sportscoach.board.model.SessionStatus
import com.sportscoach.board.model.TrainingSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScheduleFormatter {

    fun todayIsoDate(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    fun formatSessionForSharing(session: TrainingSession): String {
        val builder = StringBuilder()
        builder.appendLine("TRAINING SCHEDULE - ${session.title}")
        builder.appendLine("Sport: ${session.sport.label} | Status: ${session.status.label}")
        builder.appendLine("Date: ${session.date} at ${session.startTime}")
        builder.appendLine("Location: ${session.location}")
        builder.appendLine("Focus: ${session.focusArea}")
        builder.appendLine("Total Duration: ${session.totalMinutes} min")
        builder.appendLine()
        builder.appendLine("Session Plan:")
        if (session.drills.isEmpty()) {
            builder.appendLine("- Drills TBD by coaching staff")
        } else {
            session.drills.forEachIndexed { index, drill ->
                val noteSuffix = if (drill.notes.isNotBlank()) " (${drill.notes})" else ""
                builder.appendLine("${index + 1}. ${drill.name} - ${drill.durationMinutes} min$noteSuffix")
            }
        }
        if (session.coachNotes.isNotBlank()) {
            builder.appendLine()
            builder.appendLine("Coach Notes: ${session.coachNotes}")
        }
        builder.appendLine()
        builder.append("Sent via SportsCoach Board")
        return builder.toString()
    }

    fun formatWeeklySchedule(sessions: List<TrainingSession>): String {
        val planned = sessions.filter { it.status == SessionStatus.PLANNED }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
        val targetList = planned.ifEmpty { sessions.sortedWith(compareBy({ it.date }, { it.startTime })) }

        val builder = StringBuilder()
        builder.appendLine("TEAM TRAINING SCHEDULE")
        builder.appendLine("======================")
        if (targetList.isEmpty()) {
            builder.appendLine("No sessions scheduled yet.")
        } else {
            targetList.forEachIndexed { index, session ->
                builder.appendLine()
                builder.appendLine("${index + 1}) ${session.date} at ${session.startTime} - ${session.title}")
                builder.appendLine("   Where: ${session.location}")
                builder.appendLine("   Focus: ${session.focusArea} (${session.totalMinutes} min)")
                if (session.coachNotes.isNotBlank()) {
                    builder.appendLine("   Note: ${session.coachNotes}")
                }
            }
        }
        builder.appendLine()
        builder.append("Please confirm attendance with your coach. Sent via SportsCoach Board")
        return builder.toString()
    }

    fun formatFitnessSummary(
        testType: FitnessTestType,
        athletes: List<Athlete>,
        records: List<FitnessTestRecord>
    ): String {
        val athleteMap = athletes.associateBy { it.id }
        val filtered = records.filter { it.testType == testType }
        val sorted = if (testType.higherIsBetter) {
            filtered.sortedByDescending { it.value }
        } else {
            filtered.sortedBy { it.value }
        }
        val bestByAthlete = sorted.distinctBy { it.athleteId }

        val builder = StringBuilder()
        builder.appendLine("FITNESS BENCHMARK: ${testType.label}")
        builder.appendLine("---------------------------------")
        if (bestByAthlete.isEmpty()) {
            builder.appendLine("No test results recorded yet.")
        } else {
            bestByAthlete.forEachIndexed { index, record ->
                val athlete = athleteMap[record.athleteId]
                val name = athlete?.let { "#${it.jerseyNumber} ${it.name}" } ?: "Athlete"
                builder.appendLine("${index + 1}. $name: ${record.value} ${testType.unit} (${record.date})")
            }
        }
        builder.appendLine()
        builder.append("Sent via SportsCoach Board")
        return builder.toString()
    }
}
