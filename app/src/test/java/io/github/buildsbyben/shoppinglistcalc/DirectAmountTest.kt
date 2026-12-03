package io.github.buildsbyben.shoppinglistcalc

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class DirectAmountTest {
    private fun views(v:View):List<View> = listOf(v)+if(v is ViewGroup)(0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
    @Test fun zeroPriceSelectsForReplacementAndRejectsExcessCents() {
        val prefs=RuntimeEnvironment.getApplication().getSharedPreferences("shopping_calc",Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        ShoppingListStore(prefs).saveItems(listOf(ShoppingItem().apply { name="Milk";price=0.0;qty=1.0 }))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        try {
            val input=views(a.window.decorView).filterIsInstance<EditText>().first { it.tag == "direct-price" }
            input.requestFocus()
            assertEquals(0,input.selectionStart);assertEquals(input.length(),input.selectionEnd)
            input.text.replace(input.selectionStart,input.selectionEnd,"12.34")
            assertEquals("12.34",input.text.toString())
            input.text.append("5");assertEquals("12.34",input.text.toString())
            input.text.insert(4,"9");assertEquals("12.34",input.text.toString())
            input.text.replace(0,input.length(),"9.876");assertEquals("12.34",input.text.toString())
            input.text.replace(0,input.length(),"9.87");assertEquals("9.87",input.text.toString())
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250))
            val items=arrayListOf<ShoppingItem>();ShoppingListStore(prefs).loadItems(items)
            assertEquals(9.87,items.single().price,0.0)
        } finally { c.pause().stop().destroy() }
    }
    @Test fun limitsRespectZeroAndThreeDecimalCurrenciesAndComma() {
        val input=EditText(RuntimeEnvironment.getApplication())
        var format=CurrencyFormat("€",false,',','.',2)
        input.limitCurrencyDecimals { format }
        input.setText("€12,34");input.text.append("5");assertEquals("€12,34",input.text.toString())
        format=CurrencyFormat("¥",false,'.',',',0)
        input.setText("¥12");input.text.append(".5");assertEquals("¥12",input.text.toString())
        format=CurrencyFormat("K",true,'.',',',3)
        input.setText("12.345 K");input.text.insert(6,"6");assertEquals("12.345 K",input.text.toString())
        input.text.delete(0,input.length());input.text.append("1.");assertEquals("1.",input.text.toString())
    }
}
