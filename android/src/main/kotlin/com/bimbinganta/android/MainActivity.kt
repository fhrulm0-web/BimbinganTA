package com.bimbinganta.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bimbinganta.android.ui.navigation.BimbinganAppRoot
import com.bimbinganta.android.ui.theme.BimbinganTaTheme
import com.bimbinganta.android.viewmodel.AuthViewModel
import com.bimbinganta.android.viewmodel.ExportPdfViewModel
import com.bimbinganta.android.viewmodel.JournalsViewModel
import com.bimbinganta.android.viewmodel.MagicLinkViewModel
import com.bimbinganta.android.viewmodel.MainWorkspaceViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = (application as BimbinganTaApp).container.viewModelFactory

        setContent {
            BimbinganTaTheme {
                val authViewModel: AuthViewModel = viewModel(factory = factory)
                val workspaceViewModel: MainWorkspaceViewModel = viewModel(factory = factory)
                val magicLinkViewModel: MagicLinkViewModel = viewModel(factory = factory)
                val journalsViewModel: JournalsViewModel = viewModel(factory = factory)
                val exportPdfViewModel: ExportPdfViewModel = viewModel(factory = factory)

                BimbinganAppRoot(
                    authViewModel = authViewModel,
                    workspaceViewModel = workspaceViewModel,
                    magicLinkViewModel = magicLinkViewModel,
                    journalsViewModel = journalsViewModel,
                    exportPdfViewModel = exportPdfViewModel,
                )
            }
        }
    }
}
