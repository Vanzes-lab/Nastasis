package com.nastasis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.nastasis.data.sync.SyncScheduler
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.navigation.AppNavGraph
import com.nastasis.ui.theme.NastasisTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionManager: UserSessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Запуск фоновой синхронизации при старте приложения
        SyncScheduler.scheduleOneTimeSync(this)
        SyncScheduler.schedulePeriodicSync(this)

        setContent {
            NastasisTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavGraph(sessionManager = sessionManager)
                }
            }
        }
    }
}
