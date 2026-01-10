package com.lingualens

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.lingualens.screens.CameraScreen
import com.lingualens.screens.FavoritesScreen
import com.lingualens.screens.SaveScreen
import com.lingualens.ui.theme.LinguaLensTheme
import com.lingualens.utils.TextToSpeechManager
import java.net.URLDecoder
import java.net.URLEncoder

sealed class Screen(val route: String) {
    data object Camera : Screen("camera")
    data object Favorites : Screen("favorites")

    data object Save : Screen("save_screen/{originalLabel}/{translatedLabel}") {
        fun createRoute(originalLabel: String, translatedLabel: String, bitmap: Bitmap? = null): String {
            val encodedOriginal = URLEncoder.encode(originalLabel, "UTF-8")
            val encodedTranslated = URLEncoder.encode(translatedLabel, "UTF-8")
            return "save_screen/$encodedOriginal/$encodedTranslated"
        }
    }
}

var capturedBitmap: Bitmap? = null

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LinguaLensTheme {
                LinguaLensApp()
            }
        }
    }
}

@Composable
fun LinguaLensApp() {
    val context = LocalContext.current
    val navController = rememberNavController()

    var selectedLanguage by remember { mutableStateOf("English") }
    val ttsManager = remember { TextToSpeechManager(context) }

    DisposableEffect(Unit) {
        onDispose {
            ttsManager.shutdown()
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Camera.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Screen.Camera.route) {
                CameraScreen(
                    navController = navController,
                    ttsManager = ttsManager,
                    selectedLanguage = selectedLanguage,
                    onLanguageChange = { selectedLanguage = it }
                )
            }

            composable(Screen.Favorites.route) {
                FavoritesScreen(
                    navController = navController,
                    ttsManager = ttsManager
                )
            }

            composable(
                route = Screen.Save.route,
                arguments = listOf(
                    navArgument("originalLabel") { type = NavType.StringType },
                    navArgument("translatedLabel") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val originalLabel = URLDecoder.decode(
                    backStackEntry.arguments?.getString("originalLabel") ?: "",
                    "UTF-8"
                )
                val translatedLabel = URLDecoder.decode(
                    backStackEntry.arguments?.getString("translatedLabel") ?: "",
                    "UTF-8"
                )

                SaveScreen(
                    navController = navController,
                    ttsManager = ttsManager,
                    selectedLanguage = selectedLanguage,
                    originalLabel = originalLabel,
                    translatedLabel = translatedLabel,
                    bitmap = capturedBitmap
                )
            }
        }
    }
}