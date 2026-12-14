package com.wordpress.swiateklukasz.gk2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.GK2Theme
import com.wordpress.swiateklukasz.gk2.navigation.GK2NavHost
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            GK2Theme {
                GK2NavHost()
            }
        }
    }
}
