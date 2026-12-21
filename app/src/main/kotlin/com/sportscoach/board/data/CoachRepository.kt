package com.sportscoach.board.data

import com.sportscoach.board.model.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File

interface CoachRepository {
    val snapshot: StateFlow<CoachBoardSnapshot>

    fun upsertSession(session: TrainingSession)
    fun deleteSession(sessionId: String)
    fun toggleSessionStatus(sessionId: String)

    fun upsertAthlete(athlete: Athlete)
    fun deleteAthlete(athleteId: String)

    fun setAttendance(sessionId: String, athleteId: String, status: AttendanceStatus)
    fun markAllPresent(sessionId: String)

    fun addFitnessRecord(record: FitnessTestRecord)
    fun deleteFitnessRecord(recordId: String)

    fun savePlay(play: TacticalPlay)
    fun deletePlay(playId: String)

    fun resetToSampleData()
}

open class InMemoryCoachRepository(
    initial: CoachBoardSnapshot = SampleCoachData.createInitialSnapshot()
) : CoachRepository {

    protected val _snapshot = MutableStateFlow(initial)
    override val snapshot: StateFlow<CoachBoardSnapshot> = _snapshot.asStateFlow()

    protected open fun onSnapshotUpdated(updated: CoachBoardSnapshot) = Unit

    private inline fun mutate(crossinline block: (CoachBoardSnapshot) -> CoachBoardSnapshot) {
        var latest: CoachBoardSnapshot? = null
        _snapshot.update { current ->
            block(current).also { latest = it }
        }
        latest?.let(::onSnapshotUpdated)
    }

    override fun upsertSession(session: TrainingSession) {
        mutate { current ->
            val exists = current.sessions.any { it.id == session.id }
            val updatedSessions = if (exists) {
                current.sessions.map { if (it.id == session.id) session else it }
            } else {
                listOf(session) + current.sessions
            }
            current.copy(sessions = updatedSessions.sortedByDescending { it.date })
        }
    }

    override fun deleteSession(sessionId: String) {
        mutate { current ->
            current.copy(
                sessions = current.sessions.filterNot { it.id == sessionId },
                attendance = current.attendance.filterNot { it.sessionId == sessionId }
            )
        }
    }

    override fun toggleSessionStatus(sessionId: String) {
        mutate { current ->
            val updated = current.sessions.map { session ->
                if (session.id == sessionId) {
                    val nextStatus = if (session.status == SessionStatus.PLANNED) {
                        SessionStatus.COMPLETED
                    } else {
                        SessionStatus.PLANNED
                    }
                    session.copy(status = nextStatus)
                } else {
                    session
                }
            }
            current.copy(sessions = updated)
        }
    }

    override fun upsertAthlete(athlete: Athlete) {
        mutate { current ->
            val exists = current.athletes.any { it.id == athlete.id }
            val updatedAthletes = if (exists) {
                current.athletes.map { if (it.id == athlete.id) athlete else it }
            } else {
                current.athletes + athlete
            }
            current.copy(athletes = updatedAthletes.sortedBy { it.jerseyNumber })
        }
    }

    override fun deleteAthlete(athleteId: String) {
        mutate { current ->
            current.copy(
                athletes = current.athletes.filterNot { it.id == athleteId },
                attendance = current.attendance.filterNot { it.athleteId == athleteId },
                fitnessRecords = current.fitnessRecords.filterNot { it.athleteId == athleteId }
            )
        }
    }

    override fun setAttendance(sessionId: String, athleteId: String, status: AttendanceStatus) {
        mutate { current ->
            val remaining = current.attendance.filterNot {
                it.sessionId == sessionId && it.athleteId == athleteId
            }
            current.copy(attendance = remaining + AttendanceRecord(sessionId, athleteId, status))
        }
    }

    override fun markAllPresent(sessionId: String) {
        mutate { current ->
            val others = current.attendance.filterNot { it.sessionId == sessionId }
            val allPresent = current.athletes.map { athlete ->
                AttendanceRecord(sessionId, athlete.id, AttendanceStatus.PRESENT)
            }
            current.copy(attendance = others + allPresent)
        }
    }

    override fun addFitnessRecord(record: FitnessTestRecord) {
        mutate { current ->
            current.copy(
                fitnessRecords = (listOf(record) + current.fitnessRecords)
                    .sortedByDescending { it.date }
            )
        }
    }

    override fun deleteFitnessRecord(recordId: String) {
        mutate { current ->
            current.copy(fitnessRecords = current.fitnessRecords.filterNot { it.id == recordId })
        }
    }

    override fun savePlay(play: TacticalPlay) {
        mutate { current ->
            val exists = current.tacticalPlays.any { it.id == play.id }
            val updated = if (exists) {
                current.tacticalPlays.map { if (it.id == play.id) play else it }
            } else {
                listOf(play) + current.tacticalPlays
            }
            current.copy(tacticalPlays = updated)
        }
    }

    override fun deletePlay(playId: String) {
        mutate { current ->
            current.copy(tacticalPlays = current.tacticalPlays.filterNot { it.id == playId })
        }
    }

    override fun resetToSampleData() {
        mutate { SampleCoachData.createInitialSnapshot() }
    }
}

class FileCoachRepository(
    private val storageFile: File,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : InMemoryCoachRepository(loadInitialSnapshot(storageFile)) {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    override fun onSnapshotUpdated(updated: CoachBoardSnapshot) {
        scope.launch {
            runCatching {
                storageFile.parentFile?.mkdirs()
                val jsonText = jsonFormat.encodeToString(CoachBoardSnapshot.serializer(), updated)
                val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
                tempFile.writeText(jsonText)
                if (!tempFile.renameTo(storageFile)) {
                    storageFile.writeText(jsonText)
                    tempFile.delete()
                }
            }
        }
    }

    companion object {
        private val jsonFormat = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        private fun loadInitialSnapshot(file: File): CoachBoardSnapshot {
            if (!file.exists()) {
                val seeded = SampleCoachData.createInitialSnapshot()
                runCatching {
                    file.parentFile?.mkdirs()
                    file.writeText(jsonFormat.encodeToString(CoachBoardSnapshot.serializer(), seeded))
                }
                return seeded
            }
            return runCatching {
                jsonFormat.decodeFromString(CoachBoardSnapshot.serializer(), file.readText())
            }.getOrElse {
                SampleCoachData.createInitialSnapshot()
            }
        }
    }
}
