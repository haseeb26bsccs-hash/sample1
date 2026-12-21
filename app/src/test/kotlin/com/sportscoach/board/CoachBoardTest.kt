package com.sportscoach.board

import com.sportscoach.board.data.FileCoachRepository
import com.sportscoach.board.data.InMemoryCoachRepository
import com.sportscoach.board.model.*
import com.sportscoach.board.ui.CoachBoardViewModel
import com.sportscoach.board.ui.CoachTab
import com.sportscoach.board.util.ScheduleFormatter
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class CoachBoardTest {

    @Test
    fun repository_seededWithInitialData() {
        val repo = InMemoryCoachRepository()
        val snap = repo.snapshot.value
        assertTrue(snap.sessions.isNotEmpty())
        assertTrue(snap.athletes.isNotEmpty())
        assertTrue(snap.tacticalPlays.isNotEmpty())
        assertTrue(snap.fitnessRecords.isNotEmpty())
    }

    @Test
    fun viewModel_createsAndTogglesTrainingSession() {
        val repo = InMemoryCoachRepository()
        val vm = CoachBoardViewModel(repo)
        val initialCount = vm.snapshot.value.sessions.size

        val session = TrainingSession(
            id = "ses_test",
            title = "Transition Finishing",
            sport = SportType.SOCCER,
            date = "2026-12-22",
            startTime = "18:00",
            location = "Pitch C",
            focusArea = "Counter Attacks",
            drills = listOf(DrillItem("d1", "3v2 Finish", 20)),
            coachNotes = "Bring bibs"
        )
        vm.saveSession(session)
        assertEquals(initialCount + 1, vm.snapshot.value.sessions.size)

        vm.toggleSessionStatus("ses_test")
        val updated = vm.snapshot.value.sessions.first { it.id == "ses_test" }
        assertEquals(SessionStatus.COMPLETED, updated.status)
    }

    @Test
    fun viewModel_attendanceAndFitnessTrackingWork() {
        val repo = InMemoryCoachRepository()
        val vm = CoachBoardViewModel(repo)
        val sessionId = vm.snapshot.value.sessions.first().id
        val athleteId = vm.snapshot.value.athletes.first().id

        vm.markAllPresent(sessionId)
        val recordsForSession = vm.snapshot.value.attendance.filter { it.sessionId == sessionId }
        assertEquals(vm.snapshot.value.athletes.size, recordsForSession.size)
        assertTrue(recordsForSession.all { it.status == AttendanceStatus.PRESENT })

        vm.setAttendance(sessionId, athleteId, AttendanceStatus.LATE)
        val updatedRecord = vm.snapshot.value.attendance.first {
            it.sessionId == sessionId && it.athleteId == athleteId
        }
        assertEquals(AttendanceStatus.LATE, updatedRecord.status)

        val beforeFitnessCount = vm.snapshot.value.fitnessRecords.size
        vm.addFitnessRecord(athleteId, FitnessTestType.VERTICAL_JUMP, 68.5, "2026-12-18", "Peak jump")
        assertEquals(beforeFitnessCount + 1, vm.snapshot.value.fitnessRecords.size)
    }

    @Test
    fun viewModel_tacticalBoardDrawingMoveAndSavePlay() {
        val repo = InMemoryCoachRepository()
        val vm = CoachBoardViewModel(repo)

        vm.newBlankBoard()
        vm.setDrawingTool(DrawingToolType.ARROW)
        vm.addStroke(
            listOf(
                NormalizedPoint(0.2f, 0.2f),
                NormalizedPoint(0.5f, 0.4f),
                NormalizedPoint(0.8f, 0.6f)
            )
        )
        assertEquals(1, vm.boardState.value.strokes.size)
        // Arrow simplifies to start and end points
        assertEquals(2, vm.boardState.value.strokes.first().points.size)

        vm.addBoardToken(TokenType.HOME_PLAYER)
        val addedToken = vm.boardState.value.tokens.last()
        vm.moveToken(addedToken.id, 0.77f, 0.33f)
        val movedToken = vm.boardState.value.tokens.first { it.id == addedToken.id }
        assertEquals(0.77f, movedToken.x, 0.001f)
        assertEquals(0.33f, movedToken.y, 0.001f)

        val playsBefore = vm.snapshot.value.tacticalPlays.size
        vm.saveCurrentPlay("Wing Overload", "Overlap on weak side", saveAsNew = true)
        assertEquals(playsBefore + 1, vm.snapshot.value.tacticalPlays.size)
        assertTrue(vm.snapshot.value.tacticalPlays.any { it.name == "Wing Overload" })

        vm.openAttendanceForSession(vm.snapshot.value.sessions.first().id)
        assertEquals(CoachTab.ROSTER, vm.selectedTab.value)
    }

    @Test
    fun fileCoachRepository_persistsAndReloadsJson() {
        val tempDir = createTempDirectory(prefix = "coach_repo_test").toFile()
        try {
            val file = File(tempDir, "coach.json")
            val repo1 = FileCoachRepository(file)
            repo1.upsertAthlete(Athlete("ath_99", "Samir Vance", 22, "GK", "First Team"))
            // Wait briefly for IO coroutine
            Thread.sleep(250)

            val repo2 = FileCoachRepository(file)
            assertTrue(repo2.snapshot.value.athletes.any { it.id == "ath_99" && it.name == "Samir Vance" })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun scheduleFormatter_formatsSessionAndWeeklySchedule() {
        val session = TrainingSession(
            id = "s1",
            title = "Speed & Agility",
            sport = SportType.CONDITIONING,
            date = "2026-12-20",
            startTime = "17:00",
            location = "Track 1",
            focusArea = "Acceleration",
            drills = listOf(DrillItem("d1", "10m Starts", 15, "3 sets")),
            coachNotes = "Hydrate well"
        )
        val formatted = ScheduleFormatter.formatSessionForSharing(session)
        assertTrue(formatted.contains("Speed & Agility"))
        assertTrue(formatted.contains("10m Starts - 15 min"))
        assertTrue(formatted.contains("Track 1"))
        assertTrue(formatted.contains("Hydrate well"))

        val weekly = ScheduleFormatter.formatWeeklySchedule(listOf(session))
        assertTrue(weekly.contains("TEAM TRAINING SCHEDULE"))
        assertTrue(weekly.contains("2026-12-20 at 17:00"))
    }
}
