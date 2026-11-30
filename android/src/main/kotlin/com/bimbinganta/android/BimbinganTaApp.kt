package com.bimbinganta.android

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bimbinganta.android.data.AndroidLocalPdfGenerator
import com.bimbinganta.android.data.BimbinganApi
import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.android.data.CrossrefDirectClient
import com.bimbinganta.android.data.DataStoreSessionPreferences
import com.bimbinganta.android.data.LocalBimbinganApi
import com.bimbinganta.android.data.LocalBimbinganStore
import com.bimbinganta.android.data.LocalPdfGenerator
import com.bimbinganta.android.data.SessionPreferences
import com.bimbinganta.android.data.SqliteBimbinganStore
import com.bimbinganta.android.viewmodel.AuthViewModel
import com.bimbinganta.android.viewmodel.ExportPdfViewModel
import com.bimbinganta.android.viewmodel.JournalsViewModel
import com.bimbinganta.android.viewmodel.MainWorkspaceViewModel

class AppContainer(application: Application) {
    val preferences: SessionPreferences = DataStoreSessionPreferences(application)
    val localStore: LocalBimbinganStore = SqliteBimbinganStore(application)
    val crossrefClient: CrossrefDirectClient = CrossrefDirectClient(localStore)
    val api: BimbinganApi = LocalBimbinganApi(localStore, crossrefClient)
    val repository: BimbinganRepository = BimbinganRepository(api, preferences)
    val localPdfGenerator: LocalPdfGenerator = AndroidLocalPdfGenerator()

    val viewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(repository) as T
            modelClass.isAssignableFrom(MainWorkspaceViewModel::class.java) -> MainWorkspaceViewModel(repository) as T
            modelClass.isAssignableFrom(JournalsViewModel::class.java) -> JournalsViewModel(repository) as T
            modelClass.isAssignableFrom(ExportPdfViewModel::class.java) -> ExportPdfViewModel(localPdfGenerator) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

class BimbinganTaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
