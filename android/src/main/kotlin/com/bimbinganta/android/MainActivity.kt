package com.bimbinganta.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bimbinganta.android.ui.navigation.BimbinganAppRoot
import com.bimbinganta.android.ui.theme.BimbinganTaTheme
import com.bimbinganta.android.viewmodel.AuthViewModel
import com.bimbinganta.android.viewmodel.ExportPdfViewModel
import com.bimbinganta.android.viewmodel.JournalsViewModel
import com.bimbinganta.android.viewmodel.MainWorkspaceViewModel
import android.graphics.Color as AndroidColor

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = (application as BimbinganTaApp).container.viewModelFactory

        setContent {
            val darkTheme = isSystemInDarkTheme()
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT,
                    ) { darkTheme },
                )
                onDispose {}
            }

            BimbinganTaTheme(darkTheme = darkTheme) {
                val authViewModel: AuthViewModel = viewModel(factory = factory)
                val workspaceViewModel: MainWorkspaceViewModel = viewModel(factory = factory)
                val journalsViewModel: JournalsViewModel = viewModel(factory = factory)
                val exportPdfViewModel: ExportPdfViewModel = viewModel(factory = factory)

                BimbinganAppRoot(
                    authViewModel = authViewModel,
                    workspaceViewModel = workspaceViewModel,
                    journalsViewModel = journalsViewModel,
                    exportPdfViewModel = exportPdfViewModel,
                )
            }
        }
    }
}
