package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.data.repository.AppContainer
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.UnifiedMainContainer
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ICAViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var viewModel: ICAViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Boot standard manual dependency injection container with async state worker scope
        appContainer = AppContainer(applicationContext, scope)

        // Instantiate ICAViewModel via custom model factory matching DI requirements
        val factory = ICAViewModel.provideFactory(appContainer)
        val vm: ICAViewModel by viewModels { factory }
        viewModel = vm

        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val userEmail by viewModel.currentUserEmail.collectAsState()
                    if (userEmail == null) {
                        LoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = {
                                // Login flow transitions into main dashboard instantly via StateFlow reactive compositions
                            }
                        )
                    } else {
                        UnifiedMainContainer(
                            viewModel = viewModel,
                            onLogoutPressed = {
                                viewModel.logout()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel() // gracefully terminates dynamic schedule shifts & chess buddy replies
    }
}
