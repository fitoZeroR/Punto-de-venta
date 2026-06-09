package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.VentasDatabase
import com.example.data.VentasRepository
import com.example.ui.DashboardScreen
import com.example.ui.VentasViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // 1. Initialize DB and Repository
    val database = VentasDatabase.getDatabase(applicationContext)
    val repository = VentasRepository(database)
    
    // 2. Instantiate POS ViewModel utilizing custom Factory
    val viewModelFactory = VentasViewModel.Factory(repository)
    val viewModel = ViewModelProvider(this, viewModelFactory)[VentasViewModel::class.java]

    enableEdgeToEdge()
    
    setContent {
      MyApplicationTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          DashboardScreen(
            viewModel = viewModel,
            modifier = Modifier.padding(innerPadding)
          )
        }
      }
    }
  }
}
