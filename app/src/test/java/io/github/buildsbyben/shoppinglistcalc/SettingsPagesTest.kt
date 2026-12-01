package io.github.buildsbyben.shoppinglistcalc

import android.content.Context
import android.os.Bundle
import android.os.Looper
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
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class SettingsPagesTest {
    private fun prefs()=RuntimeEnvironment.getApplication().getSharedPreferences("shopping_calc",Context.MODE_PRIVATE)
    @Before fun clear() { prefs().edit().clear().putFloat("budget",50f).putString("items","untouched").commit() }
    private fun views(root:View):List<View> = listOf(root)+if(root is ViewGroup)(0 until root.childCount).flatMap{views(root.getChildAt(it))} else emptyList()
    private fun click(a:SettingsActivity,prefix:String) { views(a.window.decorView).filterIsInstance<Button>().first{it.text.toString().startsWith(prefix)}.performClick();shadowOf(Looper.getMainLooper()).idle() }
    private fun field(a:SettingsActivity,n:String)=ReflectionHelpers.getField<EditText>(a,n)
    private fun select(a:SettingsActivity,n:String,i:Int) { val g=ReflectionHelpers.getField<RadioGroup>(a,n);g.check(g.getChildAt(i).id) }
    private fun page(a:SettingsActivity)=ReflectionHelpers.getField<String>(a,"currentPage")

    @Test fun homeOrderAndScopedEntrySavePreserveBudgetDraft() {
        val c=Robolectric.buildActivity(SettingsActivity::class.java).setup();val a=c.get()
        try {
            val names=views(a.window.decorView).filterIsInstance<Button>().map{it.text.toString()}
            assertTrue(names.indexOfFirst{it.startsWith("Item entry")} < names.indexOfFirst{it.startsWith("Appearance")})
            assertFalse(views(a.window.decorView).filterIsInstance<TextView>().any{it.text.toString()=="Weight unit"})
            field(a,"budgetInput").setText("125.50")
            click(a,"Item entry");select(a,"weightChoices",3);select(a,"flowChoices",1);click(a,"Save")
            assertEquals("root",page(a));assertEquals("125.50",field(a,"budgetInput").text.toString())
            assertEquals("g",ShoppingListStore(prefs()).weightUnit());assertTrue(ShoppingListStore(prefs()).quickEntry())
            assertEquals(50.0,ShoppingListStore(prefs()).budget(),0.0)
            click(a,"About");click(a,"‹ Back");assertEquals("root",page(a))
            click(a,"Save");assertEquals(125.50,ShoppingListStore(prefs()).budget(),.001)
            assertEquals("untouched",prefs().getString("items",null))
        } finally { c.pause().stop().destroy() }
    }

    @Test fun moneyBackRestoresBlankBudgetAndSaveDoesNotCommitBudget() {
        val c=Robolectric.buildActivity(SettingsActivity::class.java).setup();val a=c.get()
        try {
            field(a,"budgetInput").setText("")
            click(a,"Money");select(a,"currencyChoices",1);click(a,"‹ Back")
            assertEquals("",field(a,"budgetInput").text.toString());assertEquals("$",ShoppingListStore(prefs()).currencyFormat().symbol)
            click(a,"Money");select(a,"currencyChoices",1);click(a,"Save")
            assertEquals("€",ShoppingListStore(prefs()).currencyFormat().symbol)
            assertEquals("",field(a,"budgetInput").text.toString());assertEquals(50.0,ShoppingListStore(prefs()).budget(),0.0)
            click(a,"Save");assertEquals(0.0,ShoppingListStore(prefs()).budget(),0.0)
        } finally { c.pause().stop().destroy() }
    }

    @Test fun rotationRestoresCurrentPageInvalidHexAndOriginalBackSnapshot() {
        var c=Robolectric.buildActivity(SettingsActivity::class.java).setup();var a=c.get()
        field(a,"budgetInput").setText("321.09")
        click(a,"Appearance")
        val inputs=views(a.window.decorView).filterIsInstance<EditText>();inputs.single().setText("#12")
        val state=Bundle();c.saveInstanceState(state).pause().stop().destroy()
        c=Robolectric.buildActivity(SettingsActivity::class.java).create(state).start().restoreInstanceState(state).resume().visible();a=c.get()
        try {
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("appearance",page(a))
            assertEquals("#12",views(a.window.decorView).filterIsInstance<EditText>().single().text.toString())
            click(a,"Save");assertEquals("appearance",page(a));assertEquals(Appearance(),Appearance.read(prefs()))
            click(a,"‹ Back");assertEquals("root",page(a));assertEquals("321.09",field(a,"budgetInput").text.toString())
            assertEquals(50.0,ShoppingListStore(prefs()).budget(),0.0)
        } finally { c.pause().stop().destroy() }
    }
}
