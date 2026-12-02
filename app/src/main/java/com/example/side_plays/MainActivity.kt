package com.example.side_plays

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.side_plays.ui.AuthScreen
import com.example.side_plays.ui.SideplayApp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (FirebaseApp.getApps(this).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApiKey("AIzaSyBSZqFNOXESEUEGbeiw7mP-lXG8xcJfumo")
                .setApplicationId("1:415923891958:web:c36eb590acd3819f5106d7")
                .setProjectId("custome-fc11f")
                .build()
            FirebaseApp.initializeApp(this, options)
        }

        setContent {
            var isDarkMode by remember { mutableStateOf(true) }
            var currentUser by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser) }

            if (currentUser == null) {
                AuthScreen(
                    isDarkMode = isDarkMode,
                    onToggleTheme = { isDarkMode = !isDarkMode },
                    onAuthenticated = {
                        currentUser = FirebaseAuth.getInstance().currentUser
                    }
                )
            } else {
                SideplayApp(
                    isDarkMode = isDarkMode,
                    onToggleTheme = { isDarkMode = !isDarkMode }
                )
            }
        }
    }
}
