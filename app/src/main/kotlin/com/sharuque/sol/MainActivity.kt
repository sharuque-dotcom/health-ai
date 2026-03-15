package com.sharuque.sol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.sharuque.sol.domain.models.SolUiState
import com.sharuque.sol.ui.SolNavGraph
import com.sharuque.sol.ui.theme.SolTheme
import com.sharuque.sol.ui.screens.dashboard.DashboardViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val dashboardViewModel: DashboardViewModel = hiltViewModel()
            val uiState by dashboardViewModel.solUiState.collectAsState()

            SolTheme(solUiState = uiState) {
                SolNavGraph(solUiState = uiState)
            }
        }
    }
}
