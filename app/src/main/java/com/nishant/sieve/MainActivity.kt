package com.nishant.sieve

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nishant.sieve.ui.audit.AuditLogScreen
import com.nishant.sieve.ui.onboarding.OnboardingScreen
import com.nishant.sieve.ui.settings.SettingsScreen
import com.nishant.sieve.ui.theme.SieveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SieveTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "onboarding") {
                        composable("onboarding") {
                            OnboardingScreen(onContinue = { navController.navigate("settings") })
                        }
                        composable("settings") {
                            SettingsScreen(onOpenAuditLog = { navController.navigate("audit") })
                        }
                        composable("audit") {
                            AuditLogScreen()
                        }
                    }
                }
            }
        }
    }
}
