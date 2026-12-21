package com.sportscoach.board.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sportscoach.board.ui.board.TacticalBoardScreen
import com.sportscoach.board.ui.fitness.FitnessTestsScreen
import com.sportscoach.board.ui.roster.RosterAttendanceScreen
import com.sportscoach.board.ui.sessions.SessionsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportsCoachApp(
    viewModel: CoachBoardViewModel,
    modifier: Modifier = Modifier
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedSessionId by viewModel.selectedSessionIdForAttendance.collectAsStateWithLifecycle()
    val boardState by viewModel.boardState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (selectedTab) {
                            CoachTab.SESSIONS -> "SportsCoach Board"
                            CoachTab.BOARD -> "Digital Tactical Board"
                            CoachTab.ROSTER -> "Squad & Attendance"
                            CoachTab.FITNESS -> "Fitness Benchmarks"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                CoachTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        CoachTab.SESSIONS -> Icons.AutoMirrored.Rounded.EventNote
                        CoachTab.BOARD -> Icons.Rounded.Draw
                        CoachTab.ROSTER -> Icons.Rounded.Groups
                        CoachTab.FITNESS -> Icons.Rounded.FitnessCenter
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                CoachTab.SESSIONS -> {
                    SessionsScreen(
                        snapshot = snapshot,
                        onSaveSession = viewModel::saveSession,
                        onDeleteSession = viewModel::deleteSession,
                        onToggleStatus = viewModel::toggleSessionStatus,
                        onOpenAttendance = viewModel::openAttendanceForSession,
                        onOpenBoard = viewModel::openBoardForSport
                    )
                }
                CoachTab.BOARD -> {
                    TacticalBoardScreen(
                        boardState = boardState,
                        savedPlays = snapshot.tacticalPlays,
                        onSelectSport = viewModel::setBoardSport,
                        onSelectTool = viewModel::setDrawingTool,
                        onSelectColor = viewModel::setDrawingColor,
                        onAddStroke = viewModel::addStroke,
                        onEraseNear = viewModel::eraseStrokesNear,
                        onMoveToken = viewModel::moveToken,
                        onRemoveToken = viewModel::removeBoardToken,
                        onAddToken = viewModel::addBoardToken,
                        onUndoStroke = viewModel::undoLastStroke,
                        onClearStrokes = viewModel::clearStrokes,
                        onApplyPreset = viewModel::applyFormationPreset,
                        onNewBlankBoard = viewModel::newBlankBoard,
                        onSavePlay = viewModel::saveCurrentPlay,
                        onLoadPlay = viewModel::loadPlay,
                        onDeletePlay = viewModel::deletePlay,
                        currentPlaySnapshot = viewModel::currentPlaySnapshot
                    )
                }
                CoachTab.ROSTER -> {
                    RosterAttendanceScreen(
                        snapshot = snapshot,
                        selectedSessionId = selectedSessionId,
                        onSelectSession = viewModel::selectAttendanceSession,
                        onSetAttendance = viewModel::setAttendance,
                        onMarkAllPresent = viewModel::markAllPresent,
                        onSaveAthlete = viewModel::saveAthlete,
                        onDeleteAthlete = viewModel::deleteAthlete
                    )
                }
                CoachTab.FITNESS -> {
                    FitnessTestsScreen(
                        snapshot = snapshot,
                        onAddFitnessRecord = viewModel::addFitnessRecord,
                        onDeleteFitnessRecord = viewModel::deleteFitnessRecord
                    )
                }
            }
        }
    }
}
