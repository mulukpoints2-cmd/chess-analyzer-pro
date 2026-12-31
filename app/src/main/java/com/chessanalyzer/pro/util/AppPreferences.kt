package com.chessanalyzer.pro.util

import android.content.Context
import java.util.Locale

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase()) {
            "ar" -> ARABIC
            else -> ENGLISH
        }

        fun systemDefault(): AppLanguage {
            return if (Locale.getDefault().language.lowercase() == "ar") ARABIC else ENGLISH
        }
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var language: AppLanguage
        get() {
            val stored = prefs.getString(KEY_LANGUAGE, null)
            return if (stored != null) AppLanguage.fromCode(stored) else AppLanguage.systemDefault()
        }
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value.code).apply()
        }

    var targetDepth: Int
        get() = prefs.getInt(KEY_DEPTH, DEFAULT_DEPTH).coerceIn(8, 26)
        set(value) {
            prefs.edit().putInt(KEY_DEPTH, value.coerceIn(8, 26)).apply()
        }

    var infiniteAnalysis: Boolean
        get() = prefs.getBoolean(KEY_INFINITE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_INFINITE, value).apply()
        }

    var threads: Int
        get() = prefs.getInt(KEY_THREADS, 2).coerceIn(1, 4)
        set(value) {
            prefs.edit().putInt(KEY_THREADS, value.coerceIn(1, 4)).apply()
        }

    var showBestArrow: Boolean
        get() = prefs.getBoolean(KEY_SHOW_ARROW, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_ARROW, value).apply()
        }

    var autoAnalyze: Boolean
        get() = prefs.getBoolean(KEY_AUTO_ANALYZE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_ANALYZE, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "chess_analyzer_pro_prefs"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_DEPTH = "target_depth"
        private const val KEY_INFINITE = "infinite_analysis"
        private const val KEY_THREADS = "threads"
        private const val KEY_SHOW_ARROW = "show_best_arrow"
        private const val KEY_AUTO_ANALYZE = "auto_analyze"
        const val DEFAULT_DEPTH = 16
    }
}
