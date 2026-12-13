package com.example.a77328mobileca3assignment

import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.a77328mobileca3assignment.ui.theme._77328MobileCA3AssignmentTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val firebase = FirebaseApp.initializeApp(this)
        val auth = firebase?.let { FirebaseAuth.getInstance(it) }
        val store = firebase?.let { AssignmentStore(FirebaseFirestore.getInstance(it)) }
        val sensors = getSystemService(SensorManager::class.java)
        setContent {
            _77328MobileCA3AssignmentTheme {
                AssignmentScreen(store, auth, currentAcceleration(sensors, lifecycle))
            }
        }
    }
}
