package com.gpaytracker.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gpaytracker.app.data.ExpenseDatabase
import com.gpaytracker.app.ui.MainScreen
import com.gpaytracker.app.ui.TrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = ExpenseDatabase.getInstance(applicationContext)
        setContent {
            TrackerTheme {
                MainScreen(db = db)
            }
        }
    }
}
