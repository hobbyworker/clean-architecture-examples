package com.example.todo.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.example.todo.presentation.TodoListViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TodoListViewModel by viewModels {
        (application as TodoApplication).container.todoListViewModelFactory
    }

    // Android 17 lets an app reach the local network, where this repository's servers run, only after the user
    // allows it ("Nearby devices"). The list waits for the answer, so that its first sync can already reach the
    // server; if the answer is no, the app keeps working on the device alone.
    private val askForLocalNetwork = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        showList()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && needsLocalNetworkPermission()) {
            askForLocalNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            showList()
        }
    }

    private fun showList() = setContent {
        MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
            TodoListScreen(viewModel)
        }
    }

    private fun needsLocalNetworkPermission() =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
}
