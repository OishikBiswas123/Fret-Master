package com.fretmaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fretmaster.ui.home.HomeScreen
import com.fretmaster.ui.scale.ScaleFinderScreen
import com.fretmaster.ui.transposer.TransposerScreen
import com.fretmaster.ui.learner.LearnerScreen
import com.fretmaster.ui.metronome.MetronomeScreen
import com.fretmaster.ui.tuner.TunerScreen
import com.fretmaster.ui.theme.FretMasterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FretMasterTheme {
                FretMasterNavHost()
            }
        }
    }
}

@Composable
fun FretMasterNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(onNavigate = { route ->
                navController.navigate(route)
            })
        }
        composable("transposer") {
            TransposerScreen(onBack = { navController.popBackStack() })
        }
        composable("tuner") {
            TunerScreen(onBack = { navController.popBackStack() })
        }
        composable("scale_finder") {
            ScaleFinderScreen(
                onBack = { navController.popBackStack() },
                onNavigateToTransposer = { navController.navigate("transposer") },
            )
        }
        composable("learner") {
            LearnerScreen(onBack = { navController.popBackStack() })
        }
        composable("metronome") {
            MetronomeScreen(onBack = { navController.popBackStack() })
        }
    }
}
