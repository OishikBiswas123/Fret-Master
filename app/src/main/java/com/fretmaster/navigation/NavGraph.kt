package com.fretmaster.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Transposer : Screen("transposer")
    data object Tuner : Screen("tuner")
    data object ScaleFinder : Screen("scale_finder")
    data object Learner : Screen("learner")
    data object CircleOfFifths : Screen("circle_of_fifths")
}
