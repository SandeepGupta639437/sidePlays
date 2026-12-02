package com.example.side_plays

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.side_plays.ui.AuthScreen
import com.example.side_plays.ui.SideplayApp
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var currentUser by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser) }

            if (currentUser == null) {
                AuthScreen(onAuthenticated = {
                    currentUser = FirebaseAuth.getInstance().currentUser
                })
            } else {
                SideplayApp()
            }
        }
    }
}
