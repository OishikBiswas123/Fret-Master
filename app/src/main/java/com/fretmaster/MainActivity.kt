package com.fretmaster

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fretmaster.ui.circle.CircleOfFifthsScreen
import com.fretmaster.ui.drums.DrumMachineScreen
import com.fretmaster.ui.fretboard.EarTrainingScreen
import com.fretmaster.ui.fretboard.FretboardMapScreen
import com.fretmaster.ui.fretboard.ReverseChordFinderScreen
import com.fretmaster.ui.home.HomeScreen
import com.fretmaster.ui.learner.LearnerScreen
import com.fretmaster.ui.metronome.MetronomeScreen
import com.fretmaster.ui.riffs.RiffRecorderScreen
import com.fretmaster.ui.scale.ScaleFinderScreen
import com.fretmaster.ui.slowdown.SlowDownerScreen
import com.fretmaster.ui.songbook.SongbookScreen
import com.fretmaster.ui.theme.FretMasterTheme
import com.fretmaster.ui.transposer.TransposerScreen
import com.fretmaster.ui.tuner.TunerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val app = application as FretMasterApp
            val settings by app.settingsStore.settings.collectAsState()
            FretMasterTheme(stageMode = settings.stageMode) {
                KeepScreenOnIf(enabled = settings.stageMode, window = window)
                FretMasterNavHost()
            }
        }
    }
}

/** Stage mode holds the screen awake so it never dims mid-song. */
@Composable
private fun KeepScreenOnIf(enabled: Boolean, window: Window) {
    DisposableEffect(enabled, window) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
fun FretMasterNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(onNavigate = { route -> navController.navigate(route) })
        }
        composable(
            route = "transposer?offset={offset}&key={key}&songId={songId}",
            arguments = listOf(
                navArgument("offset") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("key") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("songId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
            ),
        ) { entry ->
            TransposerScreen(
                initialOffset = entry.arguments?.getInt("offset") ?: 0,
                initialTargetKey = entry.arguments?.getString("key").orEmpty(),
                initialSongId = entry.arguments?.getLong("songId") ?: -1L,
                onBack = { navController.popBackStack() },
            )
        }
        composable("tuner") {
            TunerScreen(onBack = { navController.popBackStack() })
        }
        composable("scale_finder") {
            ScaleFinderScreen(
                onBack = { navController.popBackStack() },
                onNavigateToTransposer = { key ->
                    navController.navigate("transposer?key=${Uri.encode(key)}")
                },
            )
        }
        composable("learner") {
            LearnerScreen(onBack = { navController.popBackStack() })
        }
        composable("circle_of_fifths") {
            CircleOfFifthsScreen(
                onBack = { navController.popBackStack() },
                onApplyKey = { key ->
                    navController.navigate("transposer?key=${Uri.encode(key)}")
                },
                onOpenScaleFinder = { navController.navigate("scale_finder") },
            )
        }
        composable("metronome") {
            MetronomeScreen(onBack = { navController.popBackStack() })
        }
        composable("drum_machine") {
            DrumMachineScreen(onBack = { navController.popBackStack() })
        }
        composable("riff_recorder") {
            RiffRecorderScreen(onBack = { navController.popBackStack() })
        }
        composable("songbook") {
            SongbookScreen(
                onBack = { navController.popBackStack() },
                onOpenSong = { songId ->
                    navController.navigate("transposer?songId=$songId")
                },
                onOpenTransposer = { navController.navigate("transposer") },
            )
        }
        composable("slow_downer") {
            SlowDownerScreen(onBack = { navController.popBackStack() })
        }
        composable("fretboard_map") {
            FretboardMapScreen(onBack = { navController.popBackStack() })
        }
        composable("chord_finder") {
            ReverseChordFinderScreen(onBack = { navController.popBackStack() })
        }
        composable("ear_training") {
            EarTrainingScreen(onBack = { navController.popBackStack() })
        }
    }
}
