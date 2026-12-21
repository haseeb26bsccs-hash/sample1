package com.sportscoach.board.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.sportscoach.board.data.CoachRepository
import com.sportscoach.board.model.*
import com.sportscoach.board.util.ScheduleFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class CoachTab(val label: String) {
    SESSIONS("Sessions"),
    BOARD("Tactics"),
    ROSTER("Attendance"),
    FITNESS("Fitness")
}

data class TacticalBoardState(
    val activePlayId: String? = null,
    val playName: String = "Untitled Play",
    val sport: SportType = SportType.SOCCER,
    val notes: String = "",
    val selectedTool: DrawingToolType = DrawingToolType.ARROW,
    val selectedColorHex: Long = 0xFFFBBF24,
    val tokens: List<BoardToken> = emptyList(),
    val strokes: List<TacticalStroke> = emptyList()
)

class CoachBoardViewModel(
    private val repository: CoachRepository
) : ViewModel() {

    val snapshot: StateFlow<CoachBoardSnapshot> = repository.snapshot

    private val _selectedTab = MutableStateFlow(CoachTab.SESSIONS)
    val selectedTab: StateFlow<CoachTab> = _selectedTab.asStateFlow()

    private val _selectedSessionIdForAttendance = MutableStateFlow<String?>(
        snapshot.value.sessions.firstOrNull { it.status == SessionStatus.PLANNED }?.id
            ?: snapshot.value.sessions.firstOrNull()?.id
    )
    val selectedSessionIdForAttendance: StateFlow<String?> =
        _selectedSessionIdForAttendance.asStateFlow()

    private val _boardState = MutableStateFlow(createInitialBoardState())
    val boardState: StateFlow<TacticalBoardState> = _boardState.asStateFlow()

    private fun createInitialBoardState(): TacticalBoardState {
        val firstPlay = snapshot.value.tacticalPlays.firstOrNull()
        return if (firstPlay != null) {
            TacticalBoardState(
                activePlayId = firstPlay.id,
                playName = firstPlay.name,
                sport = firstPlay.sport,
                notes = firstPlay.notes,
                tokens = firstPlay.tokens,
                strokes = firstPlay.strokes
            )
        } else {
            TacticalBoardState(tokens = defaultFormationTokens(SportType.SOCCER, "4-3-3"))
        }
    }

    fun selectTab(tab: CoachTab) {
        _selectedTab.value = tab
    }

    fun openAttendanceForSession(sessionId: String) {
        _selectedSessionIdForAttendance.value = sessionId
        _selectedTab.value = CoachTab.ROSTER
    }

    fun selectAttendanceSession(sessionId: String) {
        _selectedSessionIdForAttendance.value = sessionId
    }

    fun openBoardForSport(sport: SportType) {
        _boardState.update { it.copy(sport = sport) }
        _selectedTab.value = CoachTab.BOARD
    }

    // --- Session Actions ---

    fun saveSession(session: TrainingSession) {
        repository.upsertSession(session)
        if (_selectedSessionIdForAttendance.value == null) {
            _selectedSessionIdForAttendance.value = session.id
        }
    }

    fun deleteSession(sessionId: String) {
        repository.deleteSession(sessionId)
        if (_selectedSessionIdForAttendance.value == sessionId) {
            _selectedSessionIdForAttendance.value = snapshot.value.sessions.firstOrNull()?.id
        }
    }

    fun toggleSessionStatus(sessionId: String) {
        repository.toggleSessionStatus(sessionId)
    }

    // --- Athlete & Attendance Actions ---

    fun saveAthlete(athlete: Athlete) {
        repository.upsertAthlete(athlete)
    }

    fun deleteAthlete(athleteId: String) {
        repository.deleteAthlete(athleteId)
    }

    fun setAttendance(sessionId: String, athleteId: String, status: AttendanceStatus) {
        repository.setAttendance(sessionId, athleteId, status)
    }

    fun markAllPresent(sessionId: String) {
        repository.markAllPresent(sessionId)
    }

    // --- Fitness Actions ---

    fun addFitnessRecord(
        athleteId: String,
        testType: FitnessTestType,
        value: Double,
        date: String,
        notes: String
    ) {
        repository.addFitnessRecord(
            FitnessTestRecord(
                id = "fit_${UUID.randomUUID().toString().take(8)}",
                athleteId = athleteId,
                testType = testType,
                value = value,
                date = date,
                notes = notes
            )
        )
    }

    fun deleteFitnessRecord(recordId: String) {
        repository.deleteFitnessRecord(recordId)
    }

    // --- Tactical Board Actions ---

    fun setBoardSport(sport: SportType) {
        _boardState.update { it.copy(sport = sport) }
    }

    fun setDrawingTool(tool: DrawingToolType) {
        _boardState.update { it.copy(selectedTool = tool) }
    }

    fun setDrawingColor(colorHex: Long) {
        _boardState.update { it.copy(selectedColorHex = colorHex) }
    }

    fun addStroke(points: List<NormalizedPoint>) {
        val state = _boardState.value
        if (points.size < 2) return
        if (state.selectedTool == DrawingToolType.MOVE || state.selectedTool == DrawingToolType.ERASER) return
        val finalPoints = if (state.selectedTool == DrawingToolType.ARROW) {
            listOf(points.first(), points.last())
        } else {
            points
        }
        val stroke = TacticalStroke(
            id = "stk_${UUID.randomUUID().toString().take(8)}",
            tool = state.selectedTool,
            colorHex = state.selectedColorHex,
            strokeWidth = 7f,
            points = finalPoints
        )
        _boardState.update { it.copy(strokes = it.strokes + stroke) }
    }

    fun eraseStrokesNear(point: NormalizedPoint, radius: Float = 0.05f) {
        _boardState.update { state ->
            val remaining = state.strokes.filterNot { stroke ->
                stroke.points.any { pt ->
                    val dx = pt.x - point.x
                    val dy = pt.y - point.y
                    (dx * dx + dy * dy) <= radius * radius
                }
            }
            state.copy(strokes = remaining)
        }
    }

    fun moveToken(tokenId: String, newX: Float, newY: Float) {
        val clampedX = newX.coerceIn(0.04f, 0.96f)
        val clampedY = newY.coerceIn(0.04f, 0.96f)
        _boardState.update { state ->
            state.copy(
                tokens = state.tokens.map { token ->
                    if (token.id == tokenId) token.copy(x = clampedX, y = clampedY) else token
                }
            )
        }
    }

    fun addBoardToken(type: TokenType) {
        _boardState.update { state ->
            val existingCount = state.tokens.count { it.type == type }
            val label = when (type) {
                TokenType.HOME_PLAYER -> (existingCount + 1).toString()
                TokenType.AWAY_PLAYER -> "A${existingCount + 1}"
                TokenType.BALL -> ""
                TokenType.CONE -> ""
            }
            val offset = (existingCount % 5) * 0.06f
            val token = BoardToken(
                id = "tok_${UUID.randomUUID().toString().take(8)}",
                type = type,
                label = label,
                x = (0.38f + offset).coerceIn(0.1f, 0.9f),
                y = 0.50f
            )
            state.copy(
                tokens = state.tokens + token,
                selectedTool = DrawingToolType.MOVE
            )
        }
    }

    fun removeBoardToken(tokenId: String) {
        _boardState.update { state ->
            state.copy(tokens = state.tokens.filterNot { it.id == tokenId })
        }
    }

    fun undoLastStroke() {
        _boardState.update { state ->
            if (state.strokes.isEmpty()) state
            else state.copy(strokes = state.strokes.dropLast(1))
        }
    }

    fun clearStrokes() {
        _boardState.update { it.copy(strokes = emptyList()) }
    }

    fun applyFormationPreset(presetName: String) {
        val sport = when (presetName) {
            "5-Out", "2-3 Zone" -> SportType.BASKETBALL
            "Agility Grid" -> SportType.CONDITIONING
            else -> SportType.SOCCER
        }
        _boardState.update { state ->
            state.copy(
                sport = sport,
                tokens = defaultFormationTokens(sport, presetName),
                selectedTool = DrawingToolType.MOVE
            )
        }
    }

    fun newBlankBoard() {
        _boardState.update { state ->
            TacticalBoardState(
                activePlayId = null,
                playName = "New Tactical Play",
                sport = state.sport,
                notes = "",
                selectedTool = DrawingToolType.ARROW,
                selectedColorHex = state.selectedColorHex,
                tokens = listOf(BoardToken("ball_1", TokenType.BALL, "", 0.50f, 0.50f)),
                strokes = emptyList()
            )
        }
    }

    fun saveCurrentPlay(name: String, notes: String, saveAsNew: Boolean) {
        val state = _boardState.value
        val playId = if (saveAsNew || state.activePlayId == null) {
            "play_${UUID.randomUUID().toString().take(8)}"
        } else {
            state.activePlayId
        }
        val play = TacticalPlay(
            id = playId,
            name = name.trim().ifEmpty { "Untitled Play" },
            sport = state.sport,
            notes = notes.trim(),
            tokens = state.tokens,
            strokes = state.strokes,
            updatedAt = ScheduleFormatter.todayIsoDate()
        )
        repository.savePlay(play)
        _boardState.update {
            it.copy(activePlayId = play.id, playName = play.name, notes = play.notes)
        }
    }

    fun loadPlay(play: TacticalPlay) {
        _boardState.value = TacticalBoardState(
            activePlayId = play.id,
            playName = play.name,
            sport = play.sport,
            notes = play.notes,
            selectedTool = DrawingToolType.MOVE,
            tokens = play.tokens,
            strokes = play.strokes
        )
    }

    fun deletePlay(playId: String) {
        repository.deletePlay(playId)
        if (_boardState.value.activePlayId == playId) {
            _boardState.update { it.copy(activePlayId = null) }
        }
    }

    fun currentPlaySnapshot(): TacticalPlay {
        val state = _boardState.value
        return TacticalPlay(
            id = state.activePlayId ?: "preview",
            name = state.playName,
            sport = state.sport,
            notes = state.notes,
            tokens = state.tokens,
            strokes = state.strokes,
            updatedAt = ScheduleFormatter.todayIsoDate()
        )
    }

    private fun defaultFormationTokens(sport: SportType, preset: String): List<BoardToken> {
        return when (preset) {
            "4-4-2" -> listOf(
                BoardToken("f1", TokenType.HOME_PLAYER, "1", 0.50f, 0.90f),
                BoardToken("f2", TokenType.HOME_PLAYER, "2", 0.82f, 0.72f),
                BoardToken("f3", TokenType.HOME_PLAYER, "4", 0.61f, 0.75f),
                BoardToken("f4", TokenType.HOME_PLAYER, "5", 0.39f, 0.75f),
                BoardToken("f5", TokenType.HOME_PLAYER, "3", 0.18f, 0.72f),
                BoardToken("f6", TokenType.HOME_PLAYER, "7", 0.82f, 0.50f),
                BoardToken("f7", TokenType.HOME_PLAYER, "6", 0.60f, 0.53f),
                BoardToken("f8", TokenType.HOME_PLAYER, "8", 0.40f, 0.53f),
                BoardToken("f9", TokenType.HOME_PLAYER, "11", 0.18f, 0.50f),
                BoardToken("f10", TokenType.HOME_PLAYER, "9", 0.60f, 0.28f),
                BoardToken("f11", TokenType.HOME_PLAYER, "10", 0.40f, 0.28f),
                BoardToken("f12", TokenType.BALL, "", 0.50f, 0.50f)
            )
            "3-5-2" -> listOf(
                BoardToken("f1", TokenType.HOME_PLAYER, "1", 0.50f, 0.90f),
                BoardToken("f2", TokenType.HOME_PLAYER, "4", 0.70f, 0.74f),
                BoardToken("f3", TokenType.HOME_PLAYER, "5", 0.50f, 0.77f),
                BoardToken("f4", TokenType.HOME_PLAYER, "6", 0.30f, 0.74f),
                BoardToken("f5", TokenType.HOME_PLAYER, "2", 0.86f, 0.52f),
                BoardToken("f6", TokenType.HOME_PLAYER, "8", 0.66f, 0.55f),
                BoardToken("f7", TokenType.HOME_PLAYER, "10", 0.50f, 0.46f),
                BoardToken("f8", TokenType.HOME_PLAYER, "7", 0.34f, 0.55f),
                BoardToken("f9", TokenType.HOME_PLAYER, "3", 0.14f, 0.52f),
                BoardToken("f10", TokenType.HOME_PLAYER, "9", 0.60f, 0.26f),
                BoardToken("f11", TokenType.HOME_PLAYER, "11", 0.40f, 0.26f),
                BoardToken("f12", TokenType.BALL, "", 0.50f, 0.50f)
            )
            "5-Out" -> listOf(
                BoardToken("b1", TokenType.HOME_PLAYER, "1", 0.50f, 0.42f),
                BoardToken("b2", TokenType.HOME_PLAYER, "2", 0.18f, 0.34f),
                BoardToken("b3", TokenType.HOME_PLAYER, "3", 0.82f, 0.34f),
                BoardToken("b4", TokenType.HOME_PLAYER, "4", 0.14f, 0.14f),
                BoardToken("b5", TokenType.HOME_PLAYER, "5", 0.86f, 0.14f),
                BoardToken("b6", TokenType.BALL, "", 0.53f, 0.40f)
            )
            "2-3 Zone" -> listOf(
                BoardToken("z1", TokenType.HOME_PLAYER, "1", 0.36f, 0.32f),
                BoardToken("z2", TokenType.HOME_PLAYER, "2", 0.64f, 0.32f),
                BoardToken("z3", TokenType.HOME_PLAYER, "3", 0.20f, 0.17f),
                BoardToken("z4", TokenType.HOME_PLAYER, "5", 0.50f, 0.15f),
                BoardToken("z5", TokenType.HOME_PLAYER, "4", 0.80f, 0.17f),
                BoardToken("z6", TokenType.BALL, "", 0.50f, 0.46f)
            )
            "Agility Grid" -> listOf(
                BoardToken("c1", TokenType.CONE, "", 0.25f, 0.25f),
                BoardToken("c2", TokenType.CONE, "", 0.75f, 0.25f),
                BoardToken("c3", TokenType.CONE, "", 0.50f, 0.50f),
                BoardToken("c4", TokenType.CONE, "", 0.25f, 0.75f),
                BoardToken("c5", TokenType.CONE, "", 0.75f, 0.75f),
                BoardToken("c6", TokenType.HOME_PLAYER, "1", 0.25f, 0.85f),
                BoardToken("c7", TokenType.HOME_PLAYER, "2", 0.75f, 0.85f)
            )
            else -> listOf( // 4-3-3
                BoardToken("f1", TokenType.HOME_PLAYER, "1", 0.50f, 0.90f),
                BoardToken("f2", TokenType.HOME_PLAYER, "2", 0.82f, 0.72f),
                BoardToken("f3", TokenType.HOME_PLAYER, "4", 0.61f, 0.75f),
                BoardToken("f4", TokenType.HOME_PLAYER, "5", 0.39f, 0.75f),
                BoardToken("f5", TokenType.HOME_PLAYER, "3", 0.18f, 0.72f),
                BoardToken("f6", TokenType.HOME_PLAYER, "6", 0.50f, 0.58f),
                BoardToken("f7", TokenType.HOME_PLAYER, "8", 0.32f, 0.48f),
                BoardToken("f8", TokenType.HOME_PLAYER, "10", 0.68f, 0.48f),
                BoardToken("f9", TokenType.HOME_PLAYER, "7", 0.80f, 0.28f),
                BoardToken("f10", TokenType.HOME_PLAYER, "9", 0.50f, 0.24f),
                BoardToken("f11", TokenType.HOME_PLAYER, "11", 0.20f, 0.28f),
                BoardToken("f12", TokenType.BALL, "", 0.50f, 0.50f)
            )
        }
    }

    class Factory(private val repository: CoachRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CoachBoardViewModel(repository) as T
        }
    }
}
