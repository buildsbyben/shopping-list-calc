package io.github.buildsbyben.shoppinglistcalc

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class AppearanceTest {
    private fun views(root:View):List<View> = listOf(root) + if(root is ViewGroup) (0 until root.childCount).flatMap { views(root.getChildAt(it)) } else emptyList()
    private fun prefs()=RuntimeEnvironment.getApplication().getSharedPreferences("shopping_calc",Context.MODE_PRIVATE)
    @Test @Config(sdk=[30]) fun modernSystemBarsInitializeAfterDecorAndSurviveFocus() {
        prefs().edit().clear().commit()
        for (id in listOf("slate", "light")) {
            Appearance(id).save(prefs())
            val main=Robolectric.buildActivity(MainActivity::class.java).setup()
            main.get().onWindowFocusChanged(true)
            main.pause().stop().destroy()
            val settings=Robolectric.buildActivity(SettingsActivity::class.java).setup()
            settings.get().onWindowFocusChanged(true)
            settings.pause().stop().destroy()
        }
        prefs().edit().clear().commit()
    }
    @Test fun palettesKeepExtremeAndSampledAccentsReadable() {
        for(theme in Appearance.ids) for(r in 0..255 step 51) for(g in 0..255 step 51) for(b in 0..255 step 51) {
            val a=Appearance(theme,Color.rgb(r,g,b));val p=a.palette
            for(bg in listOf(p.background,p.card,p.completed)) {
                assertTrue("$theme accent",Appearance.contrast(p.accent(a.color),bg)>=4.5)
                assertTrue("$theme text",Appearance.contrast(p.text,bg)>=4.5)
                assertTrue("$theme muted",Appearance.contrast(p.muted,bg)>=4.5)
            }
            assertTrue(Appearance.contrast(Appearance.onColor(a.color),a.color)>=4.5)
        }
    }
    @Test fun preferencesDefaultAndRoundTripWithoutTouchingLists() {
        val p=prefs();p.edit().clear().putString("items","keep exact").putString("saved_lists","legacy").commit()
        assertEquals(Appearance(),Appearance.read(p))
        for(id in Appearance.ids) { val a=Appearance(id,Color.MAGENTA);a.save(p);assertEquals(a,Appearance.read(p)) }
        assertEquals("keep exact",p.getString("items",null));assertEquals("legacy",p.getString("saved_lists",null))
        p.edit().putString("appearance_theme","unknown").commit();assertEquals("midnight",Appearance.read(p).theme)
    }
    @Test fun canceledPickerAndSettingsDoNotSaveAndPreviewPreservesBudgetEdits() {
        prefs().edit().clear().commit()
        val c=Robolectric.buildActivity(SettingsActivity::class.java).setup();val a=c.get()
        try {
            val budget=ReflectionHelpers.getField<EditText>(a,"budgetInput");budget.setText("123.45")
            fun open():AlertDialog {
                views(a.window.decorView).filterIsInstance<Button>().first { it.text.toString()=="Theme and accent" }.performClick()
                shadowOf(Looper.getMainLooper()).idle();return ShadowAlertDialog.getLatestAlertDialog()
            }
            var d=open();var fields=views(d.window!!.decorView)
            fields.filterIsInstance<Spinner>().single().setSelection(2);shadowOf(Looper.getMainLooper()).idle()
            fields.filterIsInstance<EditText>().single().setText("#000000")
            d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
            assertEquals(Appearance(),ReflectionHelpers.getField<Appearance>(a,"pendingAppearance"))
            d=open();fields=views(d.window!!.decorView)
            fields.filterIsInstance<Spinner>().single().setSelection(3);shadowOf(Looper.getMainLooper()).idle()
            val hex=fields.filterIsInstance<EditText>().single();hex.setText("oops")
            d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();assertTrue(d.isShowing);assertNotNull(hex.error)
            hex.setText("#000000");d.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            assertEquals("123.45",budget.text.toString());assertEquals(Appearance(),Appearance.read(prefs()))
            assertTrue(ReflectionHelpers.callInstanceMethod<Boolean>(a,"saveAll"))
            assertEquals(Appearance("light",Color.BLACK),Appearance.read(prefs()))
            assertEquals(123.45,ShoppingListStore(prefs()).budget(),.001)
        } finally { c.pause().stop().destroy();prefs().edit().clear().commit() }
    }
}
