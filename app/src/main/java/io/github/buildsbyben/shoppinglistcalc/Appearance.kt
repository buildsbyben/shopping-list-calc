package io.github.buildsbyben.shoppinglistcalc

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.Color
import android.view.View
import kotlin.math.pow

internal data class Appearance(val theme: String = "midnight", val color: Int = 0xff7dd3fc.toInt()) {
    val light get() = theme == "paper" || theme == "light"
    val palette: Palette by lazy { when (theme) {
        "slate" -> Palette(0xff1e232b, 0xff171b22, 0xff303844, 0xff3e4857, 0xff293e35, false)
        "paper" -> Palette(0xfff4f0e7, 0xfffffcf6, 0xffe7e0d3, 0xffd6cebf, 0xffdce7d8, true)
        "light" -> Palette(0xfffafbfc, 0xffffffff, 0xffedf0f4, 0xffdbe1e8, 0xffe0eddf, true)
        else -> Palette(0xff000000, 0xff171717, 0xff595959, 0xff8a8a8a, 0xff27322b, false)
    }
    }
    val readableAccent by lazy { palette.accent(color) }
    fun save(prefs: SharedPreferences) { prefs.edit().putString("appearance_theme", theme).putInt("appearance_accent", color).apply() }
    companion object {
        val ids = listOf("midnight", "slate", "paper", "light")
        val nameResources = listOf(R.string.theme_midnight, R.string.theme_slate, R.string.theme_paper, R.string.theme_light)
        fun read(prefs: SharedPreferences): Appearance {
            val id = prefs.getString("appearance_theme", "midnight")
            return Appearance(if (id in ids) id!! else "midnight", prefs.getInt("appearance_accent", 0xff7dd3fc.toInt()) or Color.BLACK)
        }
        fun contrast(a: Int, b: Int): Double {
            fun luminance(c: Int): Double {
                fun channel(v: Int): Double { val d = v / 255.0; return if (d <= .04045) d / 12.92 else ((d + .055) / 1.055).pow(2.4) }
                return .2126 * channel(Color.red(c)) + .7152 * channel(Color.green(c)) + .0722 * channel(Color.blue(c))
            }
            val x = luminance(a); val y = luminance(b)
            return (maxOf(x,y) + .05) / (minOf(x,y) + .05)
        }
        fun onColor(color: Int): Int = if (contrast(Color.BLACK, color) >= contrast(Color.WHITE, color)) Color.BLACK else Color.WHITE
        fun readable(color: Int, vararg backgrounds: Int): Int {
            if (backgrounds.all { contrast(color,it) >= 4.5 }) return color
            val target = if (backgrounds.minOf { contrast(Color.BLACK,it) } >= backgrounds.minOf { contrast(Color.WHITE,it) }) Color.BLACK else Color.WHITE
            for (step in 1..100) {
                fun blend(a: Int,b: Int) = a + (b-a)*step/100
                val c=Color.rgb(blend(Color.red(color),Color.red(target)),blend(Color.green(color),Color.green(target)),blend(Color.blue(color),Color.blue(target)))
                if (backgrounds.all { contrast(c,it) >= 4.5 }) return c
            }
            return target
        }
    }
}

internal class Palette(bg: Long, input: Long, card: Long, control: Long, completed: Long, val light: Boolean) {
    val background=bg.toInt(); val input=input.toInt(); val card=card.toInt(); val control=control.toInt(); val completed=completed.toInt()
    val text=if(light) 0xff20252c.toInt() else 0xfff2f5f8.toInt()
    val muted=Appearance.readable(if(light) 0xff565f6b.toInt() else 0xffaeb9c7.toInt(),background,this.card,this.input,this.completed)
    val danger=Appearance.readable(if(light) 0xffa51c30.toInt() else 0xfff87171.toInt(),this.card)
    val controlText=Appearance.onColor(this.control)
    fun accent(color: Int)=Appearance.readable(color,background,card,completed)
}

internal fun Activity.prepareAppearance(a: Appearance) { setTheme(if(a.light) R.style.AppTheme_Light else R.style.AppTheme) }
internal fun Activity.applyAppearanceBars(a: Appearance) {
    window.statusBarColor=a.palette.background; window.navigationBarColor=a.palette.background
    if (android.os.Build.VERSION.SDK_INT >= 30) {
        val flags = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.decorView.windowInsetsController?.setSystemBarsAppearance(if(a.light) flags else 0, flags)
    } else {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if(a.light) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or (if(android.os.Build.VERSION.SDK_INT>=26) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0) else 0
    }
}
