package com.styleuikit.sample.home

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Light or dark for the whole sample app, kept in the same preference the Liquid Glass screen has
 * always used, so switching on any screen switches all of them.
 */
object SampleTheme {

    private const val PREFS = "showcase"
    private const val KEY_NIGHT = "night_mode"

    /** Call before `super.onCreate`, so the activity is created in the saved mode. */
    fun applySaved(context: Context) {
        val mode = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_NIGHT, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        if (AppCompatDelegate.getDefaultNightMode() != mode) AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun isDark(context: Context): Boolean =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    /** Flips light and dark for every screen; open activities are recreated by AppCompat. */
    fun toggle(context: Context) {
        val next = if (isDark(context)) AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_NIGHT, next).apply()
        AppCompatDelegate.setDefaultNightMode(next)
    }

    /**
     * Draws the activity edge to edge with status bar icons that suit [lightBackground] (and
     * navigation bar icons that suit [lightNavBar]), and pads
     * [top] by the status bar and [bottom] by the navigation bar so nothing sits under them.
     */
    fun edgeToEdge(
        activity: Activity,
        lightBackground: Boolean,
        top: View,
        bottom: View = top,
        lightNavBar: Boolean = lightBackground,
    ) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) activity.window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = lightBackground
            isAppearanceLightNavigationBars = lightNavBar
        }
        val topStart = top.paddingTop
        val bottomStart = bottom.paddingBottom
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            top.updatePadding(top = topStart + bars.top)
            bottom.updatePadding(bottom = bottomStart + bars.bottom)
            root.updatePadding(left = bars.left, right = bars.right)
            insets
        }
    }
}
