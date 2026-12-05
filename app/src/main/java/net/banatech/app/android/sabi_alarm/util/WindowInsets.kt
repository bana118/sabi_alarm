package net.banatech.app.android.sabi_alarm.util

import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding

private fun WindowInsetsCompat.systemBarsAndCutout() =
    getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())

fun View.applySystemBarsPadding(top: Boolean = false, bottom: Boolean = false) {
    val initialLeft = paddingLeft
    val initialTop = paddingTop
    val initialRight = paddingRight
    val initialBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val insets = windowInsets.systemBarsAndCutout()
        view.updatePadding(
            left = initialLeft + insets.left,
            top = initialTop + if (top) insets.top else 0,
            right = initialRight + insets.right,
            bottom = initialBottom + if (bottom) insets.bottom else 0
        )
        windowInsets
    }
}

fun View.applySystemBarsMargin() {
    val layoutParams = layoutParams as ViewGroup.MarginLayoutParams
    val initialEnd = layoutParams.marginEnd
    val initialBottom = layoutParams.bottomMargin
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val insets = windowInsets.systemBarsAndCutout()
        view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginEnd = initialEnd + insets.right
            bottomMargin = initialBottom + insets.bottom
        }
        windowInsets
    }
}
