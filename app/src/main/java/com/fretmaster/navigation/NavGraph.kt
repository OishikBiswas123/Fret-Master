package com.fretmaster.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Transposer : Screen("transposer")
    data object Tuner : Screen("tuner")
    data object ScaleFinder : Screen("scale_finder")
    data object Learner : Screen("learner")
    data object CircleOfFifths : Screen("circle_of_fifths")
    data object DrumMachine : Screen("drum_machine")
    data object RiffRecorder : Screen("riff_recorder")
    data object Songbook : Screen("songbook")
    data object SlowDowner : Screen("slow_downer")
    data object FretboardMap : Screen("fretboard_map")
    data object ChordFinder : Screen("chord_finder")
    data object EarTraining : Screen("ear_training")
}
