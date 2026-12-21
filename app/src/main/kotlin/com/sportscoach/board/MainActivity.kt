package com.sportscoach.board

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.sportscoach.board.data.FileCoachRepository
import com.sportscoach.board.ui.CoachBoardViewModel
import com.sportscoach.board.ui.SportsCoachApp
import com.sportscoach.board.ui.theme.SportsCoachBoardTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val repository by lazy {
        FileCoachRepository(File(filesDir, "sportscoach_board_v1.json"))
    }

    private val viewModel: CoachBoardViewModel by viewModels {
        CoachBoardViewModel.Factory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SportsCoachBoardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SportsCoachApp(viewModel = viewModel)
                }
            }
        }
    }
}
