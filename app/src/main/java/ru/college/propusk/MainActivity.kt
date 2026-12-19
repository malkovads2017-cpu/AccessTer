package ru.college.propusk

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ru.college.propusk.ui.AppNavHost
import ru.college.propusk.ui.theme.PropuskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as PropuskApp).container
        setContent {
            PropuskTheme {
                AppNavHost(container)
            }
        }
    }
}
