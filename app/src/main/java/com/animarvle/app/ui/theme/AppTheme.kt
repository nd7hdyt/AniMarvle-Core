package com.animarvle.app.ui.theme

import android.content.Context
import android.graphics.Color
import com.animarvle.app.R

object AppTheme {
    const val PALETTE_RED = "red"
    const val PALETTE_GREEN = "green"
    const val PALETTE_CYAN = "cyan"

    private val AMBER_GOLD = Color.parseColor("#F5B82E")
    private val MUTED_SLATE = Color.parseColor("#9898A6")

    fun palette(context: Context): String = PALETTE_CYAN

    fun overlayFor(context: Context): Int = R.style.Theme_Animarvle

    fun nameFor(palette: String): String = "PhonoFilm Amber & Obsidian"

    fun colorFor(palette: String): Int = AMBER_GOLD

    fun accent(context: Context): Int = AMBER_GOLD

    fun muted(context: Context): Int = MUTED_SLATE

    fun setPalette(context: Context, palette: String) {
        // Locked to PhonoFilm Amber & Obsidian theme on this branch
    }
}
