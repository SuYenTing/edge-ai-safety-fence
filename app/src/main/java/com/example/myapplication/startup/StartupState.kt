package com.example.myapplication.startup

sealed class StartupState {
    data object Initializing : StartupState()
    data object CheckingModel : StartupState()
    data object LoadingDetector : StartupState()
    data object Ready : StartupState()
    data class Error(val message: String) : StartupState()
}
