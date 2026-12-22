package com.nationvk.pythonmaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import com.nationvk.pythonmaster.designsystem.PythonMasterTheme
import com.nationvk.pythonmaster.navigation.PythonMasterApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PythonMasterTheme {
                PythonMasterApp()
            }
        }
    }
}
