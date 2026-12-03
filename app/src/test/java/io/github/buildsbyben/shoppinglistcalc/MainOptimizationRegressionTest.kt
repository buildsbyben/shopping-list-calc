package io.github.buildsbyben.shoppinglistcalc

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// Regression coverage for the independently reproduced main-branch audit findings.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class MainOptimizationRegressionTest {
    private val prefs get() = RuntimeEnvironment.getApplication().getSharedPreferences("shopping_calc", Context.MODE_PRIVATE)
    private val store get() = ShoppingListStore(prefs)
    @Before fun reset() { prefs.edit().clear().commit() }
    private fun item(n: String, p: Double) = ShoppingItem().apply { name=n; price=p; qty=1.0 }
    private fun views(v: View): List<View> = listOf(v) + if(v is ViewGroup) (0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
    private fun field(a: Any, name: String): Any = a.javaClass.getDeclaredField(name).apply { isAccessible=true }.get(a)

    @Test fun initialResumeKeepsFreshlyCreatedCards() {
        store.saveItems((1..50).map { item("Item $it", it.toDouble()).apply { order=it*10 } })
        val c=Robolectric.buildActivity(MainActivity::class.java).create()
        val a=c.get(); val list=field(a,"list") as LinearLayout
        val first=list.getChildAt(0)
        val count=views(list).size
        c.start().resume()
        assertSame(first,list.getChildAt(0))
        assertEquals(count,views(list).size)
        c.pause().stop().destroy()
    }
    @Test fun pastedOverflowPricePreservesItems() {
        store.saveItems(listOf(item("Milk",2.0),item("Bread",3.0)))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        val price=views(a.window.decorView).filterIsInstance<EditText>().first { it.tag=="direct-price" }
        price.text.replace(0, price.length(), "9".repeat(400))
        c.pause()
        val loaded=arrayListOf<ShoppingItem>();store.loadItems(loaded)
        assertEquals(listOf("Milk", "Bread"),loaded.map { it.name })
        assertEquals(2.0, loaded.first().price, 0.0)
        c.pause().stop().destroy()
    }
    @Test fun settingsBudgetRejectsFloatOverflow() {
        val c=Robolectric.buildActivity(SettingsActivity::class.java).setup();val a=c.get()
        (field(a,"budgetInput") as EditText).setText("9".repeat(40))
        a.javaClass.getDeclaredMethod("saveSection",String::class.java).apply { isAccessible=true }.invoke(a,"root")
        assertEquals(0.0, store.budget(), 0.0)
        assertNotNull((field(a,"budgetInput") as EditText).error)
        c.pause().stop().destroy()
    }
    @Test fun insertingNewBulkEditLinePreservesExistingPrices() {
        store.saveItems(listOf(item("Apples",2.0).apply {order=10},item("Milk",5.0).apply {order=20}))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        a.javaClass.getDeclaredMethod("applyListView",String::class.java).apply {isAccessible=true}.invoke(a,"Bread\nApples\nMilk")
        val loaded=arrayListOf<ShoppingItem>();store.loadItems(loaded)
        assertEquals(listOf(0.0,2.0,5.0),loaded.map {it.price})
        c.pause().stop().destroy()
    }
    @Test fun sameOrderDragLocationDoesNotMutateHierarchy() {
        store.saveItems(listOf(item("Milk",2.0), item("Bread",3.0)))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        val rows=LinearLayout(a)
        rows.addView(View(a));val placeholder=View(a);rows.addView(placeholder)
        var added=0;var removed=0
        rows.setOnHierarchyChangeListener(object:ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(p:View?,v:View?) { added++ }
            override fun onChildViewRemoved(p:View?,v:View?) { removed++ }
        })
        val method=a.javaClass.getDeclaredMethod("movePlaceholder",LinearLayout::class.java,View::class.java,Float::class.javaPrimitiveType).apply { isAccessible=true }
        repeat(100) {method.invoke(a,rows,placeholder,100f)}
        assertEquals(0,added);assertEquals(0,removed)
        c.pause().stop().destroy()
    }
    @Test fun editKeystrokesCoalesceAndPauseFlushes() {
        store.saveItems((1..100).map {item("Item $it",1.0).apply {order=it*10}})
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        val name=views(a.window.decorView).filterIsInstance<EditText>().first {it.text.toString()=="Item 1"}
        var bytes=0;var changes=0
        val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener { p,key ->
            if(key=="items") {changes++;bytes+=p.getString(key,"")!!.toByteArray().size}
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        repeat(10) {name.append("x")}
        assertEquals(0, changes)
        c.pause()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(1,changes)
        val loaded=arrayListOf<ShoppingItem>();store.loadItems(loaded)
        assertEquals("Item 1" + "x".repeat(10), loaded.first().name)
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        c.pause().stop().destroy()
    }

    @Test fun bulkEditsMatchDuplicateOccurrencesAndDefaultRenames() {
        store.saveItems(listOf(item("Milk",2.0), item("Milk",5.0), item("Bread",3.0)))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        val edit=a.javaClass.getDeclaredMethod("applyListView",String::class.java).apply { isAccessible=true }
        edit.invoke(a,"Bread\nMilk\nMilk")
        val loaded=arrayListOf<ShoppingItem>();store.loadItems(loaded)
        assertEquals(listOf(3.0,2.0,5.0), loaded.map { it.price })
        edit.invoke(a,"Bread\nRenamed\nMilk")
        store.loadItems(loaded)
        assertEquals(listOf(3.0,0.0,2.0), loaded.map { it.price })
        c.pause().stop().destroy()
    }

    @Test fun stateSaveFlushesTypingAndResumeRefreshesSettings() {
        store.saveItems(listOf(item("Milk",2.0)))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        val price=views(a.window.decorView).filterIsInstance<EditText>().first { it.tag=="direct-price" }
        price.setText("4.25")
        c.saveInstanceState(android.os.Bundle())
        val loaded=arrayListOf<ShoppingItem>();store.loadItems(loaded)
        assertEquals(4.25, loaded.single().price, 0.0)
        c.pause()
        store.saveCurrencyFormat(CurrencyFormat("€",false,',','.',2))
        c.resume()
        val refreshed=views(a.window.decorView).filterIsInstance<EditText>().first { it.tag=="direct-price" }
        assertTrue(refreshed.text.toString().contains("€"))
        assertTrue(refreshed.text.toString().contains("4,25"))
        c.pause().stop().destroy()
    }

    @Test fun clearingPriceStillClearsAmountAndOverflowCannotOverwriteIt() {
        store.saveItems(listOf(item("Milk",2.0)))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        val price=views(a.window.decorView).filterIsInstance<EditText>().first { it.tag=="direct-price" }
        price.text.replace(0, price.length(), "9".repeat(400))
        assertFalse(price.text.toString().contains("9".repeat(400)))
        price.setText("")
        c.pause()
        val loaded=arrayListOf<ShoppingItem>();store.loadItems(loaded)
        assertEquals(0.0, loaded.single().price, 0.0)
        c.stop().destroy()
    }

    @Test fun placeholderStillMovesInBothDirections() {
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        val rows=LinearLayout(a)
        val header=View(a); val first=View(a); val placeholder=View(a); val last=View(a)
        listOf(header,first,placeholder,last).forEach { rows.addView(it) }
        first.layout(0,20,100,40); last.layout(0,60,100,80)
        val move=a.javaClass.getDeclaredMethod("movePlaceholder",LinearLayout::class.java,View::class.java,Float::class.javaPrimitiveType).apply { isAccessible=true }
        move.invoke(a,rows,placeholder,0f)
        assertSame(placeholder,rows.getChildAt(1))
        move.invoke(a,rows,placeholder,100f)
        assertSame(placeholder,rows.getChildAt(3))
        assertSame(first,rows.getChildAt(1)); assertSame(last,rows.getChildAt(2))
        c.pause().stop().destroy()
    }

    @Test fun quickPriceAndWeightRejectOverflowWithoutLosingValues() {
        store.saveQuickCentsEntry(true)
        store.saveItems(listOf(item("Milk",2.0).apply { byWeight=true; qty=3.0 }))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        val inputs=views(a.window.decorView).filterIsInstance<EditText>()
        inputs.first { it.tag=="quick-price" }.let { it.text.replace(0, it.length(), "9".repeat(400)) }
        inputs.first { it.text.toString()=="3" }.let { it.text.replace(0, it.length(), "9".repeat(400)) }
        c.pause()
        val loaded=arrayListOf<ShoppingItem>();store.loadItems(loaded)
        assertEquals(2.0, loaded.single().price, 0.0)
        assertEquals(3.0, loaded.single().qty, 0.0)
        c.stop().destroy()
    }
}
