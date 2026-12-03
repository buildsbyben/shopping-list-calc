package io.github.buildsbyben.shoppinglistcalc

import android.content.Context
import android.view.inputmethod.EditorInfo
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
@Config(sdk=[28], qualifiers="en-rUS")
class CurrencyEntryIntegrationTest {
    private val prefs get()=RuntimeEnvironment.getApplication().getSharedPreferences("shopping_calc",Context.MODE_PRIVATE)
    private fun views(v:View):List<View> = listOf(v)+if(v is ViewGroup)(0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
    private fun type(input:EditText,value:String) {
        val connection = input.onCreateInputConnection(EditorInfo())!!
        value.forEach { connection.commitText(it.toString(),1) }
    }
    private fun amount():Double {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250))
        val items=arrayListOf<ShoppingItem>();ShoppingListStore(prefs).loadItems(items);return items.single().price
    }
    private fun exercise(format:CurrencyFormat,quick:Boolean,body:(EditText)->Unit) {
        prefs.edit().clear().commit()
        val store=ShoppingListStore(prefs)
        store.saveCurrencyFormat(format);store.saveQuickCentsEntry(quick)
        store.saveItems(listOf(ShoppingItem().apply { name="Milk";price=0.0;qty=1.0 }))
        val c=Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val input=views(c.get().window.decorView).filterIsInstance<EditText>()[1]
            input.requestFocus()
            if(quick) {
                // A tap may land inside the formatted zeros, not at the numeric end.
                input.setSelection(1.coerceAtMost(input.length()))
                val down = android.view.MotionEvent.obtain(0,0,android.view.MotionEvent.ACTION_DOWN,40f,20f,0)
                val up = android.view.MotionEvent.obtain(0,10,android.view.MotionEvent.ACTION_UP,40f,20f,0)
                input.dispatchTouchEvent(down); input.dispatchTouchEvent(up)
                down.recycle(); up.recycle()
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                assertEquals(input.text.indexOfLast { it.isDigit() } + 1,input.selectionStart)
            }
            body(input)
        } finally { c.pause().stop().destroy() }
    }
    @Test fun euroKeyboardCommaSurvivesUsDeviceLocaleAndPersists() {
        exercise(CurrencyFormat("€",false,',','.',2),false) { input ->
            type(input,"12,34")
            assertEquals("12,34",input.text.toString());assertEquals(12.34,amount(),0.0)
            type(input,"5");assertEquals("12,34",input.text.toString())
            input.text.replace(0,input.length(),"1.234,56")
            assertEquals(1234.56,amount(),0.0)
            input.text.replace(0,input.length(),"7,891")
            assertEquals(1234.56,amount(),0.0)
        }
    }
    @Test fun directTypingRespectsEachSupportedPrecision() {
        for(digits in 0..3) exercise(CurrencyFormat("K",false,',','.',digits),false) { input ->
            val typed=if(digits==0) "12" else "12,"+"345".take(digits)
            type(input,typed)
            assertEquals(typed,input.text.toString())
            assertEquals(typed.replace(',','.').toDouble(),amount(),0.0)
            if(digits>0) {type(input,"9");assertEquals(typed,input.text.toString())}
        }
    }
    @Test fun quickTypingAndDeletionUseEachSupportedPrecision() {
        for(digits in 0..3) exercise(CurrencyFormat("$",false,'.',',',digits),true) { input ->
            type(input,"1234")
            val scale=Math.pow(10.0,digits.toDouble())
            assertEquals(1234.0/scale,amount(),0.0)
            input.onCreateInputConnection(EditorInfo())!!.deleteSurroundingText(1,0)
            assertEquals(123.0/scale,amount(),0.0)
            input.text.replace(0,input.length(),"5678")
            assertEquals(5678.0/scale,amount(),0.0)
        }
    }
    @Test fun quickCommaWithSuffixAllowsDeletingNumericDigits() {
        val format=CurrencyFormat("KWD",true,',','.',3)
        exercise(format,true) { input ->
            type(input,"1234");assertEquals("1,234 KWD",input.text.toString());assertEquals(1.234,amount(),0.0)
            input.onCreateInputConnection(EditorInfo())!!.deleteSurroundingText(1,0)
            assertEquals("0,123 KWD",input.text.toString());assertEquals(.123,amount(),0.0)
        }
    }
}
