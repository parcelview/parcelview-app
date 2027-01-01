package dev.parcelview.app

import androidx.compose.ui.window.ComposeUIViewController
import dev.parcelview.app.di.initKoin

fun MainViewController() = run {
    initKoin()
    ComposeUIViewController { App() }
}