package io.github.buildsbyben.shoppinglistcalc

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.junit.Assert.*
import org.junit.Before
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
class QuickSettingsTest {
    private val prefs get()=RuntimeEnvironment.getApplication().getSharedPreferences("shopping_calc",Context.MODE_PRIVATE)
    private val store get()=ShoppingListStore(prefs)
    @Before fun seed() {
        prefs.edit().clear().commit()
        store.saveSettings(5.0,100.0)
        store.saveItems(listOf(ShoppingItem().apply { name="Apples"; price=10.0;qty=1.0 }))
    }
    private fun views(v:View):List<View> = listOf(v)+if(v is ViewGroup)(0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
    private fun metric(a:MainActivity,name:String)=ReflectionHelpers.getField<TextView>(a,name)
    private fun open(a:MainActivity,name:String):AlertDialog {
        (metric(a,name).parent as View).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        return ShadowAlertDialog.getLatestAlertDialog()
    }
    private fun input(d:AlertDialog)=views(d.window!!.decorView).filterIsInstance<EditText>().single()
    private fun save(d:AlertDialog) { d.getButton(AlertDialog.BUTTON_POSITIVE).performClick() }

    @Test fun budgetIsTotalNotRemainingAndSavePreservesTaxAndItems() {
        val original=prefs.getString("items",null)
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        try {
            val d=open(a,"remainingView");assertEquals("$100.00",input(d).text.toString())
            input(d).setText("40");assertEquals("$40",input(d).text.toString());save(d)
            assertFalse(d.isShowing);assertEquals(40.0,store.budget(),0.0);assertEquals(5.0,store.taxRate(),0.0)
            assertEquals("$29.50",metric(a,"remainingView").text.toString())
            assertEquals(original,prefs.getString("items",null))
        } finally { c.pause().stop().destroy() }
    }

    @Test fun taxCancelThenSaveUpdatesTotalsWithoutChangingBudget() {
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        try {
            var d=open(a,"taxView");input(d).setText("8.25");d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
            assertEquals(5.0,store.taxRate(),0.0)
            d=open(a,"taxView");input(d).setText("8,25");save(d)
            assertEquals(8.25,store.taxRate(),0.0);assertEquals(100.0,store.budget(),0.0)
            assertEquals("$0.83",metric(a,"taxView").text.toString())
            // Preserve the existing unrounded Double total/display behavior.
            assertEquals("$10.82",metric(a,"totalView").text.toString())
        } finally { c.pause().stop().destroy() }
    }

    @Test fun invalidNumbersStayOpenAndBlankBudgetRemovesLimit() {
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        try {
            val d=open(a,"remainingView")
            for(raw in listOf("-1","NaN","Infinity","1e100","12..4")) {
                input(d).setText(raw);save(d);assertTrue(d.isShowing);assertNotNull(input(d).error)
                assertEquals(100.0,store.budget(),0.0)
            }
            input(d).setText("");save(d);assertEquals(0.0,store.budget(),0.0)
            assertEquals("--",metric(a,"remainingView").text.toString())
        } finally { c.pause().stop().destroy() }
    }

    @Test fun customSuffixCurrencyUsesDirectAmountEvenWithQuickCentsEnabled() {
        store.saveCurrencyFormat(CurrencyFormat("EUR",true,',','.',2));store.saveQuickCentsEntry(true)
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        try {
            val d=open(a,"remainingView");input(d).setText("1.234,5")
            assertEquals("1.234,5EUR",input(d).text.toString());save(d)
            assertEquals(1234.5,store.budget(),0.0)
        } finally { c.pause().stop().destroy() }
    }

    @Test fun rotationRetainsUncommittedDialogDraftAndCancelDoesNotSaveIt() {
        var c=Robolectric.buildActivity(MainActivity::class.java).setup();var a=c.get()
        input(open(a,"taxView")).setText("7.")
        val state=Bundle();c.saveInstanceState(state).pause().stop().destroy()
        c=Robolectric.buildActivity(MainActivity::class.java).create(state).start().restoreInstanceState(state).resume().visible();a=c.get()
        try {
            shadowOf(Looper.getMainLooper()).idle()
            val d=ShadowAlertDialog.getLatestAlertDialog();assertTrue(d.isShowing);assertEquals("7.",input(d).text.toString())
            d.cancel();assertEquals(5.0,store.taxRate(),0.0)
            assertEquals("$0.50",metric(a,"taxView").text.toString())
        } finally { c.pause().stop().destroy() }
    }

    @Test @Config(sdk=[23]) fun disabledAnimationsNeverLeaveCardsDimAndRapidAddsPersist() {
        val app=RuntimeEnvironment.getApplication()
        Settings.Global.putFloat(app.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,0f)
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        try {
            repeat(8) { views(a.window.decorView).filterIsInstance<Button>().first { it.text.toString()=="+ Item" }.performClick() }
            val list=ReflectionHelpers.getField<LinearLayout>(a,"list")
            assertEquals(9,list.childCount)
            repeat(list.childCount) { assertEquals(1f,list.getChildAt(it).alpha,0f) }
            val items=arrayListOf<ShoppingItem>();store.loadItems(items);assertEquals(9,items.size)
            val d=open(a,"taxView");input(d).setText("0");save(d);assertEquals(0.0,store.taxRate(),0.0)
        } finally { c.pause().stop().destroy();Settings.Global.putFloat(app.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f) }
    }
}
