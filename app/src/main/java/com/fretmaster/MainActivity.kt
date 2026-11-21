package com.fretmaster

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fretmaster.ui.home.HomeScreen
import com.fretmaster.ui.learner.LearnerScreen
import com.fretmaster.ui.metronome.MetronomeScreen
import com.fretmaster.ui.scale.ScaleFinderScreen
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
            HomeScreen(onNavigate = { route -> navController.navigate(route) })
        }
        composable(
            route = "transposer?offset={offset}&key={key}",
            arguments = listOf(
                navArgument("offset") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("key") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            TransposerScreen(
                initialOffset = entry.arguments?.getInt("offset") ?: 0,
                initialTargetKey = entry.arguments?.getString("key").orEmpty(),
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
        composable("metronome") {
            MetronomeScreen(onBack = { navController.popBackStack() })
        }
    }
}
