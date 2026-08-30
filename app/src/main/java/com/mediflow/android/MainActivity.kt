package com.mediflow.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mediflow.android.ui.MediFlowRoot
import com.mediflow.android.ui.MediFlowViewModel

private val Teal = Color(0xFF0F6B6B)
private val TealDark = Color(0xFF0B4F52)
private val Mist = Color(0xFFF4F7F8)
private val Ink = Color(0xFF1A2B32)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MediFlowTheme {
                val repository = (application as MediFlowApp).repository
                val viewModel: MediFlowViewModel = viewModel(factory = MediFlowViewModel.factory(repository))
                MediFlowRoot(viewModel)
            }
        }
    }
}

@Composable
fun MediFlowTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFF7FDBDA),
            onPrimary = TealDark,
            secondary = Color(0xFF9AD4C8),
            background = Color(0xFF0B1416),
            surface = Color(0xFF122022),
            onBackground = Color(0xFFF4F7F8),
            onSurface = Color(0xFFF4F7F8),
            surfaceVariant = Color(0xFF1A2D30),
            error = Color(0xFFFF8A80),
        )
    } else {
        lightColorScheme(
            primary = Teal,
            onPrimary = Color.White,
            secondary = TealDark,
            background = Mist,
            surface = Color.White,
            onBackground = Ink,
            onSurface = Ink,
            surfaceVariant = Color(0xFFE6F3F3),
            primaryContainer = Color(0xFFD7EEEE),
            error = Color(0xFFC62828),
        )
    }
    MaterialTheme(
        colorScheme = colors,
        typography = Typography(
            headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp),
            titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
            titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
            bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
        ),
        content = content,
    )
}
