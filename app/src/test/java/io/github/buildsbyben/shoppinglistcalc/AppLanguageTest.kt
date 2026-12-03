package io.github.buildsbyben.shoppinglistcalc

import android.app.Activity
import android.app.AlertDialog
import android.app.LocaleManager
import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowPopupMenu

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "en-rUS")
class AppLanguageTest {
    @Test fun selectingAndResettingLanguageRefreshesTheListWithItsDataIntact() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("shopping_calc", Context.MODE_PRIVATE)
        val store = ShoppingListStore(prefs)
        store.saveCurrencyFormat(CurrencyFormat("€", true, ',', '.', 2))
        store.saveItems(listOf(ShoppingItem().apply {
            name = "Apples"
            price = 2.5
            qty = 1.5
            byWeight = true
            inCart = true
        }))
        val savedPreferences = prefs.all

        val main = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            assertEquals("+ Item", button(main.get(), "+ Item").text.toString())
            main.pause().stop()

            val settings = Robolectric.buildActivity(SettingsActivity::class.java).setup()
            try {
                val picker = openPicker(settings.get())
                val list = picker.listView
                assertEquals(
                    listOf("System default", "English", "Deutsch", "Français", "Italiano", "日本語", "Русский", "Türkçe"),
                    (0 until list.count).map { list.getItemAtPosition(it).toString() },
                )
                assertEquals(0, list.checkedItemPosition)
                choose(picker, 7)
            } finally {
                settings.pause().stop().destroy()
            }

            main.restart().start().resume().visible()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("+ Ürün", button(main.get(), "+ Ürün").text.toString())
            assertEquals(savedPreferences, prefs.all)

            button(main.get(), "⋮").performClick()
            val menu = ShadowPopupMenu.getLatestPopupMenu()
            val settingsItem = (0 until menu.menu.size()).map { menu.menu.getItem(it) }
                .single { it.title == "Ayarlar" }
            assertTrue(shadowOf(menu).onMenuItemClickListener.onMenuItemClick(settingsItem))
            assertEquals(SettingsActivity::class.java.name, shadowOf(main.get()).nextStartedActivity.component?.className)

            val reopened = Robolectric.buildActivity(SettingsActivity::class.java).setup()
            try {
                val picker = openPicker(reopened.get())
                assertEquals(7, picker.listView.checkedItemPosition)
                choose(picker, 0)
            } finally {
                reopened.pause().stop().destroy()
            }
        } finally {
            main.pause().stop().destroy()
        }

        val nextLaunch = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            assertEquals("+ Item", button(nextLaunch.get(), "+ Item").text.toString())
            assertEquals(savedPreferences, prefs.all)
        } finally {
            nextLaunch.pause().stop().destroy()
        }
    }

    @Test
    @Config(sdk = [33])
    fun languagePickerUsesSystemAppLocalesOnAndroid13() {
        val settings = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val localeManager = settings.get().getSystemService(LocaleManager::class.java)
        try {
            assertTrue(localeManager.applicationLocales.isEmpty)
            choose(openPicker(settings.get()), 2)
            assertEquals("de", localeManager.applicationLocales.toLanguageTags())

            for (tag in listOf("fr", "ja")) {
                val index = AppLanguage.supportedTags.indexOf(tag) + 1
                choose(openPicker(settings.get()), index)
                assertEquals(tag, localeManager.applicationLocales.toLanguageTags())
                assertEquals(index, openPicker(settings.get()).listView.checkedItemPosition)
            }
            val picker = openPicker(settings.get())
            assertEquals(5, picker.listView.checkedItemPosition)
            choose(picker, 0)
            assertTrue(localeManager.applicationLocales.isEmpty)
        } finally {
            settings.pause().stop().destroy()
        }
    }

    @Test fun frenchAndJapaneseSelectionsSurviveRelaunchWithoutChangingShoppingData() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("shopping_calc", Context.MODE_PRIVATE)
        ShoppingListStore(prefs).saveCurrencyFormat(CurrencyFormat("€", true, ',', '.', 2))
        ShoppingListStore(prefs).saveItems(listOf(ShoppingItem().apply {
            name = "りんご / Pommes"
            price = 3.5
            qty = 2.0
            inCart = true
        }))
        val before = prefs.all
        for ((tag, label) in listOf("fr" to "+ Article", "ja" to "+ 商品")) {
            val settings = Robolectric.buildActivity(SettingsActivity::class.java).setup()
            try {
                choose(openPicker(settings.get()), AppLanguage.supportedTags.indexOf(tag) + 1)
                assertEquals(tag, AppLanguage.legacyTag(context))
            } finally {
                settings.pause().stop().destroy()
            }
            val main = Robolectric.buildActivity(MainActivity::class.java).setup()
            try {
                assertEquals(label, button(main.get(), label).text.toString())
                assertEquals(before, prefs.all)
            } finally {
                main.pause().stop().destroy()
            }
        }
    }

    @Test
    @Config(qualifiers = "fr-rFR")
    fun frenchSystemDefaultResolvesWithoutExplicitSelection() {
        assertEquals(null, AppLanguage.legacyTag(RuntimeEnvironment.getApplication()))
        assertEquals("Paramètres", RuntimeEnvironment.getApplication().getString(R.string.settings))
    }

    @Test
    @Config(qualifiers = "ja-rJP")
    fun japaneseSystemDefaultResolvesWithoutExplicitSelection() {
        assertEquals(null, AppLanguage.legacyTag(RuntimeEnvironment.getApplication()))
        assertEquals("設定", RuntimeEnvironment.getApplication().getString(R.string.settings))
    }

    private fun openPicker(settings: Activity): AlertDialog {
        button(settings, settings.getString(R.string.settings_language)).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        return ShadowAlertDialog.getLatestAlertDialog()
    }

    private fun choose(picker: AlertDialog, index: Int) {
        shadowOf(picker).clickOnItem(index)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun button(activity: Activity, prefix: String): Button =
        views(activity.window.decorView).filterIsInstance<Button>().first { it.text.startsWith(prefix) }

    private fun views(root: View): Sequence<View> = sequence {
        yield(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) yieldAll(views(root.getChildAt(index)))
        }
    }
}
