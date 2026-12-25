package com.nationvk.pythonmaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nationvk.pythonmaster.designsystem.PythonMasterTheme
import com.nationvk.pythonmaster.feature.profile.ProfileViewModel
import com.nationvk.pythonmaster.navigation.PythonMasterApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val profileViewModel: ProfileViewModel = hiltViewModel()
            val preferences by profileViewModel.preferences.collectAsStateWithLifecycle()
            PythonMasterTheme(themeMode = preferences.theme, accentColor = preferences.accentColor) {
                PythonMasterApp()
            }
        }
    }
}
