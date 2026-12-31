package com.chessanalyzer.pro

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessanalyzer.pro.ui.ChessAnalyzerScreen
import com.chessanalyzer.pro.ui.ChessViewModel
import com.chessanalyzer.pro.ui.theme.AppColors
import com.chessanalyzer.pro.ui.theme.ChessAnalyzerTheme
import com.chessanalyzer.pro.util.AppLanguage
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: ChessViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AppColors.Background.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(AppColors.Background.toArgb())
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current

            val locale = remember(state.language) {
                Locale(state.language.code)
            }
            val localizedContext = remember(baseContext, locale) {
                createLocalizedContext(baseContext, baseConfig, locale)
            }
            val layoutDirection = if (state.language == AppLanguage.ARABIC) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalLayoutDirection provides layoutDirection
            ) {
                ChessAnalyzerTheme {
                    ChessAnalyzerScreen(
                        state = state,
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    private fun createLocalizedContext(
        base: Context,
        baseConfig: Configuration,
        locale: Locale
    ): Context {
        Locale.setDefault(locale)
        val config = Configuration(baseConfig)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
