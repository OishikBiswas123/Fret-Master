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
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fretmaster.data.repository.PracticeLogStore
import com.fretmaster.data.repository.PracticeTracker
import com.fretmaster.ui.circle.CircleOfFifthsScreen
import com.fretmaster.ui.drums.DrumMachineScreen
import com.fretmaster.ui.fretboard.EarTrainingScreen
import com.fretmaster.ui.fretboard.FretboardMapScreen
import com.fretmaster.ui.fretboard.ReverseChordFinderScreen
import com.fretmaster.ui.home.HomeScreen
import com.fretmaster.ui.learner.LearnerScreen
import com.fretmaster.ui.metronome.MetronomeScreen
import com.fretmaster.ui.progress.ProgressScreen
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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tracker = remember { PracticeTracker(PracticeLogStore(context)) }

    // Practice time is logged at the navigation level, so every tool benefits
    // without each screen knowing about the log.
    DisposableEffect(navController, tracker) {
        val destinationListener = NavController.OnDestinationChangedListener { _, destination, _ ->
            tracker.enter(destination.route)
        }
        navController.addOnDestinationChangedListener(destinationListener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME ->
                    tracker.enter(navController.currentDestination?.route)
                Lifecycle.Event.ON_STOP -> tracker.commit()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            navController.removeOnDestinationChangedListener(destinationListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            tracker.commit()
        }
    }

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
                onOpenSongbook = { navController.navigate("songbook") },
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
            RiffRecorderScreen(
                onBack = { navController.popBackStack() },
                onOpenInSlowDowner = { takeId ->
                    navController.navigate("slow_downer?take=${Uri.encode(takeId)}")
                },
                onShowOnFretboard = { root, minor ->
                    navController.navigate(
                        "fretboard_map?root=$root&scale=${if (minor) 1 else 0}",
                    )
                },
            )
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
        composable(
            route = "slow_downer?take={take}",
            arguments = listOf(
                navArgument("take") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            SlowDownerScreen(
                onBack = { navController.popBackStack() },
                initialTakeId = entry.arguments?.getString("take")?.takeIf { it.isNotBlank() },
            )
        }
        composable(
            route = "fretboard_map?root={root}&scale={scale}",
            arguments = listOf(
                navArgument("root") {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument("scale") {
                    type = NavType.IntType
                    defaultValue = 0
                },
            ),
        ) { entry ->
            FretboardMapScreen(
                onBack = { navController.popBackStack() },
                initialRootPitch = entry.arguments?.getInt("root")?.takeIf { it >= 0 },
                initialMinor = (entry.arguments?.getInt("scale") ?: 0) == 1,
            )
        }
        composable("chord_finder") {
            ReverseChordFinderScreen(onBack = { navController.popBackStack() })
        }
        composable("ear_training") {
            EarTrainingScreen(onBack = { navController.popBackStack() })
        }
        composable("progress") {
            ProgressScreen(onBack = { navController.popBackStack() })
        }
    }
}
