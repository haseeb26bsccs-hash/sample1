package com.sportscoach.board.model

import kotlinx.serialization.Serializable

@Serializable
enum class SportType(val label: String) {
    SOCCER("Soccer"),
    BASKETBALL("Basketball"),
    CONDITIONING("Conditioning")
}

@Serializable
enum class SessionStatus(val label: String) {
    PLANNED("Planned"),
    COMPLETED("Completed")
}

@Serializable
data class DrillItem(
    val id: String,
    val name: String,
    val durationMinutes: Int,
    val notes: String = ""
)

@Serializable
data class TrainingSession(
    val id: String,
    val title: String,
    val sport: SportType,
    val date: String,
    val startTime: String,
    val location: String,
    val focusArea: String,
    val drills: List<DrillItem>,
    val coachNotes: String = "",
    val status: SessionStatus = SessionStatus.PLANNED
) {
    val totalMinutes: Int
        get() = drills.sumOf { it.durationMinutes }
}

@Serializable
data class Athlete(
    val id: String,
    val name: String,
    val jerseyNumber: Int,
    val position: String,
    val squadGroup: String = "First Team"
)

@Serializable
enum class AttendanceStatus(val label: String, val shortLabel: String) {
    PRESENT("Present", "P"),
    LATE("Late", "L"),
    ABSENT("Absent", "A"),
    EXCUSED("Excused", "E")
}

@Serializable
data class AttendanceRecord(
    val sessionId: String,
    val athleteId: String,
    val status: AttendanceStatus
)

@Serializable
enum class FitnessTestType(
    val label: String,
    val unit: String,
    val higherIsBetter: Boolean
) {
    SPRINT_40M("40m Sprint", "s", false),
    BEEP_TEST("Yo-Yo / Beep Test", "lvl", true),
    VERTICAL_JUMP("Vertical Jump", "cm", true),
    PUSH_UPS_1MIN("1-Min Push-Ups", "reps", true),
    COOPER_RUN("Cooper 12-Min Run", "m", true)
}

@Serializable
data class FitnessTestRecord(
    val id: String,
    val athleteId: String,
    val testType: FitnessTestType,
    val value: Double,
    val date: String,
    val notes: String = ""
)

@Serializable
enum class DrawingToolType(val label: String) {
    MOVE("Move"),
    PEN("Pen"),
    ARROW("Arrow"),
    DASHED("Pass"),
    ERASER("Eraser")
}

@Serializable
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

@Serializable
data class TacticalStroke(
    val id: String,
    val tool: DrawingToolType,
    val colorHex: Long,
    val strokeWidth: Float = 6f,
    val points: List<NormalizedPoint>
)

@Serializable
enum class TokenType(val label: String) {
    HOME_PLAYER("Home"),
    AWAY_PLAYER("Away"),
    BALL("Ball"),
    CONE("Cone")
}

@Serializable
data class BoardToken(
    val id: String,
    val type: TokenType,
    val label: String,
    val x: Float,
    val y: Float
)

@Serializable
data class TacticalPlay(
    val id: String,
    val name: String,
    val sport: SportType,
    val notes: String,
    val tokens: List<BoardToken>,
    val strokes: List<TacticalStroke>,
    val updatedAt: String
)

@Serializable
data class CoachBoardSnapshot(
    val sessions: List<TrainingSession> = emptyList(),
    val athletes: List<Athlete> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val fitnessRecords: List<FitnessTestRecord> = emptyList(),
    val tacticalPlays: List<TacticalPlay> = emptyList()
)
