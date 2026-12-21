package com.sportscoach.board.data

import com.sportscoach.board.model.*

object SampleCoachData {
    fun createInitialSnapshot(): CoachBoardSnapshot {
        val athletes = listOf(
            Athlete("ath_1", "Marcus Alvarez", 10, "CAM", "First Team"),
            Athlete("ath_2", "Devon Brooks", 9, "ST", "First Team"),
            Athlete("ath_3", "Liam Chen", 4, "CB", "First Team"),
            Athlete("ath_4", "Mateo Silva", 8, "CM", "First Team"),
            Athlete("ath_5", "Noah Patel", 1, "GK", "First Team"),
            Athlete("ath_6", "Ethan Walker", 7, "RW", "First Team"),
            Athlete("ath_7", "Lucas Meyer", 3, "LB", "First Team"),
            Athlete("ath_8", "Jayden Cole", 11, "LW", "First Team"),
            Athlete("ath_9", "Tariq Hassan", 6, "CDM", "U21 Reserve"),
            Athlete("ath_10", "Owen Murphy", 2, "RB", "U21 Reserve")
        )

        val sessions = listOf(
            TrainingSession(
                id = "ses_1",
                title = "High Press & Quick Transitions",
                sport = SportType.SOCCER,
                date = "2026-12-19",
                startTime = "17:30",
                location = "Pitch A - North Stadium",
                focusArea = "Pressing Triggers & Counter-Attacking",
                drills = listOf(
                    DrillItem("d1", "Dynamic Mobility & Ball Mastery", 15, "Cones at 5m intervals, two-touch tempo"),
                    DrillItem("d2", "4v2 Rondo Pressing Traps", 20, "Switch play in 3 passes max"),
                    DrillItem("d3", "6v6+2 Transitional Half-Pitch", 30, "8-second rule to finish after winning ball"),
                    DrillItem("d4", "Cooldown & Static Stretch", 10, "Hamstrings, hip flexors, hydration")
                ),
                coachNotes = "Bring both turf boots and GPS pods. Arrive 15 min early for taping.",
                status = SessionStatus.PLANNED
            ),
            TrainingSession(
                id = "ses_2",
                title = "Set-Piece Attacking & Finishing",
                sport = SportType.SOCCER,
                date = "2026-12-21",
                startTime = "18:00",
                location = "Pitch B - Main Turf",
                focusArea = "Corner Overloads & Box Runs",
                drills = listOf(
                    DrillItem("d5", "Passing Triangle Activation", 15, "Sharp first touch away from pressure"),
                    DrillItem("d6", "Near-Post Corner Routine", 25, "Screen on GK + late edge-of-box runner"),
                    DrillItem("d7", "Crosses & One-Touch Finishing", 25, "Overlapping fullbacks from both wings"),
                    DrillItem("d8", "Recovery & Debrief", 10, "Review tactical clips")
                ),
                coachNotes = "Focus on timing runs rather than early sprints.",
                status = SessionStatus.PLANNED
            ),
            TrainingSession(
                id = "ses_3",
                title = "Pre-Match Conditioning & Agility",
                sport = SportType.CONDITIONING,
                date = "2026-12-16",
                startTime = "16:30",
                location = "Performance Track",
                focusArea = "RSA (Repeated Sprint Ability) & Deceleration",
                drills = listOf(
                    DrillItem("d9", "Plyometric Hurdles Warmup", 15, "Focus on soft landings"),
                    DrillItem("d10", "40m Sprint Splits & Illinois Agility", 25, "Full 90s recovery between reps"),
                    DrillItem("d11", "Yo-Yo Intermittent Recovery Test", 20, "Track baseline levels")
                ),
                coachNotes = "Baseline fitness scores logged in Fitness tab.",
                status = SessionStatus.COMPLETED
            )
        )

        val attendance = listOf(
            AttendanceRecord("ses_1", "ath_1", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_1", "ath_2", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_1", "ath_3", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_1", "ath_4", AttendanceStatus.LATE),
            AttendanceRecord("ses_1", "ath_5", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_1", "ath_6", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_1", "ath_7", AttendanceStatus.EXCUSED),
            AttendanceRecord("ses_1", "ath_8", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_1", "ath_9", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_1", "ath_10", AttendanceStatus.ABSENT),

            AttendanceRecord("ses_3", "ath_1", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_2", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_3", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_4", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_5", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_6", AttendanceStatus.LATE),
            AttendanceRecord("ses_3", "ath_7", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_8", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_9", AttendanceStatus.PRESENT),
            AttendanceRecord("ses_3", "ath_10", AttendanceStatus.PRESENT)
        )

        val fitnessRecords = listOf(
            FitnessTestRecord("fit_1", "ath_1", FitnessTestType.SPRINT_40M, 5.18, "2026-12-01", "Dry track"),
            FitnessTestRecord("fit_2", "ath_1", FitnessTestType.SPRINT_40M, 5.04, "2026-12-16", "New PB! Explosive start"),
            FitnessTestRecord("fit_3", "ath_2", FitnessTestType.SPRINT_40M, 4.92, "2026-12-16", "Fastest squad time"),
            FitnessTestRecord("fit_4", "ath_6", FitnessTestType.SPRINT_40M, 4.98, "2026-12-16", "Consistent split"),
            FitnessTestRecord("fit_5", "ath_3", FitnessTestType.SPRINT_40M, 5.31, "2026-12-16", ""),

            FitnessTestRecord("fit_6", "ath_4", FitnessTestType.BEEP_TEST, 17.4, "2026-12-01", ""),
            FitnessTestRecord("fit_7", "ath_4", FitnessTestType.BEEP_TEST, 18.2, "2026-12-16", "Engine in midfield"),
            FitnessTestRecord("fit_8", "ath_1", FitnessTestType.BEEP_TEST, 17.6, "2026-12-16", ""),
            FitnessTestRecord("fit_9", "ath_9", FitnessTestType.BEEP_TEST, 17.1, "2026-12-16", ""),

            FitnessTestRecord("fit_10", "ath_2", FitnessTestType.VERTICAL_JUMP, 64.0, "2026-12-16", "Great aerial leap"),
            FitnessTestRecord("fit_11", "ath_5", FitnessTestType.VERTICAL_JUMP, 66.5, "2026-12-16", "GK explosive power"),
            FitnessTestRecord("fit_12", "ath_3", FitnessTestType.VERTICAL_JUMP, 61.0, "2026-12-16", ""),

            FitnessTestRecord("fit_13", "ath_3", FitnessTestType.PUSH_UPS_1MIN, 48.0, "2026-12-16", ""),
            FitnessTestRecord("fit_14", "ath_4", FitnessTestType.PUSH_UPS_1MIN, 52.0, "2026-12-16", "Top upper-body endurance")
        )

        val plays = listOf(
            TacticalPlay(
                id = "play_1",
                name = "4-3-3 High Press Trap",
                sport = SportType.SOCCER,
                notes = "Force opponent CB to pass wide, then #7 and #10 lock the touchline while #9 curves run to cut off GK back-pass.",
                tokens = listOf(
                    BoardToken("t1", TokenType.HOME_PLAYER, "1", 0.50f, 0.90f),
                    BoardToken("t2", TokenType.HOME_PLAYER, "2", 0.80f, 0.72f),
                    BoardToken("t3", TokenType.HOME_PLAYER, "4", 0.60f, 0.75f),
                    BoardToken("t4", TokenType.HOME_PLAYER, "5", 0.40f, 0.75f),
                    BoardToken("t5", TokenType.HOME_PLAYER, "3", 0.20f, 0.72f),
                    BoardToken("t6", TokenType.HOME_PLAYER, "6", 0.50f, 0.58f),
                    BoardToken("t7", TokenType.HOME_PLAYER, "8", 0.34f, 0.48f),
                    BoardToken("t8", TokenType.HOME_PLAYER, "10", 0.66f, 0.46f),
                    BoardToken("t9", TokenType.HOME_PLAYER, "7", 0.80f, 0.30f),
                    BoardToken("t10", TokenType.HOME_PLAYER, "9", 0.50f, 0.25f),
                    BoardToken("t11", TokenType.HOME_PLAYER, "11", 0.20f, 0.30f),
                    BoardToken("t12", TokenType.AWAY_PLAYER, "CB", 0.70f, 0.18f),
                    BoardToken("t13", TokenType.AWAY_PLAYER, "RB", 0.86f, 0.22f),
                    BoardToken("t14", TokenType.BALL, "", 0.84f, 0.20f)
                ),
                strokes = listOf(
                    TacticalStroke(
                        id = "st1",
                        tool = DrawingToolType.ARROW,
                        colorHex = 0xFFFBBF24,
                        strokeWidth = 7f,
                        points = listOf(NormalizedPoint(0.50f, 0.25f), NormalizedPoint(0.66f, 0.19f))
                    ),
                    TacticalStroke(
                        id = "st2",
                        tool = DrawingToolType.ARROW,
                        colorHex = 0xFF38BDF8,
                        strokeWidth = 7f,
                        points = listOf(NormalizedPoint(0.66f, 0.46f), NormalizedPoint(0.79f, 0.29f))
                    ),
                    TacticalStroke(
                        id = "st3",
                        tool = DrawingToolType.DASHED,
                        colorHex = 0xFFFFFFFF,
                        strokeWidth = 6f,
                        points = listOf(NormalizedPoint(0.70f, 0.18f), NormalizedPoint(0.84f, 0.21f))
                    )
                ),
                updatedAt = "2026-12-18"
            ),
            TacticalPlay(
                id = "play_2",
                name = "Horns Wing Pick & Roll",
                sport = SportType.BASKETBALL,
                notes = "Point guard initiates off #4 screen, #5 pops or dives opposite while corner shooter spaces weak side.",
                tokens = listOf(
                    BoardToken("bt1", TokenType.HOME_PLAYER, "1", 0.50f, 0.38f),
                    BoardToken("bt2", TokenType.HOME_PLAYER, "2", 0.15f, 0.16f),
                    BoardToken("bt3", TokenType.HOME_PLAYER, "3", 0.85f, 0.16f),
                    BoardToken("bt4", TokenType.HOME_PLAYER, "4", 0.34f, 0.32f),
                    BoardToken("bt5", TokenType.HOME_PLAYER, "5", 0.66f, 0.32f),
                    BoardToken("bt6", TokenType.BALL, "", 0.53f, 0.37f)
                ),
                strokes = listOf(
                    TacticalStroke(
                        id = "bs1",
                        tool = DrawingToolType.ARROW,
                        colorHex = 0xFFFBBF24,
                        strokeWidth = 7f,
                        points = listOf(NormalizedPoint(0.50f, 0.38f), NormalizedPoint(0.28f, 0.24f))
                    ),
                    TacticalStroke(
                        id = "bs2",
                        tool = DrawingToolType.DASHED,
                        colorHex = 0xFF38BDF8,
                        strokeWidth = 6f,
                        points = listOf(NormalizedPoint(0.34f, 0.32f), NormalizedPoint(0.46f, 0.18f))
                    )
                ),
                updatedAt = "2026-12-17"
            )
        )

        return CoachBoardSnapshot(
            sessions = sessions,
            athletes = athletes,
            attendance = attendance,
            fitnessRecords = fitnessRecords,
            tacticalPlays = plays
        )
    }
}
