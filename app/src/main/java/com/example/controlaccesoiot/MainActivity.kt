package com.example.controlaccesoiot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.controlaccesoiot.data.local.SessionManager
import com.example.controlaccesoiot.data.remote.RetrofitClient
import com.example.controlaccesoiot.data.repository.AccesoRepository
import com.example.controlaccesoiot.ui.navigation.AppNavigation
import com.example.controlaccesoiot.ui.theme.ControlAccesoIoTTheme

class MainActivity : ComponentActivity() {

    private val sessionManager by lazy { SessionManager(applicationContext) }
    private val repository by lazy {
        val apiService = RetrofitClient.createApiService(sessionManager)
        AccesoRepository(apiService, sessionManager)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ControlAccesoIoTTheme {
                AppNavigation(
                    sessionManager = sessionManager,
                    repository = repository
                )
            }
        }
    }
}
